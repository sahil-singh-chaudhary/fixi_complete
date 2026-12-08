package com.fixi.controller;

import com.fixi.dto.CommonDtos.*;
import com.fixi.service.DiscoveryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class DiscoveryController {
    private final DiscoveryService discoveryService;

    public DiscoveryController(DiscoveryService discoveryService) {
        this.discoveryService = discoveryService;
    }

    @GetMapping("/api/categories")
    public List<CategoryDto> categories() {
        return discoveryService.categories();
    }

    @GetMapping("/api/discovery/search")
    public List<ProviderSummaryDto> search(
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Double maxDistanceKm) {
        return discoveryService.search(categoryId, city, q, availableOnly, lat, lon, sort, maxDistanceKm);
    }

    @GetMapping("/api/discovery/nearby")
    public List<ProviderSummaryDto> nearby(
            @RequestParam Double lat,
            @RequestParam Double lon,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Double maxDistanceKm,
            @RequestParam(required = false) String city) {
        return discoveryService.search(categoryId, city, null, true, lat, lon, "distance", maxDistanceKm);
    }

    @GetMapping("/api/discovery/smart-finder")
    public List<ProviderSummaryDto> smartFinder(
            @RequestParam String need,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon) {
        return discoveryService.smartFinder(need, city, lat, lon);
    }

    @GetMapping("/api/providers/{id}")
    public ProviderDetailDto provider(
            @PathVariable Long id,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon) {
        return discoveryService.getProvider(id, lat, lon);
    }

    @PostMapping("/api/discovery/compare")
    public List<ProviderDetailDto> compare(@RequestBody CompareRequest req) {
        return discoveryService.compare(req.providerIds());
    }
}
