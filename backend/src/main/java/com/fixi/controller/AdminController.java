package com.fixi.controller;

import com.fixi.dto.CommonDtos.*;
import com.fixi.entity.Report;
import com.fixi.security.SecurityUtils;
import com.fixi.service.AdminService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/stats")
    public AdminStatsDto stats() { return adminService.stats(); }

    @GetMapping("/users")
    public List<Map<String, Object>> users() { return adminService.users(); }

    @PatchMapping("/users/{id}/active")
    public MessageResponse setActive(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        adminService.setUserActive(id, Boolean.TRUE.equals(body.get("active")));
        return new MessageResponse("Updated");
    }

    @GetMapping("/providers")
    public List<Map<String, Object>> providers() { return adminService.allProviders(); }

    @GetMapping("/providers/pending")
    public List<Map<String, Object>> pending() { return adminService.pendingProviders(); }

    @PostMapping("/providers/{id}/verify")
    public Map<String, Object> verify(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean approve = Boolean.TRUE.equals(body.get("approve"));
        String notes = body.get("notes") != null ? body.get("notes").toString() : null;
        return adminService.verifyProvider(id, approve, notes, SecurityUtils.currentUserId());
    }

    @PostMapping("/categories")
    public CategoryDto upsertCategory(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") != null ? ((Number) body.get("id")).longValue() : null;
        Integer sort = body.get("sortOrder") != null ? ((Number) body.get("sortOrder")).intValue() : null;
        Boolean active = body.get("active") != null ? (Boolean) body.get("active") : null;
        return adminService.upsertCategory(id, (String) body.get("slug"), (String) body.get("nameEn"),
                (String) body.get("nameHi"), (String) body.get("descriptionEn"), (String) body.get("descriptionHi"),
                (String) body.get("iconKey"), sort, active);
    }

    @PostMapping("/products")
    public ProductDto upsertProduct(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") != null ? ((Number) body.get("id")).longValue() : null;
        Long categoryId = body.get("categoryId") != null ? ((Number) body.get("categoryId")).longValue() : null;
        BigDecimal price = body.get("price") != null ? new BigDecimal(body.get("price").toString()) : null;
        Integer stock = body.get("stockQty") != null ? ((Number) body.get("stockQty")).intValue() : null;
        Boolean active = body.get("active") != null ? (Boolean) body.get("active") : null;
        return adminService.upsertProduct(id, categoryId, (String) body.get("nameEn"), (String) body.get("nameHi"),
                (String) body.get("descriptionEn"), (String) body.get("descriptionHi"), price, stock,
                (String) body.get("unitLabel"), active);
    }

    @GetMapping("/orders")
    public List<OrderDto> orders() { return adminService.allOrders(); }

    @PatchMapping("/orders/{id}/status")
    public MessageResponse orderStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        adminService.setOrderStatus(id, body.get("status"));
        return new MessageResponse("Order updated");
    }

    @GetMapping("/reviews")
    public List<ReviewDto> reviews() { return adminService.allReviews(); }

    @PatchMapping("/reviews/{id}/visibility")
    public MessageResponse reviewVis(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        adminService.setReviewVisible(id, Boolean.TRUE.equals(body.get("visible")));
        return new MessageResponse("Review updated");
    }

    @GetMapping("/reports")
    public List<Report> reports() { return adminService.reports(); }

    @PatchMapping("/reports/{id}")
    public Report report(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return adminService.updateReport(id, body.get("status"));
    }
}
