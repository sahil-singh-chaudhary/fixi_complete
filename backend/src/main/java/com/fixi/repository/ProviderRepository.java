package com.fixi.repository;

import com.fixi.entity.Provider;
import com.fixi.entity.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProviderRepository extends JpaRepository<Provider, Long> {
    Optional<Provider> findByUserId(Long userId);
    List<Provider> findByVerificationStatus(VerificationStatus status);
    List<Provider> findByCityIgnoreCaseAndVerificationStatus(String city, VerificationStatus status);

    @Query("""
        SELECT DISTINCT p FROM Provider p
        JOIN ProviderService ps ON ps.provider = p
        WHERE p.verificationStatus = com.fixi.entity.VerificationStatus.APPROVED
          AND (:categoryId IS NULL OR ps.category.id = :categoryId)
          AND (:city IS NULL OR LOWER(p.city) = LOWER(:city))
          AND (:availableOnly = false OR p.availableNow = true)
          AND (:q IS NULL OR LOWER(p.businessName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(p.bio,'')) LIKE LOWER(CONCAT('%', :q, '%')))
        """)
    List<Provider> search(@Param("categoryId") Long categoryId,
                          @Param("city") String city,
                          @Param("availableOnly") boolean availableOnly,
                          @Param("q") String q);
}
