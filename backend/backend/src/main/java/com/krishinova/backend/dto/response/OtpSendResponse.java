package com.krishinova.backend.dto.response;

public record OtpSendResponse(int expiresInSeconds, int resendCooldownSeconds) {
}
