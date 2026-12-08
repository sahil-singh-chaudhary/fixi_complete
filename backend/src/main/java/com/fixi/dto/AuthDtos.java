package com.fixi.dto;

import com.fixi.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    /** Login accepts any non-blank email string; AuthService matches case-insensitively. */
    public record LoginRequest(
            @NotBlank String email,
            @NotBlank String password
    ) {}

    public record CustomerRegisterRequest(
            @NotBlank @Size(max = 180) String email,
            @NotBlank @Size(min = 6, max = 72) String password,
            @NotBlank @Size(max = 120) String fullName,
            @Size(max = 20) String phone,
            @Size(max = 255) String addressLine,
            @Size(max = 100) String city,
            @Size(max = 12) String pinCode,
            Double latitude,
            Double longitude
    ) {}

    public record ProviderRegisterRequest(
            @NotBlank @Size(max = 180) String email,
            @NotBlank @Size(min = 6, max = 72) String password,
            @NotBlank @Size(max = 120) String fullName,
            @Size(max = 20) String phone,
            @NotBlank @Size(max = 160) String businessName,
            @Size(max = 1000) String bio,
            @Size(max = 100) String city,
            @Size(max = 12) String pinCode,
            @Size(max = 255) String addressLine,
            @Size(max = 40) String experienceYears,
            java.math.BigDecimal startingPrice,
            java.util.List<Long> categoryIds,
            @Size(max = 500) String serviceAreaNote,
            Double latitude,
            Double longitude
    ) {}

    public record AuthResponse(
            String token,
            Long userId,
            String email,
            String fullName,
            Role role,
            Long profileId,
            String verificationStatus
    ) {}
}
