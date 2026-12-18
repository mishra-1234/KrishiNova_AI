package com.krishinova.backend.controller;

import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.FinanceResponses.FinanceSummaryResponse;
import com.krishinova.backend.dto.response.ReportResponses.CropSummaryReport;
import com.krishinova.backend.dto.response.ReportResponses.FarmSummaryReport;
import com.krishinova.backend.dto.response.ReportResponses.YieldSummaryReport;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.ReportService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('FARMER')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/farm-summary")
    public ResponseEntity<ApiResponse<FarmSummaryReport>> getFarmSummary(
            @AuthenticationPrincipal AuthenticatedUser currentUser) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Farm summary report generated successfully",
                reportService.getFarmSummary(email)));
    }

    @GetMapping("/crop-summary")
    public ResponseEntity<ApiResponse<CropSummaryReport>> getCropSummary(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Crop summary report generated successfully",
                reportService.getCropSummary(email, startDate, endDate)));
    }

    @GetMapping("/financial-summary")
    public ResponseEntity<ApiResponse<FinanceSummaryResponse>> getFinancialSummary(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Financial summary report generated successfully",
                reportService.getFinancialSummary(email, startDate, endDate)));
    }

    @GetMapping("/yield-summary")
    public ResponseEntity<ApiResponse<YieldSummaryReport>> getYieldSummary(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Yield summary report generated successfully",
                reportService.getYieldSummary(email, startDate, endDate)));
    }
}
