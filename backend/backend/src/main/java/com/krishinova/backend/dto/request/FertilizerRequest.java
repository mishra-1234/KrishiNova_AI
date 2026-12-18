package com.krishinova.backend.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public class FertilizerRequest {

    private Long farmId;

    @NotBlank(message = "Crop name is required")
    private String cropName;

    @NotNull(message = "Nitrogen is required")
    @PositiveOrZero
    private Double nitrogen;

    @NotNull(message = "Phosphorus is required")
    @PositiveOrZero
    private Double phosphorus;

    @NotNull(message = "Potassium is required")
    @PositiveOrZero
    private Double potassium;

    @NotNull(message = "Soil pH is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "14.0")
    private Double soilPh;

    @NotNull(message = "Cultivated area is required")
    @Positive(message = "Cultivated area must be greater than zero")
    private Double cultivatedArea;

    public FertilizerRequest() {
    }

    public Long getFarmId() {
        return farmId;
    }

    public void setFarmId(Long farmId) {
        this.farmId = farmId;
    }

    public String getCropName() {
        return cropName;
    }

    public void setCropName(String cropName) {
        this.cropName = cropName;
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

    public Double getSoilPh() {
        return soilPh;
    }

    public void setSoilPh(Double soilPh) {
        this.soilPh = soilPh;
    }

    public Double getCultivatedArea() {
        return cultivatedArea;
    }

    public void setCultivatedArea(Double cultivatedArea) {
        this.cultivatedArea = cultivatedArea;
    }
}
