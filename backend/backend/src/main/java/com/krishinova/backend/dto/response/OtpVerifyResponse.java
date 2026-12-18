package com.krishinova.backend.dto.response;

public record OtpVerifyResponse(String resetToken, int expiresInSeconds) {
}
