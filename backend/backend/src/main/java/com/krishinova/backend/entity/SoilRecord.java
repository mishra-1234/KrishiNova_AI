package com.krishinova.backend.entity;

import com.krishinova.backend.enums.SoilType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.Clock;
import java.time.LocalDateTime;

@Entity
@Table(name = "soil_records")
public class SoilRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "Farm is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farm_id", nullable = false)
    private Farm farm;

    @NotNull(message = "Soil type is required")
    @Enumerated(EnumType.STRING)
    @Column(name = "soil_type", nullable = false, length = 30)
    private SoilType soilType;

    @NotNull(message = "pH value is required")
    @DecimalMin(value = "0.0", message = "pH value must be at least 0.0")
    @DecimalMax(value = "14.0", message = "pH value must not exceed 14.0")
    @Column(name = "ph_value", nullable = false)
    private Double phValue;

    @NotNull(message = "Nitrogen is required")
    @PositiveOrZero(message = "Nitrogen cannot be negative")
    @Column(name = "nitrogen", nullable = false)
    private Double nitrogen;

    @NotNull(message = "Phosphorus is required")
    @PositiveOrZero(message = "Phosphorus cannot be negative")
    @Column(name = "phosphorus", nullable = false)
    private Double phosphorus;

    @NotNull(message = "Potassium is required")
    @PositiveOrZero(message = "Potassium cannot be negative")
    @Column(name = "potassium", nullable = false)
    private Double potassium;

    @PositiveOrZero(message = "Organic carbon cannot be negative")
    @Column(name = "organic_carbon")
    private Double organicCarbon;

    @PositiveOrZero(message = "Electrical conductivity cannot be negative")
    @Column(name = "electrical_conductivity")
    private Double electricalConductivity;

    @DecimalMin(value = "0.0", message = "Moisture must be at least 0.0")
    @DecimalMax(value = "100.0", message = "Moisture must not exceed 100.0")
    @Column(name = "moisture")
    private Double moisture;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public SoilRecord() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(Clock.systemDefaultZone());
        this.createdAt = now;
        this.updatedAt = now;
        if (this.recordedAt == null) {
            this.recordedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now(Clock.systemDefaultZone());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Farm getFarm() {
        return farm;
    }

    public void setFarm(Farm farm) {
        this.farm = farm;
    }

    public SoilType getSoilType() {
        return soilType;
    }

    public void setSoilType(SoilType soilType) {
        this.soilType = soilType;
    }

    public Double getPhValue() {
        return phValue;
    }

    public void setPhValue(Double phValue) {
        this.phValue = phValue;
    }

    public Double getNitrogen() {
        return nitrogen;
    }

    public void setNitrogen(Double nitrogen) {
        this.nitrogen = nitrogen;
    }

    public Double getPhosphorus() {
        return phosphorus;
    }

    public void setPhosphorus(Double phosphorus) {
        this.phosphorus = phosphorus;
    }

    public Double getPotassium() {
        return potassium;
    }

    public void setPotassium(Double potassium) {
        this.potassium = potassium;
    }

    public Double getOrganicCarbon() {
        return organicCarbon;
    }

    public void setOrganicCarbon(Double organicCarbon) {
        this.organicCarbon = organicCarbon;
    }

    public Double getElectricalConductivity() {
        return electricalConductivity;
    }

    public void setElectricalConductivity(Double electricalConductivity) {
        this.electricalConductivity = electricalConductivity;
    }

    public Double getMoisture() {
        return moisture;
    }

    public void setMoisture(Double moisture) {
        this.moisture = moisture;
    }

    public LocalDateTime getRecordedAt() {
        return recordedAt;
    }

    public void setRecordedAt(LocalDateTime recordedAt) {
        this.recordedAt = recordedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
