package com.fixi.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

@Entity
@Table(name = "reports")
public class Report {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "reporter_user_id", nullable = false)
    private User reporter;

    private Long targetUserId;
    private Long targetProviderId;
    private Long targetEnquiryId;
    private Long targetReviewId;

    @Column(nullable = false, length = 80)
    private String reason;

    @Column(length = 1000)
    private String details;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @CreationTimestamp
    @Column(nullable = false, updatable = false, columnDefinition = "TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6)")
    private Instant createdAt;

    @PrePersist
    void prePersistTimestamp() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getReporter() { return reporter; }
    public void setReporter(User reporter) { this.reporter = reporter; }
    public Long getTargetUserId() { return targetUserId; }
    public void setTargetUserId(Long targetUserId) { this.targetUserId = targetUserId; }
    public Long getTargetProviderId() { return targetProviderId; }
    public void setTargetProviderId(Long targetProviderId) { this.targetProviderId = targetProviderId; }
    public Long getTargetEnquiryId() { return targetEnquiryId; }
    public void setTargetEnquiryId(Long targetEnquiryId) { this.targetEnquiryId = targetEnquiryId; }
    public Long getTargetReviewId() { return targetReviewId; }
    public void setTargetReviewId(Long targetReviewId) { this.targetReviewId = targetReviewId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
}
