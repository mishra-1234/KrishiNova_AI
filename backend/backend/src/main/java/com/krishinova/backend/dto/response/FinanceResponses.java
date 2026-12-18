package com.krishinova.backend.dto.response;

import com.krishinova.backend.entity.Expense;
import com.krishinova.backend.entity.Income;
import com.krishinova.backend.enums.ExpenseCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

public class FinanceResponses {

    private FinanceResponses() {
    }

    public record ExpenseResponse(
            Long id,
            Long farmId,
            String farmName,
            Long cropCycleId,
            ExpenseCategory category,
            BigDecimal amount,
            LocalDate expenseDate,
            String description,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        public static ExpenseResponse fromEntity(Expense e) {
            return new ExpenseResponse(
                    e.getId(),
                    e.getFarm().getId(),
                    e.getFarm().getFarmName(),
                    e.getCropCycle() != null ? e.getCropCycle().getId() : null,
                    e.getCategory(),
                    e.getAmount(),
                    e.getExpenseDate(),
                    e.getDescription(),
                    e.getCreatedAt(),
                    e.getUpdatedAt()
            );
        }
    }

    public record IncomeResponse(
            Long id,
            Long farmId,
            String farmName,
            Long cropCycleId,
            BigDecimal amount,
            Double quantity,
            LocalDate saleDate,
            String description,
            LocalDateTime createdAt
    ) {
        public static IncomeResponse fromEntity(Income i) {
            return new IncomeResponse(
                    i.getId(),
                    i.getFarm().getId(),
                    i.getFarm().getFarmName(),
                    i.getCropCycle() != null ? i.getCropCycle().getId() : null,
                    i.getAmount(),
                    i.getQuantity(),
                    i.getSaleDate(),
                    i.getDescription(),
                    i.getCreatedAt()
            );
        }
    }

    public record FinanceSummaryResponse(
            BigDecimal totalExpenses,
            BigDecimal totalIncome,
            BigDecimal netProfitOrLoss,
            String status,
            Map<ExpenseCategory, BigDecimal> expenseBreakdown,
            Map<String, BigDecimal> incomeBreakdown
    ) {
    }
}
