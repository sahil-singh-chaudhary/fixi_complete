package com.fixi.controller;

import com.fixi.dto.CommonDtos.*;
import com.fixi.security.SecurityUtils;
import com.fixi.service.MartService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class MartController {
    private final MartService martService;

    public MartController(MartService martService) {
        this.martService = martService;
    }

    @GetMapping("/api/product-categories")
    public List<ProductCategoryDto> categories() { return martService.categories(); }

    @GetMapping("/api/products")
    public List<ProductDto> products(@RequestParam(required = false) Long categoryId) {
        return martService.products(categoryId);
    }

    @GetMapping("/api/products/{id}")
    public ProductDto product(@PathVariable Long id) { return martService.product(id); }

    @GetMapping("/api/cart")
    public CartDto cart() { return martService.getCart(SecurityUtils.currentUserId()); }

    @PostMapping("/api/cart")
    public CartDto add(@RequestBody Map<String, Object> body) {
        Long productId = ((Number) body.get("productId")).longValue();
        int qty = body.get("quantity") != null ? ((Number) body.get("quantity")).intValue() : 1;
        return martService.addToCart(SecurityUtils.currentUserId(), productId, qty);
    }

    @PutMapping("/api/cart/{productId}")
    public CartDto update(@PathVariable Long productId, @RequestBody Map<String, Object> body) {
        int qty = ((Number) body.get("quantity")).intValue();
        return martService.updateQty(SecurityUtils.currentUserId(), productId, qty);
    }

    @DeleteMapping("/api/cart/{productId}")
    public CartDto remove(@PathVariable Long productId) {
        return martService.remove(SecurityUtils.currentUserId(), productId);
    }

    @PostMapping("/api/orders/checkout")
    public OrderDto checkout(@RequestBody CheckoutRequest req) {
        return martService.checkout(SecurityUtils.currentUserId(), req);
    }

    @GetMapping("/api/orders")
    public List<OrderDto> orders() { return martService.orders(SecurityUtils.currentUserId()); }

    @GetMapping("/api/orders/{id}")
    public OrderDto order(@PathVariable Long id) { return martService.order(SecurityUtils.currentUserId(), id); }
}
