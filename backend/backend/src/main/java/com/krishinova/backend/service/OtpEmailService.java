package com.krishinova.backend.service;

public interface OtpEmailService {

    void sendPasswordResetOtp(String recipientEmail, String recipientName, String otp);
}
