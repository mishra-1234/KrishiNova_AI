package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.YieldPredictionRequest;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.dto.response.YieldPredictionResponse;
import com.krishinova.backend.entity.Crop;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.entity.YieldPrediction;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.CropRepository;
import com.krishinova.backend.repository.YieldPredictionRepository;
import com.krishinova.backend.service.YieldPredictionService;
import com.krishinova.backend.service.provider.AiProviderClient;
import com.krishinova.backend.service.provider.AiProviderClient.YieldPredictionAiResult;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class YieldPredictionServiceImpl implements YieldPredictionService {

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private final YieldPredictionRepository predictionRepository;
    private final CropRepository cropRepository;
    private final AiProviderClient aiProviderClient;
    private final FarmerLookupHelper lookupHelper;

    public YieldPredictionServiceImpl(
            YieldPredictionRepository predictionRepository,
            CropRepository cropRepository,
            AiProviderClient aiProviderClient,
            FarmerLookupHelper lookupHelper) {
        this.predictionRepository = predictionRepository;
        this.cropRepository = cropRepository;
        this.aiProviderClient = aiProviderClient;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional
    public YieldPredictionResponse predictYield(String email, YieldPredictionRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId());
        Crop crop = cropRepository.findById(request.getCropId())
                .orElseThrow(() -> new ResourceNotFoundException("Crop not found"));

        Optional<YieldPredictionAiResult> aiResult = aiProviderClient.predictYield(request, crop);

        double estimatedYield;
        String yieldUnit;
        Double confidence;
        String source;
        String limitations;
        List<String> factors;
        List<String> suggestions;

        if (aiResult.isPresent()) {
            YieldPredictionAiResult result = aiResult.get();
            estimatedYield = result.estimatedYield();
            yieldUnit = result.yieldUnit() != null ? result.yieldUnit() : "QUINTAL";
            confidence = result.confidence();
            source = "AI_MODEL";
            limitations = "Predicted via external Python ML service; local weather/pest shocks may affect actual yield.";
            factors = result.influencingFactors() != null ? result.influencingFactors() : List.of();
            suggestions = result.improvementSuggestions() != null ? result.improvementSuggestions() : List.of();
        } else {
            BaselineEstimate estimate = computeBaseline(request, farm, crop);
            estimatedYield = estimate.estimatedYield();
            yieldUnit = "QUINTAL";
            // Never fabricate ML confidence when no trained ML model is connected.
            confidence = null;
            source = "BASELINE_HEURISTIC_FALLBACK";
            limitations = "External ML model is not connected. Estimate uses baseline crop yield per acre "
                    + "adjusted by soil pH, temperature, and irrigation type; confidence score is omitted.";
            factors = estimate.factors();
            suggestions = estimate.suggestions();
        }

        YieldPrediction entity = new YieldPrediction();
        entity.setFarmer(farmer);
        entity.setFarm(farm);
        entity.setCrop(crop);
        entity.setCultivatedArea(request.getCultivatedArea());
        entity.setIrrigationType(request.getIrrigationType());
        entity.setSowingDate(request.getSowingDate());
        entity.setEstimatedYield(estimatedYield);
        entity.setYieldUnit(yieldUnit);
        entity.setPredictionConfidence(confidence);
        entity.setSource(source);
        entity.setLimitations(limitations);
        entity.setFactorsJson(JSON.writeValueAsString(factors));
        entity.setSuggestionsJson(JSON.writeValueAsString(suggestions));

        return toResponse(predictionRepository.save(entity), factors, suggestions);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<YieldPredictionResponse> getHistory(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<YieldPredictionResponse> mapped = predictionRepository
                .findByFarmerIdOrderByCreatedAtDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(p -> toResponse(p, readList(p.getFactorsJson()), readList(p.getSuggestionsJson())));
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public YieldPredictionResponse getPredictionById(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        YieldPrediction entity = predictionRepository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Yield prediction not found"));
        return toResponse(entity, readList(entity.getFactorsJson()), readList(entity.getSuggestionsJson()));
    }

    private BaselineEstimate computeBaseline(YieldPredictionRequest request, Farm farm, Crop crop) {
        double multiplier = 1.0;
        List<String> factors = new ArrayList<>();
        List<String> suggestions = new ArrayList<>();

        factors.add("Crop baseline: " + crop.getBaselineYieldPerAcre() + " quintals/acre for " + crop.getName());
        factors.add("Cultivated area: " + request.getCultivatedArea() + " (" + farm.getLandUnit() + ")");

        if (request.getSoilPh() >= crop.getMinPh() && request.getSoilPh() <= crop.getMaxPh()) {
            multiplier += 0.05;
            factors.add("Soil pH (" + request.getSoilPh() + ") is in optimal range");
        } else {
            multiplier -= 0.10;
            factors.add("Soil pH (" + request.getSoilPh() + ") is outside optimal range");
            suggestions.add("Adjust soil pH toward " + crop.getMinPh() + "-" + crop.getMaxPh() + " before next cycle.");
        }

        if (request.getIrrigationType() == IrrigationType.DRIP
                || request.getIrrigationType() == IrrigationType.SPRINKLER) {
            multiplier += 0.08;
            factors.add("Controlled irrigation (" + request.getIrrigationType() + ") supports consistent moisture");
        } else if (request.getIrrigationType() == IrrigationType.RAINFED && request.getRainfall() < 400) {
            multiplier -= 0.12;
            factors.add("Rainfed cultivation with low rainfall (" + request.getRainfall() + " mm)");
            suggestions.add("Consider supplemental irrigation or mulching to reduce moisture stress.");
        }

        if (request.getTemperature() < crop.getMinTemperatureC() || request.getTemperature() > crop.getMaxTemperatureC()) {
            multiplier -= 0.08;
            factors.add("Temperature (" + request.getTemperature() + "°C) outside preferred range");
            suggestions.add("Align sowing window so vegetative stage avoids temperature extremes.");
        }

        if (suggestions.isEmpty()) {
            suggestions.add("Continue periodic soil NPK monitoring and scheduled irrigation tracking.");
        }

        double rawYield = crop.getBaselineYieldPerAcre() * request.getCultivatedArea() * Math.max(0.5, multiplier);
        double roundedYield = Math.round(rawYield * 100.0) / 100.0;
        return new BaselineEstimate(roundedYield, factors, suggestions);
    }

    private YieldPredictionResponse toResponse(
            YieldPrediction entity,
            List<String> factors,
            List<String> suggestions) {
        YieldPredictionResponse response = new YieldPredictionResponse();
        response.setId(entity.getId());
        response.setFarmId(entity.getFarm().getId());
        response.setCropId(entity.getCrop().getId());
        response.setCropName(entity.getCrop().getName());
        response.setCultivatedArea(entity.getCultivatedArea());
        response.setIrrigationType(entity.getIrrigationType());
        response.setSowingDate(entity.getSowingDate());
        response.setEstimatedYield(entity.getEstimatedYield());
        response.setYieldUnit(entity.getYieldUnit());
        response.setPredictionConfidence(entity.getPredictionConfidence());
        response.setSource(entity.getSource());
        response.setLimitations(entity.getLimitations());
        response.setInfluencingFactors(factors);
        response.setImprovementSuggestions(suggestions);
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    private List<String> readList(String raw) {
        return JSON.readValue(raw, new TypeReference<>() {
        });
    }

    private record BaselineEstimate(double estimatedYield, List<String> factors, List<String> suggestions) {
    }
}
