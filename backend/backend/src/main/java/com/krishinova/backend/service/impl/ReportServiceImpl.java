package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.FinanceResponses.FinanceSummaryResponse;
import com.krishinova.backend.dto.response.ReportResponses.CropSummaryReport;
import com.krishinova.backend.dto.response.ReportResponses.FarmSummaryReport;
import com.krishinova.backend.dto.response.ReportResponses.YieldSummaryReport;
import com.krishinova.backend.entity.CropCycle;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.entity.YieldPrediction;
import com.krishinova.backend.enums.CropCycleStatus;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.SoilType;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.repository.CropCycleRepository;
import com.krishinova.backend.repository.FarmRepository;
import com.krishinova.backend.repository.YieldPredictionRepository;
import com.krishinova.backend.service.FinanceService;
import com.krishinova.backend.service.ReportService;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportServiceImpl implements ReportService {

    private final FarmRepository farmRepository;
    private final CropCycleRepository cropCycleRepository;
    private final YieldPredictionRepository yieldPredictionRepository;
    private final FinanceService financeService;
    private final FarmerLookupHelper lookupHelper;

    public ReportServiceImpl(
            FarmRepository farmRepository,
            CropCycleRepository cropCycleRepository,
            YieldPredictionRepository yieldPredictionRepository,
            FinanceService financeService,
            FarmerLookupHelper lookupHelper) {
        this.farmRepository = farmRepository;
        this.cropCycleRepository = cropCycleRepository;
        this.yieldPredictionRepository = yieldPredictionRepository;
        this.financeService = financeService;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional(readOnly = true)
    public FarmSummaryReport getFarmSummary(String email) {
        User farmer = lookupHelper.requireActiveUser(email);
        List<Farm> farms = farmRepository.findByFarmerIdOrderByCreatedAtDesc(farmer.getId());

        Map<LandUnit, Double> areaByUnit = new EnumMap<>(LandUnit.class);
        Map<SoilType, Long> bySoil = new EnumMap<>(SoilType.class);
        Map<IrrigationType, Long> byIrrigation = new EnumMap<>(IrrigationType.class);

        for (Farm f : farms) {
            areaByUnit.merge(f.getLandUnit(), f.getLandArea(), Double::sum);
            bySoil.merge(f.getSoilType(), 1L, Long::sum);
            byIrrigation.merge(f.getIrrigationType(), 1L, Long::sum);
        }

        return new FarmSummaryReport(farms.size(), areaByUnit, bySoil, byIrrigation);
    }

    @Override
    @Transactional(readOnly = true)
    public CropSummaryReport getCropSummary(String email, LocalDate startDate, LocalDate endDate) {
        User farmer = lookupHelper.requireActiveUser(email);
        List<CropCycle> cycles = loadCycles(farmer.getId(), startDate, endDate);

        double totalArea = 0.0;
        Map<CropCycleStatus, Long> byStatus = new EnumMap<>(CropCycleStatus.class);
        Map<String, Long> byCrop = new LinkedHashMap<>();

        for (CropCycle c : cycles) {
            totalArea += c.getCultivatedArea();
            byStatus.merge(c.getStatus(), 1L, Long::sum);
            byCrop.merge(c.getCrop().getName(), 1L, Long::sum);
        }

        return new CropSummaryReport(cycles.size(), Math.round(totalArea * 100.0) / 100.0, byStatus, byCrop);
    }

    @Override
    @Transactional(readOnly = true)
    public FinanceSummaryResponse getFinancialSummary(String email, LocalDate startDate, LocalDate endDate) {
        return financeService.getSummary(email, startDate, endDate);
    }

    @Override
    @Transactional(readOnly = true)
    public YieldSummaryReport getYieldSummary(String email, LocalDate startDate, LocalDate endDate) {
        User farmer = lookupHelper.requireActiveUser(email);
        List<CropCycle> cycles = loadCycles(farmer.getId(), startDate, endDate);

        long harvestedCount = 0L;
        double totalActualYield = 0.0;
        for (CropCycle c : cycles) {
            if (c.getStatus() == CropCycleStatus.HARVESTED && c.getActualYield() != null) {
                harvestedCount++;
                totalActualYield += c.getActualYield();
            }
        }

        List<YieldPrediction> predictions = yieldPredictionRepository.findByFarmerId(farmer.getId());
        if (startDate != null && endDate != null) {
            predictions = predictions.stream()
                    .filter(p -> !p.getSowingDate().isBefore(startDate) && !p.getSowingDate().isAfter(endDate))
                    .toList();
        }

        double avgPredicted = predictions.isEmpty() ? 0.0
                : Math.round(predictions.stream().mapToDouble(YieldPrediction::getEstimatedYield).average().orElse(0.0)
                  * 100.0) / 100.0;

        return new YieldSummaryReport(
                harvestedCount,
                Math.round(totalActualYield * 100.0) / 100.0,
                predictions.size(),
                avgPredicted
        );
    }

    private List<CropCycle> loadCycles(Long farmerId, LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null) {
            if (endDate.isBefore(startDate)) {
                throw new BadRequestException("End date cannot be before start date");
            }
            return cropCycleRepository.findByFarmFarmerIdAndSowingDateBetween(farmerId, startDate, endDate);
        }
        return cropCycleRepository.findByFarmFarmerId(farmerId);
    }
}
