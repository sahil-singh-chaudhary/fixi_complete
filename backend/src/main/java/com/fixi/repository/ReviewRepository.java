package com.fixi.repository;

import com.fixi.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByProviderIdAndVisibleTrueOrderByCreatedAtDesc(Long providerId);
    Optional<Review> findByEnquiryId(Long enquiryId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.provider.id = :providerId AND r.visible = true")
    Double averageRating(@Param("providerId") Long providerId);

    @Query("SELECT COUNT(r) FROM Review r WHERE r.provider.id = :providerId AND r.visible = true")
    long countVisible(@Param("providerId") Long providerId);
}
