package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.ForgotPasswordResetRequest;
import com.krishinova.backend.dto.request.ForgotPasswordSendOtpRequest;
import com.krishinova.backend.dto.request.ForgotPasswordVerifyOtpRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.OtpSendResponse;
import com.krishinova.backend.dto.response.OtpVerifyResponse;
import com.krishinova.backend.service.ForgotPasswordService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/forgot-password")
public class ForgotPasswordController {

    private final ForgotPasswordService forgotPasswordService;

    public ForgotPasswordController(ForgotPasswordService forgotPasswordService) {
        this.forgotPasswordService = forgotPasswordService;
    }

    @PostMapping("/send-otp")
    public ResponseEntity<ApiResponse<OtpSendResponse>> sendOtp(
            @Valid @RequestBody ForgotPasswordSendOtpRequest request,
            HttpServletRequest servletRequest) {
        String clientIp = extractClientIp(servletRequest);
        return ResponseEntity.ok(forgotPasswordService.sendOtp(request, clientIp));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<OtpVerifyResponse>> verifyOtp(
            @Valid @RequestBody ForgotPasswordVerifyOtpRequest request,
            HttpServletRequest servletRequest) {
        String clientIp = extractClientIp(servletRequest);
        return ResponseEntity.ok(forgotPasswordService.verifyOtp(request, clientIp));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ForgotPasswordResetRequest request,
            HttpServletRequest servletRequest) {
        String clientIp = extractClientIp(servletRequest);
        return ResponseEntity.ok(forgotPasswordService.resetPassword(request, clientIp));
    }

    private String extractClientIp(HttpServletRequest request) {
        // Do not trust unvalidated client-supplied X-Forwarded-For headers for security rate limiting.
        return request.getRemoteAddr();
    }
}
