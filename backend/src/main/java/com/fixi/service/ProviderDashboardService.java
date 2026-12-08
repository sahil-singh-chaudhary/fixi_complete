package com.fixi.service;

import com.fixi.dto.CommonDtos.*;
import com.fixi.entity.*;
import com.fixi.exception.ApiException;
import com.fixi.repository.*;
import com.fixi.util.EmailAddresses;
import com.fixi.util.PhoneNumbers;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProviderDashboardService {
    private final ProviderRepository providerRepository;
    private final ProviderAvailabilityRepository availabilityRepository;
    private final ProviderServiceRepository providerServiceRepository;
    private final ServiceEnquiryRepository enquiryRepository;
    private final UserRepository userRepository;
    private final DtoMapper mapper;

    public ProviderDashboardService(ProviderRepository providerRepository,
                                    ProviderAvailabilityRepository availabilityRepository,
                                    ProviderServiceRepository providerServiceRepository,
                                    ServiceEnquiryRepository enquiryRepository,
                                    UserRepository userRepository,
                                    DtoMapper mapper) {
        this.providerRepository = providerRepository;
        this.availabilityRepository = availabilityRepository;
        this.providerServiceRepository = providerServiceRepository;
        this.enquiryRepository = enquiryRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    private Provider require(Long userId) {
        return providerRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Provider profile required"));
    }

    public Map<String, Object> dashboard(Long userId) {
        Provider p = require(userId);
        List<ServiceEnquiry> enquiries = enquiryRepository.findByProviderIdOrderByCreatedAtDesc(p.getId());
        Map<String, Object> m = new HashMap<>();
        m.put("provider", mapper.toDetail(p));
        m.put("enquiryCount", enquiries.size());
        m.put("openEnquiries", enquiries.stream().filter(e ->
                e.getStatus() != EnquiryStatus.COMPLETED && e.getStatus() != EnquiryStatus.CANCELLED
                        && e.getStatus() != EnquiryStatus.REJECTED).count());
        m.put("verificationStatus", p.getVerificationStatus().name());
        return m;
    }

    public ProviderDetailDto profile(Long userId) {
        return mapper.toDetail(require(userId));
    }

    @Transactional
    public ProviderDetailDto updateProfile(Long userId, String businessName, String bio, String city,
                                           String pinCode, String addressLine, String experienceYears,
                                           BigDecimal startingPrice, Boolean availableNow, String serviceAreaNote,
                                           Double latitude, Double longitude,
                                           String fullName, String phone, String email) {
        Provider p = require(userId);
        User u = p.getUser();
        if (fullName != null && !fullName.isBlank()) u.setFullName(fullName.trim());
        if (phone != null) u.setPhone(PhoneNumbers.requireValidOrBlank(phone));
        if (email != null) {
            String next = EmailAddresses.requireValid(email);
            if (!next.equalsIgnoreCase(u.getEmail()) && userRepository.existsByEmailIgnoreCase(next)) {
                throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
            }
            u.setEmail(next);
        }
        userRepository.save(u);
        if (businessName != null) p.setBusinessName(businessName);
        if (bio != null) p.setBio(bio);
        if (city != null) p.setCity(city);
        if (pinCode != null) p.setPinCode(pinCode);
        if (addressLine != null) p.setAddressLine(addressLine);
        if (experienceYears != null) p.setExperienceYears(experienceYears);
        if (startingPrice != null) p.setStartingPrice(startingPrice);
        if (availableNow != null) p.setAvailableNow(availableNow);
        if (serviceAreaNote != null) p.setServiceAreaNote(serviceAreaNote);
        if (latitude != null) p.setLatitude(latitude);
        if (longitude != null) p.setLongitude(longitude);
        return mapper.toDetail(providerRepository.save(p));
    }

    @Transactional
    public List<AvailabilityDto> setAvailability(Long userId, List<AvailabilityDto> slots) {
        Provider p = require(userId);
        availabilityRepository.deleteByProviderId(p.getId());
        for (AvailabilityDto dto : slots) {
            ProviderAvailability a = new ProviderAvailability();
            a.setProvider(p);
            a.setDayOfWeek(dto.dayOfWeek());
            a.setStartTime(dto.startTime());
            a.setEndTime(dto.endTime());
            a.setAvailable(dto.available());
            availabilityRepository.save(a);
        }
        return availabilityRepository.findByProviderIdOrderByDayOfWeekAsc(p.getId()).stream()
                .map(a -> new AvailabilityDto(a.getId(), a.getDayOfWeek(), a.getStartTime(), a.getEndTime(), a.isAvailable()))
                .toList();
    }
}
