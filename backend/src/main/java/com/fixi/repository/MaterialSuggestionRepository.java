package com.fixi.repository;

import com.fixi.entity.MaterialSuggestion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MaterialSuggestionRepository extends JpaRepository<MaterialSuggestion, Long> {
    List<MaterialSuggestion> findByEnquiryId(Long enquiryId);
}
