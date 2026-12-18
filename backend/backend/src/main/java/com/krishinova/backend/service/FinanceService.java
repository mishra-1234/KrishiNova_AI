package com.krishinova.backend.service;

import com.krishinova.backend.dto.request.ExpenseRequest;
import com.krishinova.backend.dto.request.IncomeRequest;
import com.krishinova.backend.dto.response.FinanceResponses.ExpenseResponse;
import com.krishinova.backend.dto.response.FinanceResponses.FinanceSummaryResponse;
import com.krishinova.backend.dto.response.FinanceResponses.IncomeResponse;
import com.krishinova.backend.dto.response.PageResponse;

import java.time.LocalDate;

public interface FinanceService {

    ExpenseResponse createExpense(String email, ExpenseRequest request);

    PageResponse<ExpenseResponse> getMyExpenses(String email, int page, int size);

    ExpenseResponse updateExpense(String email, Long id, ExpenseRequest request);

    void deleteExpense(String email, Long id);

    IncomeResponse createIncome(String email, IncomeRequest request);

    PageResponse<IncomeResponse> getMyIncome(String email, int page, int size);

    FinanceSummaryResponse getSummary(String email, LocalDate startDate, LocalDate endDate);
}
