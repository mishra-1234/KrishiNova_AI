package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.Role;

import java.time.LocalDateTime;

/**
 * Public user profile DTO. Never contains sensitive fields like password.
 */
public class UserResponse {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String state;
    private String district;
    private String village;
    private Role role;
    private Boolean active;
    private LocalDateTime createdAt;
    private String profilePhotoUrl;

    public UserResponse() {
    }

    public static UserResponse fromEntity(User user) {
        UserResponse response = new UserResponse();
        response.setId(user.getId());
        response.setFullName(user.getFullName());
        response.setEmail(user.getEmail());
        response.setPhone(user.getPhone());
        response.setState(user.getState());
        response.setDistrict(user.getDistrict());
        response.setVillage(user.getVillage());
        response.setRole(user.getRole());
        response.setActive(user.getActive());
        response.setCreatedAt(user.getCreatedAt());
        if (user.getProfilePhotoFile() != null && !user.getProfilePhotoFile().isBlank()) {
            String version = Integer.toHexString(user.getProfilePhotoFile().hashCode());
            response.setProfilePhotoUrl("/api/farmer/profile/photo?v=" + version);
        }
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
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

    public String getVillage() {
        return village;
    }

    public void setVillage(String village) {
        this.village = village;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getProfilePhotoUrl() {
        return profilePhotoUrl;
    }

    public void setProfilePhotoUrl(String profilePhotoUrl) {
        this.profilePhotoUrl = profilePhotoUrl;
    }
}
