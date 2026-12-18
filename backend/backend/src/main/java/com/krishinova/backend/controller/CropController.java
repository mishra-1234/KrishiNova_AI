package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.CropResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.enums.Season;
import com.krishinova.backend.service.CropService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/crops")
public class CropController {

    private final CropService cropService;

    public CropController(CropService cropService) {
        this.cropService = cropService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<CropResponse>>> getAllCrops(
            @RequestParam(required = false) Season season,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Crops fetched successfully",
                cropService.getAllCrops(season, page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CropResponse>> getCropById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success("Crop fetched successfully", cropService.getCropById(id)));
    }
}
