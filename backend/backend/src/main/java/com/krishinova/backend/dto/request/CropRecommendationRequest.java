package com.krishinova.backend.dto.request;

import com.krishinova.backend.enums.Season;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public class CropRecommendationRequest {

    private Long farmId;

    @NotNull(message = "Soil pH is required")
    @DecimalMin(value = "0.0", message = "Soil pH must be at least 0.0")
    @DecimalMax(value = "14.0", message = "Soil pH must not exceed 14.0")
    private Double soilPh;

    @NotNull(message = "Nitrogen is required")
    @PositiveOrZero(message = "Nitrogen cannot be negative")
    private Double nitrogen;

    @NotNull(message = "Phosphorus is required")
    @PositiveOrZero(message = "Phosphorus cannot be negative")
    private Double phosphorus;

    @NotNull(message = "Potassium is required")
    @PositiveOrZero(message = "Potassium cannot be negative")
    private Double potassium;

    @NotNull(message = "Temperature is required")
    private Double temperature;

    @NotNull(message = "Humidity is required")
    @DecimalMin(value = "0.0", message = "Humidity must be at least 0.0")
    @DecimalMax(value = "100.0", message = "Humidity must not exceed 100.0")
    private Double humidity;

    @NotNull(message = "Rainfall is required")
    @PositiveOrZero(message = "Rainfall cannot be negative")
    private Double rainfall;

    @NotNull(message = "Season is required")
    private Season season;

    @NotNull(message = "Irrigation availability is required")
    private Boolean irrigationAvailable;

    public CropRecommendationRequest() {
    }

    public Long getFarmId() {
        return farmId;
    }

    public void setFarmId(Long farmId) {
        this.farmId = farmId;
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

    public Season getSeason() {
        return season;
    }

    public void setSeason(Season season) {
        this.season = season;
    }

    public Boolean getIrrigationAvailable() {
        return irrigationAvailable;
    }

    public void setIrrigationAvailable(Boolean irrigationAvailable) {
        this.irrigationAvailable = irrigationAvailable;
    }
}
