package com.fixi.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "repair_estimates")
public class RepairEstimate {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "enquiry_id", nullable = false)
    private ServiceEnquiry enquiry;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal labourCost;

    @Column(precision = 12, scale = 2)
    private BigDecimal materialsCost = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalCost;

    @Column(length = 1000)
    private String notes;

    private Integer estimatedHours;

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
    public ServiceEnquiry getEnquiry() { return enquiry; }
    public void setEnquiry(ServiceEnquiry enquiry) { this.enquiry = enquiry; }
    public BigDecimal getLabourCost() { return labourCost; }
    public void setLabourCost(BigDecimal labourCost) { this.labourCost = labourCost; }
    public BigDecimal getMaterialsCost() { return materialsCost; }
    public void setMaterialsCost(BigDecimal materialsCost) { this.materialsCost = materialsCost; }
    public BigDecimal getTotalCost() { return totalCost; }
    public void setTotalCost(BigDecimal totalCost) { this.totalCost = totalCost; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Integer getEstimatedHours() { return estimatedHours; }
    public void setEstimatedHours(Integer estimatedHours) { this.estimatedHours = estimatedHours; }
    public Instant getCreatedAt() { return createdAt; }
}
