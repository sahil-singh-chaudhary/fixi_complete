package com.fixi.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "provider_services", uniqueConstraints = {
        @UniqueConstraint(name = "uk_provider_category", columnNames = {"provider_id", "category_id"})
})
public class ProviderService {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "provider_id", nullable = false)
    private Provider provider;

    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ServiceCategory category;

    @Column(precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Column(length = 500)
    private String notes;

    private boolean primaryService = false;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Provider getProvider() { return provider; }
    public void setProvider(Provider provider) { this.provider = provider; }
    public ServiceCategory getCategory() { return category; }
    public void setCategory(ServiceCategory category) { this.category = category; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public boolean isPrimaryService() { return primaryService; }
    public void setPrimaryService(boolean primaryService) { this.primaryService = primaryService; }
}
