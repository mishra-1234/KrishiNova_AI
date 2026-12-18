package com.krishinova.backend.controller;

import com.krishinova.backend.dto.request.ExpenseRequest;
import com.krishinova.backend.dto.request.IncomeRequest;
import com.krishinova.backend.dto.response.ApiResponse;
import com.krishinova.backend.dto.response.FinanceResponses.ExpenseResponse;
import com.krishinova.backend.dto.response.FinanceResponses.FinanceSummaryResponse;
import com.krishinova.backend.dto.response.FinanceResponses.IncomeResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.security.AuthenticatedUser;
import com.krishinova.backend.service.FinanceService;
import com.krishinova.backend.util.FarmerLookupHelper;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/finance")
@PreAuthorize("hasRole('FARMER')")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    @PostMapping("/expenses")
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody ExpenseRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Expense recorded successfully",
                        financeService.createExpense(email, request)));
    }

    @GetMapping("/expenses")
    public ResponseEntity<ApiResponse<PageResponse<ExpenseResponse>>> getMyExpenses(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Expenses fetched successfully",
                financeService.getMyExpenses(email, page, size)));
    }

    @PutMapping("/expenses/{id}")
    public ResponseEntity<ApiResponse<ExpenseResponse>> updateExpense(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Expense updated successfully",
                financeService.updateExpense(email, id, request)));
    }

    @DeleteMapping("/expenses/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteExpense(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @PathVariable Long id) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        financeService.deleteExpense(email, id);
        return ResponseEntity.ok(ApiResponse.success("Expense deleted successfully", null));
    }

    @PostMapping("/income")
    public ResponseEntity<ApiResponse<IncomeResponse>> createIncome(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @Valid @RequestBody IncomeRequest request) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Income recorded successfully",
                        financeService.createIncome(email, request)));
    }

    @GetMapping("/income")
    public ResponseEntity<ApiResponse<PageResponse<IncomeResponse>>> getMyIncome(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Income records fetched successfully",
                financeService.getMyIncome(email, page, size)));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<FinanceSummaryResponse>> getSummary(
            @AuthenticationPrincipal AuthenticatedUser currentUser,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        String email = FarmerLookupHelper.requirePrincipal(currentUser).getEmail();
        return ResponseEntity.ok(ApiResponse.success("Financial summary calculated successfully",
                financeService.getSummary(email, startDate, endDate)));
    }
}
