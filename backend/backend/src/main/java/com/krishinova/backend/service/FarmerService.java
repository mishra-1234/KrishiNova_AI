package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.UpdateFarmerProfileRequest;
import com.krishinova.backend.dto.response.FarmerProfileResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

public interface FarmerService {

    FarmerProfileResponse getProfile(String email);

    FarmerProfileResponse updateProfile(String email, UpdateFarmerProfileRequest request);

    FarmerProfileResponse updateProfilePhoto(String email, MultipartFile photo);

    LoadedProfilePhoto getProfilePhoto(String email);

    FarmerProfileResponse removeProfilePhoto(String email);

    record LoadedProfilePhoto(Resource resource, MediaType mediaType) {
    }
}
