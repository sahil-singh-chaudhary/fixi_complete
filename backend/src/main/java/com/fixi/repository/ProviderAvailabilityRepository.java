package com.fixi.repository;

import com.fixi.entity.ProviderAvailability;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProviderAvailabilityRepository extends JpaRepository<ProviderAvailability, Long> {
    List<ProviderAvailability> findByProviderIdOrderByDayOfWeekAsc(Long providerId);
    void deleteByProviderId(Long providerId);
}
