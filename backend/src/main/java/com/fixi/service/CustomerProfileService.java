package com.fixi.service;

import com.fixi.dto.CommonDtos.CustomerProfileDto;
import com.fixi.dto.CommonDtos.CustomerProfileUpdateRequest;
import com.fixi.entity.Customer;
import com.fixi.entity.User;
import com.fixi.exception.ApiException;
import com.fixi.repository.CustomerRepository;
import com.fixi.repository.UserRepository;
import com.fixi.util.EmailAddresses;
import com.fixi.util.PhoneNumbers;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerProfileService {
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public CustomerProfileService(CustomerRepository customerRepository, UserRepository userRepository) {
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    private Customer require(Long userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Customer profile required"));
    }

    public CustomerProfileDto get(Long userId) {
        return toDto(require(userId));
    }

    @Transactional
    public CustomerProfileDto update(Long userId, CustomerProfileUpdateRequest req) {
        if (req == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Profile body is required");
        }
        Customer c = require(userId);
        User u = c.getUser();
        if (req.fullName() != null && !req.fullName().isBlank()) {
            u.setFullName(req.fullName().trim());
        }
        if (req.phone() != null) {
            u.setPhone(PhoneNumbers.requireValidOrBlank(req.phone()));
        }
        if (req.email() != null) {
            String email = EmailAddresses.requireValid(req.email());
            if (!email.equalsIgnoreCase(u.getEmail()) && userRepository.existsByEmailIgnoreCase(email)) {
                throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
            }
            u.setEmail(email);
        }
        userRepository.save(u);
        if (req.addressLine() != null) c.setAddressLine(req.addressLine().trim());
        if (req.city() != null) c.setCity(req.city().trim());
        if (req.pinCode() != null) c.setPinCode(req.pinCode().trim());
        if (req.latitude() != null) c.setLatitude(req.latitude());
        if (req.longitude() != null) c.setLongitude(req.longitude());
        return toDto(customerRepository.save(c));
    }

    private CustomerProfileDto toDto(Customer c) {
        User u = c.getUser();
        return new CustomerProfileDto(
                c.getId(), u.getId(), u.getEmail(), u.getFullName(), u.getPhone(),
                c.getAddressLine(), c.getCity(), c.getPinCode(),
                c.getLatitude(), c.getLongitude()
        );
    }
}
