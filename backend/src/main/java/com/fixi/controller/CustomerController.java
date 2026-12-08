package com.fixi.controller;

import com.fixi.dto.CommonDtos.CustomerProfileDto;
import com.fixi.dto.CommonDtos.CustomerProfileUpdateRequest;
import com.fixi.security.SecurityUtils;
import com.fixi.service.CustomerProfileService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customer")
public class CustomerController {
    private final CustomerProfileService customerProfileService;

    public CustomerController(CustomerProfileService customerProfileService) {
        this.customerProfileService = customerProfileService;
    }

    @GetMapping("/profile")
    public CustomerProfileDto get() {
        return customerProfileService.get(SecurityUtils.currentUserId());
    }

    @PutMapping("/profile")
    public CustomerProfileDto update(@RequestBody CustomerProfileUpdateRequest req) {
        return customerProfileService.update(SecurityUtils.currentUserId(), req);
    }
}
