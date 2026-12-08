package com.fixi.repository;

import com.fixi.entity.EnquiryImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EnquiryImageRepository extends JpaRepository<EnquiryImage, Long> {
    List<EnquiryImage> findByEnquiryId(Long enquiryId);
}
