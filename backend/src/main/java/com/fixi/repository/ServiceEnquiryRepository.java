package com.fixi.repository;

import com.fixi.entity.ServiceEnquiry;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceEnquiryRepository extends JpaRepository<ServiceEnquiry, Long> {
    List<ServiceEnquiry> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    List<ServiceEnquiry> findByProviderIdOrderByCreatedAtDesc(Long providerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ServiceEnquiry e where e.id = :id")
    Optional<ServiceEnquiry> findByIdForUpdate(@Param("id") Long id);

    /** Patch legacy rows where ddl-auto added nullable version → Hibernate Long NPE on update. */
    @Modifying
    @Query(value = "UPDATE service_enquiries SET version = 0 WHERE version IS NULL", nativeQuery = true)
    int fixNullOptimisticVersions();

    @Modifying
    @Query(value = "UPDATE service_enquiries SET version = 0 WHERE id = :id AND version IS NULL", nativeQuery = true)
    int fixNullOptimisticVersionForId(@Param("id") Long id);
}
