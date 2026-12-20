package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.GovernmentMandiPriceResponse;
import com.krishinova.backend.dto.response.MandiComparisonResponse;
import com.krishinova.backend.dto.response.MandiConfigStatusResponse;
import com.krishinova.backend.service.MandiPriceService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/mandi-prices")
public class MandiPriceController {

    private final MandiPriceService mandiPriceService;

    public MandiPriceController(MandiPriceService mandiPriceService) {
        this.mandiPriceService = mandiPriceService;
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<MandiConfigStatusResponse>> getStatus() {
        MandiConfigStatusResponse status = mandiPriceService.getConfigurationStatus();
        return ResponseEntity.ok(ApiResponse.success(status.message(), status));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<GovernmentMandiPriceResponse>> getMandiPrices(
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) String market,
            @RequestParam(required = false) String commodity,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                "Government mandi prices fetched successfully",
                mandiPriceService.getMandiPrices(state, district, market, commodity, fromDate, toDate, page, size)));
    }

    @GetMapping("/states")
    public ResponseEntity<ApiResponse<List<String>>> getStates() {
        return ResponseEntity.ok(ApiResponse.success(
                "Available mandi states fetched successfully",
                mandiPriceService.getAvailableStates()));
    }

    @GetMapping("/districts")
    public ResponseEntity<ApiResponse<List<String>>> getDistricts(@RequestParam String state) {
        return ResponseEntity.ok(ApiResponse.success(
                "Available mandi districts fetched successfully",
                mandiPriceService.getDistrictsByState(state)));
    }

    @GetMapping("/markets")
    public ResponseEntity<ApiResponse<List<String>>> getMarkets(
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String district) {
        return ResponseEntity.ok(ApiResponse.success(
                "Available mandi markets fetched successfully",
                mandiPriceService.getMarkets(state, district)));
    }

    @GetMapping("/commodities")
    public ResponseEntity<ApiResponse<List<String>>> getCommodities(
            @RequestParam(required = false) String state) {
        return ResponseEntity.ok(ApiResponse.success(
                "Available mandi commodities fetched successfully",
                mandiPriceService.getAvailableCommodities(state)));
    }

    @GetMapping("/compare")
    public ResponseEntity<ApiResponse<MandiComparisonResponse>> compareMandiPrices(
            @RequestParam String commodity,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String district,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return ResponseEntity.ok(ApiResponse.success(
                "Mandi price comparison fetched successfully",
                mandiPriceService.compareMandiPrices(commodity, state, district, fromDate, toDate)));
    }
}
