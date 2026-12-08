package com.fixi.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

@Entity
@Table(name = "enquiry_status_history")
public class EnquiryStatusHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "enquiry_id", nullable = false)
    private ServiceEnquiry enquiry;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40, columnDefinition = "varchar(40) not null")
    private EnquiryStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40, columnDefinition = "varchar(40) not null")
    private EnquiryStatus toStatus;

    @Column(length = 500)
    private String note;

    private Long changedByUserId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false, columnDefinition = "TIMESTAMP(6) DEFAULT CURRENT_TIMESTAMP(6)")
    private Instant changedAt;

    @PrePersist
    void prePersistTimestamp() {
        if (changedAt == null) {
            changedAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ServiceEnquiry getEnquiry() { return enquiry; }
    public void setEnquiry(ServiceEnquiry enquiry) { this.enquiry = enquiry; }
    public EnquiryStatus getFromStatus() { return fromStatus; }
    public void setFromStatus(EnquiryStatus fromStatus) { this.fromStatus = fromStatus; }
    public EnquiryStatus getToStatus() { return toStatus; }
    public void setToStatus(EnquiryStatus toStatus) { this.toStatus = toStatus; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Long getChangedByUserId() { return changedByUserId; }
    public void setChangedByUserId(Long changedByUserId) { this.changedByUserId = changedByUserId; }
    public Instant getChangedAt() { return changedAt; }
}
