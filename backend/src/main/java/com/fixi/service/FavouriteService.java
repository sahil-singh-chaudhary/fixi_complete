package com.fixi.service;

import com.fixi.dto.CommonDtos.ProviderSummaryDto;
import com.fixi.entity.Customer;
import com.fixi.entity.Favourite;
import com.fixi.entity.Provider;
import com.fixi.exception.ApiException;
import com.fixi.repository.CustomerRepository;
import com.fixi.repository.FavouriteRepository;
import com.fixi.repository.ProviderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FavouriteService {
    private final FavouriteRepository favouriteRepository;
    private final CustomerRepository customerRepository;
    private final ProviderRepository providerRepository;
    private final DtoMapper mapper;

    public FavouriteService(FavouriteRepository favouriteRepository, CustomerRepository customerRepository,
                            ProviderRepository providerRepository, DtoMapper mapper) {
        this.favouriteRepository = favouriteRepository;
        this.customerRepository = customerRepository;
        this.providerRepository = providerRepository;
        this.mapper = mapper;
    }

    private Customer requireCustomer(Long userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Customer profile required"));
    }

    public List<ProviderSummaryDto> list(Long userId) {
        Customer c = requireCustomer(userId);
        return favouriteRepository.findByCustomerIdOrderByCreatedAtDesc(c.getId()).stream()
                .map(f -> mapper.toSummary(f.getProvider(), null)).toList();
    }

    @Transactional
    public void add(Long userId, Long providerId) {
        Customer c = requireCustomer(userId);
        Provider p = providerRepository.findById(providerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Provider not found"));
        if (!favouriteRepository.existsByCustomerIdAndProviderId(c.getId(), providerId)) {
            Favourite f = new Favourite();
            f.setCustomer(c);
            f.setProvider(p);
            favouriteRepository.save(f);
        }
    }

    @Transactional
    public void remove(Long userId, Long providerId) {
        Customer c = requireCustomer(userId);
        favouriteRepository.deleteByCustomerIdAndProviderId(c.getId(), providerId);
    }
}
