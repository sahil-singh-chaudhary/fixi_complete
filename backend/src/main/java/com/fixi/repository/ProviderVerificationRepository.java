package com.fixi.repository;

import com.fixi.entity.ProviderVerification;
import com.fixi.entity.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProviderVerificationRepository extends JpaRepository<ProviderVerification, Long> {
    List<ProviderVerification> findByProviderIdOrderBySubmittedAtDesc(Long providerId);
    List<ProviderVerification> findByStatus(VerificationStatus status);
}
