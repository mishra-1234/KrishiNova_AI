package com.krishinova.backend.dto.request;

import com.krishinova.backend.enums.SoilType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDateTime;

public class SoilRecordRequest {

    @NotNull(message = "Farm ID is required")
    private Long farmId;

    @NotNull(message = "Soil type is required")
    private SoilType soilType;

    @NotNull(message = "pH value is required")
    @DecimalMin(value = "0.0", message = "pH value must be at least 0.0")
    @DecimalMax(value = "14.0", message = "pH value must not exceed 14.0")
    private Double phValue;

    @NotNull(message = "Nitrogen value is required")
    @PositiveOrZero(message = "Nitrogen cannot be negative")
    private Double nitrogen;

    @NotNull(message = "Phosphorus value is required")
    @PositiveOrZero(message = "Phosphorus cannot be negative")
    private Double phosphorus;

    @NotNull(message = "Potassium value is required")
    @PositiveOrZero(message = "Potassium cannot be negative")
    private Double potassium;

    @PositiveOrZero(message = "Organic carbon cannot be negative")
    private Double organicCarbon;

    @PositiveOrZero(message = "Electrical conductivity cannot be negative")
    private Double electricalConductivity;

    @DecimalMin(value = "0.0", message = "Moisture must be at least 0.0")
    @DecimalMax(value = "100.0", message = "Moisture must not exceed 100.0")
    private Double moisture;

    private LocalDateTime recordedAt;

    public SoilRecordRequest() {
    }

    public Long getFarmId() {
        return farmId;
    }

    public void setFarmId(Long farmId) {
        this.farmId = farmId;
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
}
