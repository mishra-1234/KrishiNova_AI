package com.krishinova.backend.service;

import com.krishinova.backend.dto.response.DiseaseDetectionResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse;
import org.springframework.web.multipart.MultipartFile;

public interface DiseaseService {

    DiseaseDetectionResponse detectDisease(String email, MultipartFile image, Long farmId, String cropName);

    RiceDiseasePredictionResponse predictRiceDisease(String email, MultipartFile file);

    PageResponse<DiseaseDetectionResponse> getHistory(String email, int page, int size);

    DiseaseDetectionResponse getDetectionById(String email, Long id);
}
