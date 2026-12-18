package com.krishinova.backend.dto.response;

public class FarmerProfileResponse {

    private boolean success;
    private String message;
    private UserResponse farmer;

    public FarmerProfileResponse() {
    }

    public FarmerProfileResponse(boolean success, String message, UserResponse farmer) {
        this.success = success;
        this.message = message;
        this.farmer = farmer;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public UserResponse getFarmer() {
        return farmer;
    }

    public void setFarmer(UserResponse farmer) {
        this.farmer = farmer;
    }
}
