package com.fixi.repository;

import com.fixi.entity.RepairEstimate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RepairEstimateRepository extends JpaRepository<RepairEstimate, Long> {
    List<RepairEstimate> findByEnquiryIdOrderByCreatedAtDesc(Long enquiryId);
}
