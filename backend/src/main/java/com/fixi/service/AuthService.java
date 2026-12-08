package com.fixi.service;

import com.fixi.dto.AuthDtos.*;
import com.fixi.entity.*;
import com.fixi.exception.ApiException;
import com.fixi.repository.*;
import com.fixi.security.JwtService;
import com.fixi.util.EmailAddresses;
import com.fixi.util.PhoneNumbers;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final ProviderRepository providerRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ProviderServiceRepository providerServiceRepository;
    private final ProviderAvailabilityRepository availabilityRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, CustomerRepository customerRepository,
                       ProviderRepository providerRepository, ServiceCategoryRepository categoryRepository,
                       ProviderServiceRepository providerServiceRepository,
                       ProviderAvailabilityRepository availabilityRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.providerRepository = providerRepository;
        this.categoryRepository = categoryRepository;
        this.providerServiceRepository = providerServiceRepository;
        this.availabilityRepository = availabilityRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registerCustomer(CustomerRegisterRequest req) {
        String email = EmailAddresses.requireValid(req.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName().trim());
        user.setPhone(PhoneNumbers.requireValidOrBlank(req.phone()));
        user.setRole(Role.CUSTOMER);
        user = userRepository.save(user);

        Customer customer = new Customer();
        customer.setUser(user);
        customer.setAddressLine(req.addressLine());
        customer.setCity(req.city());
        customer.setPinCode(req.pinCode());
        if (req.latitude() != null) customer.setLatitude(req.latitude());
        if (req.longitude() != null) customer.setLongitude(req.longitude());
        customer = customerRepository.save(customer);
        return toAuth(user, customer.getId(), null);
    }

    @Transactional
    public AuthResponse registerProvider(ProviderRegisterRequest req) {
        String email = EmailAddresses.requireValid(req.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already registered");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setFullName(req.fullName().trim());
        user.setPhone(PhoneNumbers.requireValidOrBlank(req.phone()));
        user.setRole(Role.PROVIDER);
        user = userRepository.save(user);

        Provider provider = new Provider();
        provider.setUser(user);
        provider.setBusinessName(req.businessName().trim());
        provider.setBio(req.bio());
        provider.setCity(req.city());
        provider.setPinCode(req.pinCode());
        provider.setAddressLine(req.addressLine());
        provider.setExperienceYears(req.experienceYears());
        provider.setStartingPrice(req.startingPrice());
        provider.setServiceAreaNote(req.serviceAreaNote());
        if (req.latitude() != null) provider.setLatitude(req.latitude());
        if (req.longitude() != null) provider.setLongitude(req.longitude());
        provider.setVerificationStatus(VerificationStatus.PENDING);
        provider = providerRepository.save(provider);

        if (req.categoryIds() != null) {
            boolean first = true;
            for (Long catId : req.categoryIds()) {
                ServiceCategory cat = categoryRepository.findById(catId)
                        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid category: " + catId));
                ProviderService ps = new ProviderService();
                ps.setProvider(provider);
                ps.setCategory(cat);
                ps.setBasePrice(req.startingPrice());
                ps.setPrimaryService(first);
                providerServiceRepository.save(ps);
                first = false;
            }
        }

        for (int d = 1; d <= 5; d++) {
            ProviderAvailability a = new ProviderAvailability();
            a.setProvider(provider);
            a.setDayOfWeek(d);
            a.setStartTime("09:00");
            a.setEndTime("18:00");
            a.setAvailable(true);
            availabilityRepository.save(a);
        }
        return toAuth(user, provider.getId(), provider.getVerificationStatus().name());
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email() == null ? "" : req.email().trim().toLowerCase();
        if (email.isEmpty()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Account is inactive");
        }
        Long profileId = null;
        String verification = null;
        if (user.getRole() == Role.CUSTOMER) {
            profileId = customerRepository.findByUserId(user.getId()).map(Customer::getId).orElse(null);
        } else if (user.getRole() == Role.PROVIDER) {
            Provider p = providerRepository.findByUserId(user.getId()).orElse(null);
            if (p != null) {
                profileId = p.getId();
                verification = p.getVerificationStatus().name();
            }
        }
        return toAuth(user, profileId, verification);
    }

    public AuthResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        Long profileId = null;
        String verification = null;
        if (user.getRole() == Role.CUSTOMER) {
            profileId = customerRepository.findByUserId(user.getId()).map(Customer::getId).orElse(null);
        } else if (user.getRole() == Role.PROVIDER) {
            Provider p = providerRepository.findByUserId(user.getId()).orElse(null);
            if (p != null) {
                profileId = p.getId();
                verification = p.getVerificationStatus().name();
            }
        }
        return toAuth(user, profileId, verification);
    }

    private AuthResponse toAuth(User user, Long profileId, String verification) {
        return new AuthResponse(jwtService.generateToken(user), user.getId(), user.getEmail(),
                user.getFullName(), user.getRole(), profileId, verification);
    }
}
