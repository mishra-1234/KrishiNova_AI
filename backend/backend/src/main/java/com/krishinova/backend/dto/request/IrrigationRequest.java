package com.krishinova.backend.dto.request;

import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.SoilType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public class IrrigationRequest {

    private Long farmId;

    @NotBlank(message = "Crop name is required")
    private String cropName;

    @NotNull(message = "Soil type is required")
    private SoilType soilType;

    @NotNull(message = "Soil moisture is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "100.0")
    private Double soilMoisture;

    @NotNull(message = "Temperature is required")
    private Double temperature;

    @NotNull(message = "Humidity is required")
    @DecimalMin(value = "0.0")
    @DecimalMax(value = "100.0")
    private Double humidity;

    @NotNull(message = "Rainfall is required")
    @PositiveOrZero
    private Double rainfall;

    @NotNull(message = "Cultivated area is required")
    @Positive(message = "Cultivated area must be greater than zero")
    private Double cultivatedArea;

    @NotNull(message = "Irrigation type is required")
    private IrrigationType irrigationType;

    public IrrigationRequest() {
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
}
