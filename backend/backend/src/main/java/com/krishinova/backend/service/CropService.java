package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.CropCycleRequest;
import com.krishinova.backend.dto.response.CropCycleResponse;
import com.krishinova.backend.dto.response.CropResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.enums.Season;

public interface CropService {

    PageResponse<CropResponse> getAllCrops(Season season, int page, int size);

    CropResponse getCropById(Long id);

    CropCycleResponse createCropCycle(String email, CropCycleRequest request);

    PageResponse<CropCycleResponse> getMyCropCycles(String email, int page, int size);

    CropCycleResponse getCropCycleById(String email, Long id);

    CropCycleResponse updateCropCycle(String email, Long id, CropCycleRequest request);

    void deleteCropCycle(String email, Long id);
}
