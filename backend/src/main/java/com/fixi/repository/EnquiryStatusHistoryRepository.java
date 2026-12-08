package com.fixi.repository;

import com.fixi.entity.EnquiryStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EnquiryStatusHistoryRepository extends JpaRepository<EnquiryStatusHistory, Long> {
    List<EnquiryStatusHistory> findByEnquiryIdOrderByChangedAtAsc(Long enquiryId);
}
