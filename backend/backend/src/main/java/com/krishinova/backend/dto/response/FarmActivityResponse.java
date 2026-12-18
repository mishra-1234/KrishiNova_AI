package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.FarmActivity;
import com.krishinova.backend.enums.ActivityStatus;
import com.krishinova.backend.enums.ActivityType;
import com.krishinova.backend.enums.Priority;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class FarmActivityResponse {

    private Long id;
    private Long farmId;
    private String farmName;
    private Long cropCycleId;
    private String title;
    private String description;
    private ActivityType activityType;
    private LocalDate scheduledDate;
    private ActivityStatus status;
    private Priority priority;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public FarmActivityResponse() {
    }

    public static FarmActivityResponse fromEntity(FarmActivity activity) {
        FarmActivityResponse response = new FarmActivityResponse();
        response.setId(activity.getId());
        response.setFarmId(activity.getFarm().getId());
        response.setFarmName(activity.getFarm().getFarmName());
        response.setCropCycleId(activity.getCropCycle() != null ? activity.getCropCycle().getId() : null);
        response.setTitle(activity.getTitle());
        response.setDescription(activity.getDescription());
        response.setActivityType(activity.getActivityType());
        response.setScheduledDate(activity.getScheduledDate());
        response.setStatus(activity.getStatus());
        response.setPriority(activity.getPriority());
        response.setCompletedAt(activity.getCompletedAt());
        response.setCreatedAt(activity.getCreatedAt());
        response.setUpdatedAt(activity.getUpdatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFarmId() {
        return farmId;
    }

    public void setFarmId(Long farmId) {
        this.farmId = farmId;
    }

    public String getFarmName() {
        return farmName;
    }

    public void setFarmName(String farmName) {
        this.farmName = farmName;
    }

    public Long getCropCycleId() {
        return cropCycleId;
    }

    public void setCropCycleId(Long cropCycleId) {
        this.cropCycleId = cropCycleId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ActivityType getActivityType() {
        return activityType;
    }

    public void setActivityType(ActivityType activityType) {
        this.activityType = activityType;
    }

    public LocalDate getScheduledDate() {
        return scheduledDate;
    }

    public void setScheduledDate(LocalDate scheduledDate) {
        this.scheduledDate = scheduledDate;
    }

    public ActivityStatus getStatus() {
        return status;
    }

    public void setStatus(ActivityStatus status) {
        this.status = status;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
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
