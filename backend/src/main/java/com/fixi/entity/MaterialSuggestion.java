package com.fixi.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import java.time.Instant;

@Entity
@Table(name = "material_suggestions")
public class MaterialSuggestion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "enquiry_id", nullable = false)
    private ServiceEnquiry enquiry;

    /** Required for new suggestions (Mart catalog). Legacy free-text rows may be null. */
    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false, length = 160)
    private String materialName;

    private int quantitySuggested = 1;

    @Column(length = 500)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40, columnDefinition = "varchar(40) not null")
    private MaterialDecision customerDecision = MaterialDecision.PENDING;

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
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public String getMaterialName() { return materialName; }
    public void setMaterialName(String materialName) { this.materialName = materialName; }
    public int getQuantitySuggested() { return quantitySuggested; }
    public void setQuantitySuggested(int quantitySuggested) { this.quantitySuggested = quantitySuggested; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public MaterialDecision getCustomerDecision() { return customerDecision; }
    public void setCustomerDecision(MaterialDecision customerDecision) { this.customerDecision = customerDecision; }
    public Instant getCreatedAt() { return createdAt; }
}
