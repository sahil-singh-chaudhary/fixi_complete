package com.fixi.repository;

import com.fixi.entity.Favourite;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FavouriteRepository extends JpaRepository<Favourite, Long> {
    List<Favourite> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Optional<Favourite> findByCustomerIdAndProviderId(Long customerId, Long providerId);
    void deleteByCustomerIdAndProviderId(Long customerId, Long providerId);
    boolean existsByCustomerIdAndProviderId(Long customerId, Long providerId);
}
