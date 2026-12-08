package com.fixi.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

@Entity
@Table(name = "enquiry_audio")
public class EnquiryAudio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "enquiry_id", nullable = false)
    private ServiceEnquiry enquiry;

    @Column(nullable = false, length = 255)
    private String filePath;

    @Column(length = 80)
    private String contentType;

    private Long durationMs;
    private Long fileSizeBytes;

    @CreationTimestamp
    @Column(nullable = false, updatable = false, columnDefinition = "TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6)")
    private Instant uploadedAt;

    @PrePersist
    void prePersistTimestamp() {
        if (uploadedAt == null) {
            uploadedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ServiceEnquiry getEnquiry() { return enquiry; }
    public void setEnquiry(ServiceEnquiry enquiry) { this.enquiry = enquiry; }
    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
    public Long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(Long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    public Instant getUploadedAt() { return uploadedAt; }
}
