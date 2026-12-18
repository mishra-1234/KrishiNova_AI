package com.krishinova.backend.entity;

import com.krishinova.backend.enums.IrrigationType;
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
import jakarta.persistence.Table;

import java.time.Clock;
import java.time.LocalDateTime;

@Entity
@Table(name = "irrigation_recommendations")
public class IrrigationRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "farmer_id", nullable = false)
    private User farmer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "farm_id")
    private Farm farm;

    @Column(name = "crop_name", nullable = false, length = 100)
    private String cropName;

    @Enumerated(EnumType.STRING)
    @Column(name = "soil_type", nullable = false, length = 30)
    private SoilType soilType;

    @Column(name = "soil_moisture", nullable = false)
    private Double soilMoisture;

    @Column(name = "temperature", nullable = false)
    private Double temperature;

    @Column(name = "humidity", nullable = false)
    private Double humidity;

    @Column(name = "rainfall", nullable = false)
    private Double rainfall;

    @Column(name = "cultivated_area", nullable = false)
    private Double cultivatedArea;

    @Enumerated(EnumType.STRING)
    @Column(name = "irrigation_type", nullable = false, length = 30)
    private IrrigationType irrigationType;

    @Column(name = "suggested_water_liters_per_acre", nullable = false)
    private Double suggestedWaterLitersPerAcre;

    @Column(name = "irrigation_frequency_days", nullable = false)
    private Integer irrigationFrequencyDays;

    @Column(name = "irrigation_needed_now", nullable = false)
    private Boolean irrigationNeededNow;

    @Column(name = "explanation", nullable = false, length = 800)
    private String explanation;

    @Column(name = "limitations", nullable = false, length = 500)
    private String limitations;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public IrrigationRecommendation() {
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now(Clock.systemDefaultZone());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getFarmer() {
        return farmer;
    }

    public void setFarmer(User farmer) {
        this.farmer = farmer;
    }

    public Farm getFarm() {
        return farm;
    }

    public void setFarm(Farm farm) {
        this.farm = farm;
    }

    public String getCropName() {
        return cropName;
    }

    public void setCropName(String cropName) {
        this.cropName = cropName;
    }

    public SoilType getSoilType() {
        return soilType;
    }

    public void setSoilType(SoilType soilType) {
        this.soilType = soilType;
    }

    public Double getSoilMoisture() {
        return soilMoisture;
    }

    public void setSoilMoisture(Double soilMoisture) {
        this.soilMoisture = soilMoisture;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Double getHumidity() {
        return humidity;
    }

    public void setHumidity(Double humidity) {
        this.humidity = humidity;
    }

    public Double getRainfall() {
        return rainfall;
    }

    public void setRainfall(Double rainfall) {
        this.rainfall = rainfall;
    }

    public Double getCultivatedArea() {
        return cultivatedArea;
    }

    public void setCultivatedArea(Double cultivatedArea) {
        this.cultivatedArea = cultivatedArea;
    }

    public IrrigationType getIrrigationType() {
        return irrigationType;
    }

    public void setIrrigationType(IrrigationType irrigationType) {
        this.irrigationType = irrigationType;
    }

    public Double getSuggestedWaterLitersPerAcre() {
        return suggestedWaterLitersPerAcre;
    }

    public void setSuggestedWaterLitersPerAcre(Double suggestedWaterLitersPerAcre) {
        this.suggestedWaterLitersPerAcre = suggestedWaterLitersPerAcre;
    }

    public Integer getIrrigationFrequencyDays() {
        return irrigationFrequencyDays;
    }

    public void setIrrigationFrequencyDays(Integer irrigationFrequencyDays) {
        this.irrigationFrequencyDays = irrigationFrequencyDays;
    }

    public Boolean getIrrigationNeededNow() {
        return irrigationNeededNow;
    }

    public void setIrrigationNeededNow(Boolean irrigationNeededNow) {
        this.irrigationNeededNow = irrigationNeededNow;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getLimitations() {
        return limitations;
    }

    public void setLimitations(String limitations) {
        this.limitations = limitations;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
