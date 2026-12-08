package com.fixi.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class CommonDtos {
    private CommonDtos() {}

    public record MessageResponse(String message) {}

    public record CategoryDto(Long id, String slug, String nameEn, String nameHi,
                              String descriptionEn, String descriptionHi, String iconKey,
                              boolean needsMaterials, int sortOrder) {}

    public record ProviderSummaryDto(
            Long id, String businessName, String city, String pinCode,
            Double latitude, Double longitude,
            String experienceYears, BigDecimal startingPrice, boolean availableNow,
            String verificationStatus, Double averageRating, Long reviewCount,
            Double distanceKm, List<String> categories, String profilePhotoPath
    ) {}

    public record ProviderDetailDto(
            Long id, Long ownerUserId, String businessName, String bio, String city, String pinCode,
            String addressLine, Double latitude, Double longitude, String experienceYears,
            BigDecimal startingPrice, boolean availableNow, String verificationStatus,
            String serviceAreaNote, String profilePhotoPath, String phone,
            String fullName, String email,
            Double averageRating, Long reviewCount, Double distanceKm,
            List<ProviderServiceDto> services,
            List<AvailabilityDto> availability,
            List<ReviewDto> reviews
    ) {}

    public record ProviderServiceDto(Long id, Long categoryId, String categoryNameEn, String categoryNameHi,
                                     BigDecimal basePrice, String notes, boolean primaryService) {}

    public record AvailabilityDto(Long id, int dayOfWeek, String startTime, String endTime, boolean available) {}

    public record ReviewDto(Long id, int rating, String comment, String customerName, Instant createdAt) {}

    public record EnquiryRequest(
            Long providerId, Long categoryId,
            @jakarta.validation.constraints.NotBlank String title,
            @jakarta.validation.constraints.NotBlank String description,
            String preferredTimeNote, String locationNote
    ) {}

    public record EnquiryDto(
            Long id, Long customerId, Long customerUserId, String customerName,
            Long providerId, Long providerUserId, String providerName,
            Long categoryId, String categoryName, boolean needsMaterials,
            String title, String description,
            String preferredTimeNote, String locationNote, String status, String providerResponse,
            Instant createdAt, Instant updatedAt,
            List<MediaDto> audio, List<MediaDto> images,
            List<StatusHistoryDto> timeline
    ) {}

    public record MediaDto(Long id, String url, String contentType, Long sizeBytes, Long durationMs, String caption) {}

    public record StatusHistoryDto(String fromStatus, String toStatus, String note, Instant changedAt) {}

    public record StatusUpdateRequest(
            @jakarta.validation.constraints.NotBlank String status,
            String note, String providerResponse
    ) {}

    public record ProductDto(Long id, Long categoryId, String categoryNameEn, String categoryNameHi,
                             String nameEn, String nameHi, String descriptionEn, String descriptionHi,
                             BigDecimal price, int stockQty, String unitLabel, String imagePath, boolean active) {}

    public record ProductCategoryDto(Long id, String slug, String nameEn, String nameHi, int sortOrder) {}

    public record CartItemDto(Long id, Long productId, String nameEn, String nameHi,
                              BigDecimal unitPrice, int quantity, BigDecimal lineTotal, int stockQty) {}

    public record CartDto(List<CartItemDto> items, BigDecimal total) {}

    public record OrderDto(Long id, String orderNumber, String status, BigDecimal totalAmount,
                           String shippingAddress, String city, String pinCode,
                           boolean demoPayment, String paymentLabel, Instant createdAt,
                           List<OrderItemDto> items) {}

    public record OrderItemDto(Long productId, String nameEn, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}

    public record EstimateRequest(BigDecimal labourCost, BigDecimal materialsCost,
                                  Integer estimatedHours, String notes) {}

    public record EstimateDto(Long id, Long enquiryId, BigDecimal labourCost, BigDecimal materialsCost,
                              BigDecimal totalCost, Integer estimatedHours, String notes, Instant createdAt) {}

    public record MaterialRequest(
            @jakarta.validation.constraints.NotNull Long productId,
            int quantitySuggested,
            String notes
    ) {}

    public record MaterialDto(
            Long id, Long enquiryId, Long productId, String materialName,
            String productNameEn, String productDescriptionEn, BigDecimal unitPrice, String martUrl,
            int quantitySuggested, String notes, String customerDecision, Instant createdAt
    ) {}

    public record MaterialDecisionRequest(
            @jakarta.validation.constraints.NotBlank String decision
    ) {}

    public record CheckoutRequest(String shippingAddress, String city, String pinCode,
                                  java.util.List<Long> materialSuggestionIds) {}

    public record AdminStatsDto(long users, long customers, long providers, long pendingVerifications,
                                long enquiries, long products, long orders, long reviews, long openReports) {}

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}

    public record CompareRequest(List<Long> providerIds) {}

    /** Logged-in customer account profile (view + edit). */
    public record CustomerProfileDto(
            Long id, Long userId, String email, String fullName, String phone,
            String addressLine, String city, String pinCode,
            Double latitude, Double longitude
    ) {}

    public record CustomerProfileUpdateRequest(
            String fullName, String phone, String email,
            String addressLine, String city, String pinCode,
            Double latitude, Double longitude
    ) {}
}
