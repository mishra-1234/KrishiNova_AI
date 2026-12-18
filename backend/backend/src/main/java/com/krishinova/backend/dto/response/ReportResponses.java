package com.krishinova.backend.dto.response;

import com.krishinova.backend.enums.CropCycleStatus;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.SoilType;

import java.util.Map;

public class ReportResponses {

    private ReportResponses() {
    }

    public record FarmSummaryReport(
            long totalFarms,
            Map<LandUnit, Double> totalLandAreaByUnit,
            Map<SoilType, Long> farmsBySoilType,
            Map<IrrigationType, Long> farmsByIrrigationType
    ) {
    }

    public record CropSummaryReport(
            long totalCropCycles,
            double totalCultivatedArea,
            Map<CropCycleStatus, Long> cyclesByStatus,
            Map<String, Long> cyclesByCrop
    ) {
    }

    public record YieldSummaryReport(
            long harvestedCyclesCount,
            double totalActualHarvestedYield,
            long totalPredictionsCount,
            double averagePredictedYield
    ) {
    }
}
