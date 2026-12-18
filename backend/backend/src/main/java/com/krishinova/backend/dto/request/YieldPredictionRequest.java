package com.krishinova.backend.dto.request;

import com.krishinova.backend.enums.IrrigationType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public class YieldPredictionRequest {

    @NotNull(message = "Farm ID is required")
    private Long farmId;

    @NotNull(message = "Crop ID is required")
    private Long cropId;

    @NotNull(message = "Cultivated area is required")
    @Positive(message = "Cultivated area must be greater than zero")
    private Double cultivatedArea;

    @NotNull(message = "Soil pH is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "14.0")
    private Double soilPh;

    @NotNull(message = "Nitrogen is required")
    @PositiveOrZero
    private Double nitrogen;

    @NotNull(message = "Phosphorus is required")
    @PositiveOrZero
    private Double phosphorus;

    @NotNull(message = "Potassium is required")
    @PositiveOrZero
    private Double potassium;

    @NotNull(message = "Rainfall is required")
    @PositiveOrZero
    private Double rainfall;

    @NotNull(message = "Temperature is required")
    private Double temperature;

    @NotNull(message = "Irrigation type is required")
    private IrrigationType irrigationType;

    @PositiveOrZero
    private Double fertilizerUsageKgPerAcre;

    @NotNull(message = "Sowing date is required")
    private LocalDate sowingDate;

    public YieldPredictionRequest() {
    }

    public Long getFarmId() {
        return farmId;
    }

    public void setFarmId(Long farmId) {
        this.farmId = farmId;
    }

    public Long getCropId() {
        return cropId;
    }

    public void setCropId(Long cropId) {
        this.cropId = cropId;
    }

    public Double getCultivatedArea() {
        return cultivatedArea;
    }

    public void setCultivatedArea(Double cultivatedArea) {
        this.cultivatedArea = cultivatedArea;
    }

    public Double getSoilPh() {
        return soilPh;
    }

    public void setSoilPh(Double soilPh) {
        this.soilPh = soilPh;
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

    public Double getRainfall() {
        return rainfall;
    }

    public void setRainfall(Double rainfall) {
        this.rainfall = rainfall;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public IrrigationType getIrrigationType() {
        return irrigationType;
    }

    public void setIrrigationType(IrrigationType irrigationType) {
        this.irrigationType = irrigationType;
    }

    public Double getFertilizerUsageKgPerAcre() {
        return fertilizerUsageKgPerAcre;
    }

    public void setFertilizerUsageKgPerAcre(Double fertilizerUsageKgPerAcre) {
        this.fertilizerUsageKgPerAcre = fertilizerUsageKgPerAcre;
    }

    public LocalDate getSowingDate() {
        return sowingDate;
    }

    public void setSowingDate(LocalDate sowingDate) {
        this.sowingDate = sowingDate;
    }
}
