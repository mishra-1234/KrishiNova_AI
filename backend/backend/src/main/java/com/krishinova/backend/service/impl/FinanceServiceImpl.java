package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.ExpenseRequest;
import com.krishinova.backend.dto.request.IncomeRequest;
import com.krishinova.backend.dto.response.FinanceResponses.ExpenseResponse;
import com.krishinova.backend.dto.response.FinanceResponses.FinanceSummaryResponse;
import com.krishinova.backend.dto.response.FinanceResponses.IncomeResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.CropCycle;
import com.krishinova.backend.entity.Expense;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.Income;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.ExpenseCategory;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.CropCycleRepository;
import com.krishinova.backend.repository.ExpenseRepository;
import com.krishinova.backend.repository.IncomeRepository;
import com.krishinova.backend.service.FinanceService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class FinanceServiceImpl implements FinanceService {

    private final ExpenseRepository expenseRepository;
    private final IncomeRepository incomeRepository;
    private final CropCycleRepository cropCycleRepository;
    private final FarmerLookupHelper lookupHelper;

    public FinanceServiceImpl(
            ExpenseRepository expenseRepository,
            IncomeRepository incomeRepository,
            CropCycleRepository cropCycleRepository,
            FarmerLookupHelper lookupHelper) {
        this.expenseRepository = expenseRepository;
        this.incomeRepository = incomeRepository;
        this.cropCycleRepository = cropCycleRepository;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional
    public ExpenseResponse createExpense(String email, ExpenseRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());
        CropCycle cycle = resolveOwnedCycle(request.getCropCycleId(), farmer.getId());

        Expense expense = new Expense();
        expense.setFarmer(farmer);
        applyExpense(expense, farm, cycle, request);
        return ExpenseResponse.fromEntity(expenseRepository.save(expense));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> getMyExpenses(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<ExpenseResponse> mapped = expenseRepository
                .findByFarmerIdOrderByExpenseDateDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(ExpenseResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional
    public ExpenseResponse updateExpense(String email, Long id, ExpenseRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Expense expense = expenseRepository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Expense record not found"));
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());
        CropCycle cycle = resolveOwnedCycle(request.getCropCycleId(), farmer.getId());

        applyExpense(expense, farm, cycle, request);
        return ExpenseResponse.fromEntity(expenseRepository.save(expense));
    }

    @Override
    @Transactional
    public void deleteExpense(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        Expense expense = expenseRepository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Expense record not found"));
        expenseRepository.delete(expense);
    }

    @Override
    @Transactional
    public IncomeResponse createIncome(String email, IncomeRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());
        CropCycle cycle = resolveOwnedCycle(request.getCropCycleId(), farmer.getId());

        Income income = new Income();
        income.setFarmer(farmer);
        income.setFarm(farm);
        income.setCropCycle(cycle);
        income.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
        income.setQuantity(request.getQuantity());
        income.setSaleDate(request.getSaleDate());
        income.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);

        return IncomeResponse.fromEntity(incomeRepository.save(income));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<IncomeResponse> getMyIncome(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<IncomeResponse> mapped = incomeRepository
                .findByFarmerIdOrderBySaleDateDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(IncomeResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public FinanceSummaryResponse getSummary(String email, LocalDate startDate, LocalDate endDate) {
        User farmer = lookupHelper.requireActiveUser(email);
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BadRequestException("End date cannot be before start date");
        }

        List<Expense> expenses = (startDate != null && endDate != null)
                ? expenseRepository.findByFarmerIdAndExpenseDateBetween(farmer.getId(), startDate, endDate)
                : expenseRepository.findByFarmerId(farmer.getId());

        List<Income> incomes = (startDate != null && endDate != null)
                ? incomeRepository.findByFarmerIdAndSaleDateBetween(farmer.getId(), startDate, endDate)
                : incomeRepository.findByFarmerId(farmer.getId());

        BigDecimal totalExpenses = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        Map<ExpenseCategory, BigDecimal> expenseBreakdown = new EnumMap<>(ExpenseCategory.class);
        for (Expense e : expenses) {
            totalExpenses = totalExpenses.add(e.getAmount());
            expenseBreakdown.merge(e.getCategory(), e.getAmount(), BigDecimal::add);
        }

        BigDecimal totalIncome = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        Map<String, BigDecimal> incomeBreakdown = new LinkedHashMap<>();
        for (Income i : incomes) {
            totalIncome = totalIncome.add(i.getAmount());
            incomeBreakdown.merge(i.getFarm().getFarmName(), i.getAmount(), BigDecimal::add);
        }

        BigDecimal net = totalIncome.subtract(totalExpenses).setScale(2, RoundingMode.HALF_UP);
        String status = net.compareTo(BigDecimal.ZERO) > 0 ? "PROFIT"
                : net.compareTo(BigDecimal.ZERO) < 0 ? "LOSS" : "BREAK_EVEN";

        return new FinanceSummaryResponse(
                totalExpenses,
                totalIncome,
                net,
                status,
                expenseBreakdown,
                incomeBreakdown
        );
    }

    private CropCycle resolveOwnedCycle(Long cropCycleId, Long farmerId) {
        if (cropCycleId == null) {
            return null;
        }
        return cropCycleRepository.findByIdAndFarmFarmerId(cropCycleId, farmerId)
                .orElseThrow(() -> new ResourceNotFoundException("Crop cycle not found"));
    }

    private void applyExpense(Expense expense, Farm farm, CropCycle cycle, ExpenseRequest request) {
        expense.setFarm(farm);
        expense.setCropCycle(cycle);
        expense.setCategory(request.getCategory());
        expense.setAmount(request.getAmount().setScale(2, RoundingMode.HALF_UP));
        expense.setExpenseDate(request.getExpenseDate());
        expense.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
    }
}
