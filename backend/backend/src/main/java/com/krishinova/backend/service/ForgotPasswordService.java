package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.ForgotPasswordResetRequest;
import com.krishinova.backend.dto.request.ForgotPasswordSendOtpRequest;
import com.krishinova.backend.dto.request.ForgotPasswordVerifyOtpRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.OtpSendResponse;
import com.krishinova.backend.dto.response.OtpVerifyResponse;

public interface ForgotPasswordService {

    ApiResponse<OtpSendResponse> sendOtp(ForgotPasswordSendOtpRequest request, String clientIp);

    ApiResponse<OtpVerifyResponse> verifyOtp(ForgotPasswordVerifyOtpRequest request, String clientIp);

    ApiResponse<Void> resetPassword(ForgotPasswordResetRequest request, String clientIp);
}
