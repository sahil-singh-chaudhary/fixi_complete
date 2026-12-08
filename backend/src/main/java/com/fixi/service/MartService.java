package com.fixi.service;

import com.fixi.dto.CommonDtos.*;
import com.fixi.entity.*;
import com.fixi.exception.ApiException;
import com.fixi.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class MartService {
    private final ProductRepository productRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CustomerRepository customerRepository;
    private final DtoMapper mapper;
    private final EnquiryService enquiryService;

    public MartService(ProductRepository productRepository, ProductCategoryRepository productCategoryRepository,
                       CartItemRepository cartItemRepository, OrderRepository orderRepository,
                       OrderItemRepository orderItemRepository, CustomerRepository customerRepository,
                       DtoMapper mapper, EnquiryService enquiryService) {
        this.productRepository = productRepository;
        this.productCategoryRepository = productCategoryRepository;
        this.cartItemRepository = cartItemRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.customerRepository = customerRepository;
        this.mapper = mapper;
        this.enquiryService = enquiryService;
    }

    public List<ProductCategoryDto> categories() {
        return productCategoryRepository.findByActiveTrueOrderBySortOrderAsc().stream()
                .map(c -> new ProductCategoryDto(c.getId(), c.getSlug(), c.getNameEn(), c.getNameHi(), c.getSortOrder()))
                .toList();
    }

    public List<ProductDto> products(Long categoryId) {
        List<Product> list = categoryId != null
                ? productRepository.findByCategoryIdAndActiveTrueOrderByNameEnAsc(categoryId)
                : productRepository.findByActiveTrueOrderByNameEnAsc();
        return list.stream().map(mapper::toProduct).toList();
    }

    public ProductDto product(Long id) {
        return productRepository.findById(id).map(mapper::toProduct)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private Customer requireCustomer(Long userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Customer profile required"));
    }

    public CartDto getCart(Long userId) {
        Customer c = requireCustomer(userId);
        List<CartItemDto> items = cartItemRepository.findByCustomerIdOrderByAddedAtDesc(c.getId()).stream()
                .map(this::toCartItem).toList();
        BigDecimal total = items.stream().map(CartItemDto::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartDto(items, total);
    }

    @Transactional
    public CartDto addToCart(Long userId, Long productId, int qty) {
        if (qty < 1) throw new ApiException(HttpStatus.BAD_REQUEST, "Quantity must be at least 1");
        Customer c = requireCustomer(userId);
        Product p = productRepository.findById(productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
        if (!p.isActive()) throw new ApiException(HttpStatus.BAD_REQUEST, "Product unavailable");
        CartItem item = cartItemRepository.findByCustomerIdAndProductId(c.getId(), productId).orElse(null);
        int newQty = (item != null ? item.getQuantity() : 0) + qty;
        if (newQty > p.getStockQty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Not enough stock (" + p.getStockQty() + " available)");
        }
        if (item == null) {
            item = new CartItem();
            item.setCustomer(c);
            item.setProduct(p);
            item.setQuantity(qty);
        } else {
            item.setQuantity(newQty);
        }
        cartItemRepository.save(item);
        return getCart(userId);
    }

    @Transactional
    public CartDto updateQty(Long userId, Long productId, int qty) {
        Customer c = requireCustomer(userId);
        CartItem item = cartItemRepository.findByCustomerIdAndProductId(c.getId(), productId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cart item not found"));
        if (qty <= 0) {
            cartItemRepository.delete(item);
        } else {
            if (qty > item.getProduct().getStockQty()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Not enough stock");
            }
            item.setQuantity(qty);
            cartItemRepository.save(item);
        }
        return getCart(userId);
    }

    @Transactional
    public CartDto remove(Long userId, Long productId) {
        return updateQty(userId, productId, 0);
    }

    @Transactional
    public OrderDto checkout(Long userId, CheckoutRequest req) {
        Customer c = requireCustomer(userId);
        List<CartItem> cart = cartItemRepository.findByCustomerIdOrderByAddedAtDesc(c.getId());
        if (cart.isEmpty()) throw new ApiException(HttpStatus.BAD_REQUEST, "Cart is empty");

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : cart) {
            Product p = item.getProduct();
            if (!p.isActive() || p.getStockQty() < item.getQuantity()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Insufficient stock for " + p.getNameEn());
            }
            total = total.add(p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        OrderEntity order = new OrderEntity();
        order.setCustomer(c);
        order.setOrderNumber("FIXI-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setStatus(OrderStatus.PLACED);
        order.setTotalAmount(total);
        order.setShippingAddress(req.shippingAddress());
        order.setCity(req.city());
        order.setPinCode(req.pinCode());
        order.setDemoPayment(true);
        order.setPaymentLabel("DEMO_CHECKOUT");
        order = orderRepository.save(order);

        List<OrderItemDto> itemDtos = new ArrayList<>();
        for (CartItem item : cart) {
            Product p = item.getProduct();
            p.setStockQty(p.getStockQty() - item.getQuantity());
            productRepository.save(p);
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(p);
            oi.setQuantity(item.getQuantity());
            oi.setUnitPrice(p.getPrice());
            oi.setLineTotal(p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            orderItemRepository.save(oi);
            itemDtos.add(new OrderItemDto(p.getId(), p.getNameEn(), oi.getQuantity(), oi.getUnitPrice(), oi.getLineTotal()));
        }
        cartItemRepository.deleteByCustomerId(c.getId());
        // Link demo checkout back to enquiry material suggestions (label as demo — not a real purchase).
        if (req.materialSuggestionIds() != null && !req.materialSuggestionIds().isEmpty()) {
            enquiryService.markSuggestionsDemoCheckout(userId, req.materialSuggestionIds());
        }
        return new OrderDto(order.getId(), order.getOrderNumber(), order.getStatus().name(), order.getTotalAmount(),
                order.getShippingAddress(), order.getCity(), order.getPinCode(), true, order.getPaymentLabel(),
                order.getCreatedAt(), itemDtos);
    }

    public List<OrderDto> orders(Long userId) {
        Customer c = requireCustomer(userId);
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(c.getId()).stream().map(this::toOrder).toList();
    }

    public OrderDto order(Long userId, Long id) {
        Customer c = requireCustomer(userId);
        OrderEntity o = orderRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
        if (!o.getCustomer().getId().equals(c.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your order");
        }
        return toOrder(o);
    }

    private CartItemDto toCartItem(CartItem item) {
        Product p = item.getProduct();
        BigDecimal line = p.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
        return new CartItemDto(item.getId(), p.getId(), p.getNameEn(), p.getNameHi(),
                p.getPrice(), item.getQuantity(), line, p.getStockQty());
    }

    private OrderDto toOrder(OrderEntity o) {
        List<OrderItemDto> items = orderItemRepository.findByOrderId(o.getId()).stream()
                .map(i -> new OrderItemDto(i.getProduct().getId(), i.getProduct().getNameEn(),
                        i.getQuantity(), i.getUnitPrice(), i.getLineTotal()))
                .toList();
        return new OrderDto(o.getId(), o.getOrderNumber(), o.getStatus().name(), o.getTotalAmount(),
                o.getShippingAddress(), o.getCity(), o.getPinCode(), o.isDemoPayment(),
                o.getPaymentLabel(), o.getCreatedAt(), items);
    }
}
