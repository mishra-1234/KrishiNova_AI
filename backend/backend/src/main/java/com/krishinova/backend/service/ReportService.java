package com.krishinova.backend.service;

import com.krishinova.backend.dto.response.FinanceResponses.FinanceSummaryResponse;
import com.krishinova.backend.dto.response.ReportResponses.CropSummaryReport;
import com.krishinova.backend.dto.response.ReportResponses.FarmSummaryReport;
import com.krishinova.backend.dto.response.ReportResponses.YieldSummaryReport;

import java.time.LocalDate;

public interface ReportService {

    FarmSummaryReport getFarmSummary(String email);

    CropSummaryReport getCropSummary(String email, LocalDate startDate, LocalDate endDate);

    FinanceSummaryResponse getFinancialSummary(String email, LocalDate startDate, LocalDate endDate);

    YieldSummaryReport getYieldSummary(String email, LocalDate startDate, LocalDate endDate);
}
