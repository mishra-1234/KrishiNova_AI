package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.LoginRequest;
import com.krishinova.backend.dto.request.RegisterRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.AuthResponse;
import com.krishinova.backend.dto.response.LoginData;
import org.springframework.web.multipart.MultipartFile;

public interface AuthService {

    AuthResponse registerFarmer(RegisterRequest request);

    AuthResponse registerFarmer(RegisterRequest request, MultipartFile photo);

    ApiResponse<LoginData> loginFarmer(LoginRequest request);

    AuthResponse getProfileByEmail(String email);
}
