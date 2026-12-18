package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.MandiPriceResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.service.MandiService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/mandi")
public class MandiController {

    private final MandiService mandiService;

    public MandiController(MandiService mandiService) {
        this.mandiService = mandiService;
    }

    @GetMapping("/prices")
    public ResponseEntity<ApiResponse<PageResponse<MandiPriceResponse>>> getPrices(
            @RequestParam(required = false) String crop,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String market,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success("Mandi prices fetched successfully",
                mandiService.getPrices(crop, state, district, market, date, page, size)));
    }

    @GetMapping("/prices/{cropName}")
    public ResponseEntity<ApiResponse<List<MandiPriceResponse>>> getPricesByCrop(
            @PathVariable String cropName,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.success("Crop mandi prices fetched successfully",
                mandiService.getPricesByCrop(cropName, state, district, date)));
    }

    @GetMapping("/markets")
    public ResponseEntity<ApiResponse<List<String>>> getMarkets(
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String district) {
        return ResponseEntity.ok(ApiResponse.success("Mandi markets fetched successfully",
                mandiService.getMarkets(state, district)));
    }
}
