package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.LoginRequest;
import com.krishinova.backend.dto.request.RegisterRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.AuthResponse;
import com.krishinova.backend.dto.response.LoginData;
import com.krishinova.backend.exception.InvalidCredentialsException;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping(value = "/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AuthResponse> registerFarmer(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.registerFarmer(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AuthResponse> registerFarmerWithPhoto(
            @Valid @ModelAttribute RegisterRequest request,
            @RequestPart(value = "photo", required = false) MultipartFile photo) {
        AuthResponse response = authService.registerFarmer(request, photo);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginData>> loginFarmer(@Valid @RequestBody LoginRequest request) {
        ApiResponse<LoginData> response = authService.loginFarmer(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/profile")
    public ResponseEntity<AuthResponse> getProfile(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        if (currentUser == null) {
            throw new InvalidCredentialsException("Authentication required");
        }
        AuthResponse response = authService.getProfileByEmail(currentUser.getEmail());
        return ResponseEntity.ok(response);
    }
}
