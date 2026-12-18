package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.MandiPrice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class MandiPriceResponse {

    private Long id;
    private String cropName;
    private String marketName;
    private String state;
    private String district;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private BigDecimal modalPrice;
    private String priceUnit;
    private LocalDate recordedDate;
    private String source;
    private LocalDateTime lastUpdatedAt;

    public MandiPriceResponse() {
    }

    public static MandiPriceResponse fromEntity(MandiPrice entity) {
        MandiPriceResponse response = new MandiPriceResponse();
        response.setId(entity.getId());
        response.setCropName(entity.getCropName());
        response.setMarketName(entity.getMarketName());
        response.setState(entity.getState());
        response.setDistrict(entity.getDistrict());
        response.setMinPrice(entity.getMinPrice());
        response.setMaxPrice(entity.getMaxPrice());
        response.setModalPrice(entity.getModalPrice());
        response.setPriceUnit(entity.getPriceUnit());
        response.setRecordedDate(entity.getRecordedDate());
        response.setSource(entity.getSource());
        response.setLastUpdatedAt(entity.getLastUpdatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCropName() {
        return cropName;
    }

    public void setCropName(String cropName) {
        this.cropName = cropName;
    }

    public String getMarketName() {
        return marketName;
    }

    public void setMarketName(String marketName) {
        this.marketName = marketName;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public BigDecimal getModalPrice() {
        return modalPrice;
    }

    public void setModalPrice(BigDecimal modalPrice) {
        this.modalPrice = modalPrice;
    }

    public String getPriceUnit() {
        return priceUnit;
    }

    public void setPriceUnit(String priceUnit) {
        this.priceUnit = priceUnit;
    }

    public LocalDate getRecordedDate() {
        return recordedDate;
    }

    public void setRecordedDate(LocalDate recordedDate) {
        this.recordedDate = recordedDate;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public LocalDateTime getLastUpdatedAt() {
        return lastUpdatedAt;
    }

    public void setLastUpdatedAt(LocalDateTime lastUpdatedAt) {
        this.lastUpdatedAt = lastUpdatedAt;
    }
}
