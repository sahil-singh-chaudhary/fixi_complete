package com.fixi.service;

import com.fixi.dto.CommonDtos.*;
import com.fixi.entity.*;
import com.fixi.exception.ApiException;
import com.fixi.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final ProviderRepository providerRepository;
    private final ProviderVerificationRepository verificationRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ReviewRepository reviewRepository;
    private final ReportRepository reportRepository;
    private final ServiceEnquiryRepository enquiryRepository;
    private final DtoMapper mapper;

    public AdminService(UserRepository userRepository, CustomerRepository customerRepository,
                        ProviderRepository providerRepository, ProviderVerificationRepository verificationRepository,
                        ServiceCategoryRepository categoryRepository, ProductCategoryRepository productCategoryRepository,
                        ProductRepository productRepository, OrderRepository orderRepository,
                        ReviewRepository reviewRepository, ReportRepository reportRepository,
                        ServiceEnquiryRepository enquiryRepository, DtoMapper mapper) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.providerRepository = providerRepository;
        this.verificationRepository = verificationRepository;
        this.categoryRepository = categoryRepository;
        this.productCategoryRepository = productCategoryRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.reviewRepository = reviewRepository;
        this.reportRepository = reportRepository;
        this.enquiryRepository = enquiryRepository;
        this.mapper = mapper;
    }

    public AdminStatsDto stats() {
        long pending = providerRepository.findByVerificationStatus(VerificationStatus.PENDING).size();
        long openReports = reportRepository.findByStatusOrderByCreatedAtDesc("OPEN").size();
        return new AdminStatsDto(
                userRepository.count(),
                customerRepository.count(),
                providerRepository.count(),
                pending,
                enquiryRepository.count(),
                productRepository.count(),
                orderRepository.count(),
                reviewRepository.count(),
                openReports
        );
    }

    public List<Map<String, Object>> users() {
        return userRepository.findAll().stream().map(u -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("email", u.getEmail());
            m.put("fullName", u.getFullName());
            m.put("phone", u.getPhone());
            m.put("role", u.getRole().name());
            m.put("active", u.isActive());
            m.put("createdAt", u.getCreatedAt());
            return m;
        }).toList();
    }

    @Transactional
    public void setUserActive(Long id, boolean active) {
        User u = userRepository.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        u.setActive(active);
        userRepository.save(u);
    }

    public List<Map<String, Object>> pendingProviders() {
        return providerRepository.findByVerificationStatus(VerificationStatus.PENDING).stream().map(this::providerMap).toList();
    }

    public List<Map<String, Object>> allProviders() {
        return providerRepository.findAll().stream().map(this::providerMap).toList();
    }

    @Transactional
    public Map<String, Object> verifyProvider(Long providerId, boolean approve, String notes, Long adminId) {
        Provider p = providerRepository.findById(providerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Provider not found"));
        p.setVerificationStatus(approve ? VerificationStatus.APPROVED : VerificationStatus.REJECTED);
        providerRepository.save(p);
        ProviderVerification v = new ProviderVerification();
        v.setProvider(p);
        v.setStatus(p.getVerificationStatus());
        v.setAdminNotes(notes);
        v.setReviewedByAdminId(adminId);
        v.setReviewedAt(Instant.now());
        v.setDocumentType("ADMIN_REVIEW");
        verificationRepository.save(v);
        return providerMap(p);
    }

    @Transactional
    public CategoryDto upsertCategory(Long id, String slug, String nameEn, String nameHi,
                                      String descriptionEn, String descriptionHi, String iconKey, Integer sortOrder, Boolean active) {
        ServiceCategory c = id != null
                ? categoryRepository.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Category not found"))
                : new ServiceCategory();
        if (id == null && categoryRepository.existsBySlug(slug)) {
            throw new ApiException(HttpStatus.CONFLICT, "Slug exists");
        }
        if (slug != null) c.setSlug(slug);
        if (nameEn != null) c.setNameEn(nameEn);
        if (nameHi != null) c.setNameHi(nameHi);
        if (descriptionEn != null) c.setDescriptionEn(descriptionEn);
        if (descriptionHi != null) c.setDescriptionHi(descriptionHi);
        if (iconKey != null) c.setIconKey(iconKey);
        if (sortOrder != null) c.setSortOrder(sortOrder);
        if (active != null) c.setActive(active);
        return mapper.toCategory(categoryRepository.save(c));
    }

    @Transactional
    public ProductDto upsertProduct(Long id, Long categoryId, String nameEn, String nameHi,
                                    String descriptionEn, String descriptionHi, BigDecimal price,
                                    Integer stockQty, String unitLabel, Boolean active) {
        Product p = id != null
                ? productRepository.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"))
                : new Product();
        if (categoryId != null) {
            ProductCategory cat = productCategoryRepository.findById(categoryId)
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid product category"));
            p.setCategory(cat);
        } else if (id == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "categoryId required");
        }
        if (nameEn != null) p.setNameEn(nameEn);
        if (nameHi != null) p.setNameHi(nameHi);
        if (descriptionEn != null) p.setDescriptionEn(descriptionEn);
        if (descriptionHi != null) p.setDescriptionHi(descriptionHi);
        if (price != null) p.setPrice(price);
        if (stockQty != null) p.setStockQty(stockQty);
        if (unitLabel != null) p.setUnitLabel(unitLabel);
        if (active != null) p.setActive(active);
        if (id == null && p.getNameHi() == null) p.setNameHi(p.getNameEn());
        return mapper.toProduct(productRepository.save(p));
    }

    public List<OrderDto> allOrders() {
        return orderRepository.findAll().stream().map(o -> new OrderDto(
                o.getId(), o.getOrderNumber(), o.getStatus().name(), o.getTotalAmount(),
                o.getShippingAddress(), o.getCity(), o.getPinCode(), o.isDemoPayment(),
                o.getPaymentLabel(), o.getCreatedAt(), List.of()
        )).toList();
    }

    @Transactional
    public void setOrderStatus(Long id, String status) {
        OrderEntity o = orderRepository.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Order not found"));
        o.setStatus(OrderStatus.valueOf(status));
        orderRepository.save(o);
    }

    public List<ReviewDto> allReviews() {
        return reviewRepository.findAll().stream()
                .map(r -> new ReviewDto(r.getId(), r.getRating(), r.getComment(),
                        r.getCustomer().getUser().getFullName(), r.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void setReviewVisible(Long id, boolean visible) {
        Review r = reviewRepository.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Review not found"));
        r.setVisible(visible);
        reviewRepository.save(r);
    }

    public List<Report> reports() {
        return reportRepository.findAll();
    }

    @Transactional
    public Report updateReport(Long id, String status) {
        Report r = reportRepository.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Report not found"));
        r.setStatus(status);
        return reportRepository.save(r);
    }

    private Map<String, Object> providerMap(Provider p) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", p.getId());
        m.put("businessName", p.getBusinessName());
        m.put("city", p.getCity());
        m.put("email", p.getUser().getEmail());
        m.put("fullName", p.getUser().getFullName());
        m.put("phone", p.getUser().getPhone());
        m.put("verificationStatus", p.getVerificationStatus().name());
        m.put("availableNow", p.isAvailableNow());
        m.put("createdAt", p.getCreatedAt());
        return m;
    }
}
