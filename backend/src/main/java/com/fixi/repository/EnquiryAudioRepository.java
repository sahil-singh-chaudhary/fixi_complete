package com.fixi.repository;

import com.fixi.entity.EnquiryAudio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EnquiryAudioRepository extends JpaRepository<EnquiryAudio, Long> {
    List<EnquiryAudio> findByEnquiryId(Long enquiryId);
}
