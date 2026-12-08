package com.fixi.repository;

import com.fixi.entity.ServiceCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ServiceCategoryRepository extends JpaRepository<ServiceCategory, Long> {
    List<ServiceCategory> findByActiveTrueOrderBySortOrderAsc();
    Optional<ServiceCategory> findBySlug(String slug);
    boolean existsBySlug(String slug);
}
