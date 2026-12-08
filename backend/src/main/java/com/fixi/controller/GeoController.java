package com.fixi.controller;

import com.fixi.service.GeoLookupService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/geo")
public class GeoController {
    private final GeoLookupService geoLookupService;

    public GeoController(GeoLookupService geoLookupService) {
        this.geoLookupService = geoLookupService;
    }

    @GetMapping("/reverse")
    public Map<String, Object> reverse(@RequestParam double lat, @RequestParam double lon) {
        return geoLookupService.reverse(lat, lon);
    }
}
