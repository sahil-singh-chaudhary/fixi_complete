package com.fixi.controller;

import com.fixi.dto.CommonDtos.*;
import com.fixi.security.SecurityUtils;
import com.fixi.service.ProviderDashboardService;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/provider")
public class ProviderController {
    private final ProviderDashboardService providerDashboardService;

    public ProviderController(ProviderDashboardService providerDashboardService) {
        this.providerDashboardService = providerDashboardService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return providerDashboardService.dashboard(SecurityUtils.currentUserId());
    }

    @GetMapping("/profile")
    public ProviderDetailDto getProfile() {
        return providerDashboardService.profile(SecurityUtils.currentUserId());
    }

    @PutMapping("/profile")
    public ProviderDetailDto update(@RequestBody Map<String, Object> body) {
        return providerDashboardService.updateProfile(
                SecurityUtils.currentUserId(),
                (String) body.get("businessName"),
                (String) body.get("bio"),
                (String) body.get("city"),
                (String) body.get("pinCode"),
                (String) body.get("addressLine"),
                (String) body.get("experienceYears"),
                body.get("startingPrice") != null ? new BigDecimal(body.get("startingPrice").toString()) : null,
                body.get("availableNow") != null ? (Boolean) body.get("availableNow") : null,
                (String) body.get("serviceAreaNote"),
                body.get("latitude") != null ? ((Number) body.get("latitude")).doubleValue() : null,
                body.get("longitude") != null ? ((Number) body.get("longitude")).doubleValue() : null,
                (String) body.get("fullName"),
                (String) body.get("phone"),
                (String) body.get("email")
        );
    }

    @PutMapping("/availability")
    public List<AvailabilityDto> availability(@RequestBody List<AvailabilityDto> slots) {
        return providerDashboardService.setAvailability(SecurityUtils.currentUserId(), slots);
    }
}
