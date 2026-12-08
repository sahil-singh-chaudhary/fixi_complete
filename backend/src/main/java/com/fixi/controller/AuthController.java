package com.fixi.controller;

import com.fixi.dto.AuthDtos.*;
import com.fixi.security.SecurityUtils;
import com.fixi.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register/customer")
    public AuthResponse registerCustomer(@Valid @RequestBody CustomerRegisterRequest req) {
        return authService.registerCustomer(req);
    }

    @PostMapping("/register/provider")
    public AuthResponse registerProvider(@Valid @RequestBody ProviderRegisterRequest req) {
        return authService.registerProvider(req);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @GetMapping("/me")
    public AuthResponse me() {
        return authService.me(SecurityUtils.currentUserId());
    }
}
