package com.krishinova.backend.dto.request;

import com.krishinova.backend.enums.CropCycleStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.time.LocalDate;

public class CropCycleRequest {

    @NotNull(message = "Farm ID is required")
    private Long farmId;

    @NotNull(message = "Crop ID is required")
    private Long cropId;

    @NotNull(message = "Sowing date is required")
    private LocalDate sowingDate;

    @NotNull(message = "Expected harvest date is required")
    private LocalDate expectedHarvestDate;

    private LocalDate actualHarvestDate;

    @NotNull(message = "Cultivated area is required")
    @Positive(message = "Cultivated area must be greater than zero")
    private Double cultivatedArea;

    private CropCycleStatus status;

    @PositiveOrZero(message = "Expected yield cannot be negative")
    private Double expectedYield;

    @PositiveOrZero(message = "Actual yield cannot be negative")
    private Double actualYield;

    private String yieldUnit;

    public CropCycleRequest() {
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

    public LocalDate getSowingDate() {
        return sowingDate;
    }

    public void setSowingDate(LocalDate sowingDate) {
        this.sowingDate = sowingDate;
    }

    public LocalDate getExpectedHarvestDate() {
        return expectedHarvestDate;
    }

    public void setExpectedHarvestDate(LocalDate expectedHarvestDate) {
        this.expectedHarvestDate = expectedHarvestDate;
    }

    public LocalDate getActualHarvestDate() {
        return actualHarvestDate;
    }

    public void setActualHarvestDate(LocalDate actualHarvestDate) {
        this.actualHarvestDate = actualHarvestDate;
    }

    public Double getCultivatedArea() {
        return cultivatedArea;
    }

    public void setCultivatedArea(Double cultivatedArea) {
        this.cultivatedArea = cultivatedArea;
    }

    public CropCycleStatus getStatus() {
        return status;
    }

    public void setStatus(CropCycleStatus status) {
        this.status = status;
    }

    public Double getExpectedYield() {
        return expectedYield;
    }

    public void setExpectedYield(Double expectedYield) {
        this.expectedYield = expectedYield;
    }

    public Double getActualYield() {
        return actualYield;
    }

    public void setActualYield(Double actualYield) {
        this.actualYield = actualYield;
    }

    public String getYieldUnit() {
        return yieldUnit;
    }

    public void setYieldUnit(String yieldUnit) {
        this.yieldUnit = yieldUnit;
    }
}
