package com.fixi.controller;

import com.fixi.dto.CommonDtos.MessageResponse;
import com.fixi.dto.CommonDtos.ProviderSummaryDto;
import com.fixi.security.SecurityUtils;
import com.fixi.service.FavouriteService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favourites")
public class FavouriteController {
    private final FavouriteService favouriteService;

    public FavouriteController(FavouriteService favouriteService) {
        this.favouriteService = favouriteService;
    }

    @GetMapping
    public List<ProviderSummaryDto> list() {
        return favouriteService.list(SecurityUtils.currentUserId());
    }

    @PostMapping("/{providerId}")
    public MessageResponse add(@PathVariable Long providerId) {
        favouriteService.add(SecurityUtils.currentUserId(), providerId);
        return new MessageResponse("Added to favourites");
    }

    @DeleteMapping("/{providerId}")
    public MessageResponse remove(@PathVariable Long providerId) {
        favouriteService.remove(SecurityUtils.currentUserId(), providerId);
        return new MessageResponse("Removed from favourites");
    }
}
