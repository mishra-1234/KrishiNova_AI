package com.krishinova.backend.entity;

import com.krishinova.backend.enums.Season;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Clock;
import java.time.LocalDateTime;

@Entity
@Table(name = "crops")
public class Crop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "category", nullable = false, length = 60)
    private String category;

    @Column(name = "scientific_name", length = 150)
    private String scientificName;

    @Enumerated(EnumType.STRING)
    @Column(name = "growing_season", nullable = false, length = 30)
    private Season growingSeason;

    @Column(name = "suitable_soil_types", nullable = false, length = 200)
    private String suitableSoilTypes;

    @Column(name = "min_temperature_c", nullable = false)
    private Double minTemperatureC;

    @Column(name = "max_temperature_c", nullable = false)
    private Double maxTemperatureC;

    @Column(name = "min_ph", nullable = false)
    private Double minPh;

    @Column(name = "max_ph", nullable = false)
    private Double maxPh;

    @Column(name = "water_requirement", nullable = false, length = 100)
    private String waterRequirement;

    @Column(name = "growth_duration_days", nullable = false)
    private Integer growthDurationDays;

    @Column(name = "baseline_yield_per_acre", nullable = false)
    private Double baselineYieldPerAcre;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Crop() {
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(Clock.systemDefaultZone());
        this.createdAt = now;
        this.updatedAt = now;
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getScientificName() {
        return scientificName;
    }

    public void setScientificName(String scientificName) {
        this.scientificName = scientificName;
    }

    public Season getGrowingSeason() {
        return growingSeason;
    }

    public void setGrowingSeason(Season growingSeason) {
        this.growingSeason = growingSeason;
    }

    public String getSuitableSoilTypes() {
        return suitableSoilTypes;
    }

    public void setSuitableSoilTypes(String suitableSoilTypes) {
        this.suitableSoilTypes = suitableSoilTypes;
    }

    public Double getMinTemperatureC() {
        return minTemperatureC;
    }

    public void setMinTemperatureC(Double minTemperatureC) {
        this.minTemperatureC = minTemperatureC;
    }

    public Double getMaxTemperatureC() {
        return maxTemperatureC;
    }

    public void setMaxTemperatureC(Double maxTemperatureC) {
        this.maxTemperatureC = maxTemperatureC;
    }

    public Double getMinPh() {
        return minPh;
    }

    public void setMinPh(Double minPh) {
        this.minPh = minPh;
    }

    public Double getMaxPh() {
        return maxPh;
    }

    public void setMaxPh(Double maxPh) {
        this.maxPh = maxPh;
    }

    public String getWaterRequirement() {
        return waterRequirement;
    }

    public void setWaterRequirement(String waterRequirement) {
        this.waterRequirement = waterRequirement;
    }

    public Integer getGrowthDurationDays() {
        return growthDurationDays;
    }

    public void setGrowthDurationDays(Integer growthDurationDays) {
        this.growthDurationDays = growthDurationDays;
    }

    public Double getBaselineYieldPerAcre() {
        return baselineYieldPerAcre;
    }

    public void setBaselineYieldPerAcre(Double baselineYieldPerAcre) {
        this.baselineYieldPerAcre = baselineYieldPerAcre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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
