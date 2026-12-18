package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.CropRecommendationRequest;
import com.krishinova.backend.dto.request.FertilizerRequest;
import com.krishinova.backend.dto.request.IrrigationRequest;
import com.krishinova.backend.dto.request.YieldPredictionRequest;
import com.krishinova.backend.dto.response.CropRecommendationResponse;
import com.krishinova.backend.dto.response.DiseaseDetectionResponse;
import com.krishinova.backend.dto.response.FertilizerResponse;
import com.krishinova.backend.dto.response.IrrigationResponse;
import com.krishinova.backend.dto.response.YieldPredictionResponse;
import com.krishinova.backend.entity.Crop;
import com.krishinova.backend.entity.CropRecommendation;
import com.krishinova.backend.entity.DiseaseDetection;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.FertilizerRecommendation;
import com.krishinova.backend.entity.IrrigationRecommendation;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.entity.YieldPrediction;
import com.krishinova.backend.enums.IrrigationType;
import com.krishinova.backend.enums.LandUnit;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.enums.Season;
import com.krishinova.backend.enums.SoilType;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import com.krishinova.backend.repository.CropRecommendationRepository;
import com.krishinova.backend.repository.CropRepository;
import com.krishinova.backend.repository.DiseaseDetectionRepository;
import com.krishinova.backend.repository.FertilizerRecommendationRepository;
import com.krishinova.backend.repository.IrrigationRecommendationRepository;
import com.krishinova.backend.repository.YieldPredictionRepository;
import com.krishinova.backend.service.provider.AiProviderClient;
import com.krishinova.backend.service.provider.AiProviderClient.DiseaseDetectionAiResult;
import com.krishinova.backend.service.provider.AiProviderClient.YieldPredictionAiResult;
import com.krishinova.backend.service.provider.ExternalAssistantProvider;
import com.krishinova.backend.service.provider.ExternalMandiDataProvider;
import com.krishinova.backend.service.provider.OpenWeatherProvider;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.RestClient;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdvisoryAndExternalServicesUnitTest {

    @Mock
    private CropRecommendationRepository recommendationRepository;
    @Mock
    private CropRepository cropRepository;
    @Mock
    private YieldPredictionRepository yieldPredictionRepository;
    @Mock
    private DiseaseDetectionRepository diseaseDetectionRepository;
    @Mock
    private FertilizerRecommendationRepository fertilizerRepository;
    @Mock
    private IrrigationRecommendationRepository irrigationRepository;
    @Mock
    private AiProviderClient aiProviderClient;
    @Mock
    private FarmerLookupHelper lookupHelper;

    @TempDir
    Path tempUploadDir;

    private User farmer;
    private Farm farm;
    private Crop rice;

    @BeforeEach
    void setUp() {
        farmer = new User();
        farmer.setId(1L);
        farmer.setEmail("farmer@example.com");
        farmer.setRole(Role.FARMER);
        farmer.setActive(true);

        farm = new Farm();
        farm.setId(10L);
        farm.setFarmName("Delta Plot");
        farm.setLandArea(2.5);
        farm.setLandUnit(LandUnit.ACRE);
        farm.setSoilType(SoilType.ALLUVIAL);
        farm.setIrrigationType(IrrigationType.CANAL);
        farm.setFarmer(farmer);

        rice = new Crop();
        rice.setId(1L);
        rice.setName("Rice");
        rice.setCategory("Cereal");
        rice.setGrowingSeason(Season.KHARIF);
        rice.setSuitableSoilTypes("ALLUVIAL,CLAY,LOAMY");
        rice.setMinTemperatureC(20.0);
        rice.setMaxTemperatureC(35.0);
        rice.setMinPh(5.5);
        rice.setMaxPh(7.0);
        rice.setWaterRequirement("High (1200-1500 mm)");
        rice.setGrowthDurationDays(120);
        rice.setBaselineYieldPerAcre(18.0);
    }

    @Test
    void cropRecommendation_usesRuleBasedFallbackWhenAiUnavailable() {
        CropRecommendationServiceImpl service = new CropRecommendationServiceImpl(
                recommendationRepository, cropRepository, aiProviderClient, lookupHelper);

        CropRecommendationRequest req = new CropRecommendationRequest();
        req.setFarmId(10L);
        req.setSoilPh(6.5);
        req.setNitrogen(80.0);
        req.setPhosphorus(40.0);
        req.setPotassium(40.0);
        req.setTemperature(28.0);
        req.setHumidity(78.0);
        req.setRainfall(1100.0);
        req.setSeason(Season.KHARIF);
        req.setIrrigationAvailable(true);

        when(lookupHelper.requireActiveUser("farmer@example.com")).thenReturn(farmer);
        when(lookupHelper.requireOwnedFarm(10L, 1L)).thenReturn(farm);
        when(aiProviderClient.recommendCrops(req)).thenReturn(Optional.empty());
        when(cropRepository.findAll()).thenReturn(List.of(rice));
        when(recommendationRepository.save(any(CropRecommendation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        CropRecommendationResponse res = service.recommendCrops("farmer@example.com", req);

        assertFalse(res.isAiProviderConnected());
        assertEquals("RULE_BASED_FALLBACK", res.getSource());
        assertEquals("Rice", res.getRecommendedCrops().get(0).getCropName());
        assertTrue(res.getRecommendedCrops().get(0).getSuitabilityScore() >= 90.0);
    }

    @Test
    void yieldPrediction_omitsConfidenceWhenFallbackAndPreservesConfidenceWhenAiConnected() {
        YieldPredictionServiceImpl service = new YieldPredictionServiceImpl(
                yieldPredictionRepository, cropRepository, aiProviderClient, lookupHelper);

        YieldPredictionRequest req = new YieldPredictionRequest();
        req.setFarmId(10L);
        req.setCropId(1L);
        req.setCultivatedArea(2.0);
        req.setSoilPh(6.5);
        req.setNitrogen(80.0);
        req.setPhosphorus(40.0);
        req.setPotassium(40.0);
        req.setRainfall(900.0);
        req.setTemperature(28.0);
        req.setIrrigationType(IrrigationType.DRIP);
        req.setSowingDate(LocalDate.of(2026, 7, 1));

        when(lookupHelper.requireActiveUser("farmer@example.com")).thenReturn(farmer);
        when(lookupHelper.requireOwnedFarm(10L, 1L)).thenReturn(farm);
        when(cropRepository.findById(1L)).thenReturn(Optional.of(rice));
        when(yieldPredictionRepository.save(any(YieldPrediction.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        when(aiProviderClient.predictYield(req, rice)).thenReturn(Optional.empty());
        YieldPredictionResponse fallback = service.predictYield("farmer@example.com", req);
        assertEquals("BASELINE_HEURISTIC_FALLBACK", fallback.getSource());
        assertNull(fallback.getPredictionConfidence());
        assertTrue(fallback.getEstimatedYield() > 0);

        when(aiProviderClient.predictYield(req, rice)).thenReturn(Optional.of(
                new YieldPredictionAiResult(41.5, "QUINTAL", 0.87, List.of("Soil NPK"), List.of("Drip timing"))));
        YieldPredictionResponse aiResp = service.predictYield("farmer@example.com", req);
        assertEquals("AI_MODEL", aiResp.getSource());
        assertEquals(0.87, aiResp.getPredictionConfidence());
        assertEquals(41.5, aiResp.getEstimatedYield());
    }

    @Test
    void diseaseDetection_validatesMultipartAndHandlesProviderSuccessAndFailure() {
        DiseaseServiceImpl service = new DiseaseServiceImpl(
                diseaseDetectionRepository, aiProviderClient, lookupHelper, tempUploadDir.toString());

        when(lookupHelper.requireActiveUser("farmer@example.com")).thenReturn(farmer);

        MockMultipartFile badType = new MockMultipartFile(
                "image", "malware.exe", "application/octet-stream", "abc".getBytes());
        assertThrows(BadRequestException.class,
                () -> service.detectDisease("farmer@example.com", badType, null, "Rice"));

        MockMultipartFile validImg = new MockMultipartFile(
                "image", "leaf.jpg", "image/jpeg", new byte[]{1, 2, 3, 4});
        when(aiProviderClient.detectDisease(any(Path.class), eq("Rice")))
                .thenThrow(new ServiceUnavailableException("AI offline"));
        assertThrows(ServiceUnavailableException.class,
                () -> service.detectDisease("farmer@example.com", validImg, null, "Rice"));

        when(aiProviderClient.detectDisease(any(Path.class), eq("Rice")))
                .thenReturn(new DiseaseDetectionAiResult("Leaf Blast", 0.92, "Lesions", "MODERATE", "Fungicide guidance"));
        when(diseaseDetectionRepository.save(any(DiseaseDetection.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        DiseaseDetectionResponse detected = service.detectDisease("farmer@example.com", validImg, null, "Rice");
        assertEquals("Leaf Blast", detected.getDiseaseName());
        assertEquals(0.92, detected.getConfidence());
    }

    @Test
    void fertilizerAndIrrigationAdvisors_computeTransparentRuleBasedResults() {
        FertilizerServiceImpl fertService = new FertilizerServiceImpl(fertilizerRepository, lookupHelper);
        IrrigationServiceImpl irrigService = new IrrigationServiceImpl(irrigationRepository, lookupHelper);

        when(lookupHelper.requireActiveUser("farmer@example.com")).thenReturn(farmer);
        when(lookupHelper.requireOwnedFarm(10L, 1L)).thenReturn(farm);
        when(fertilizerRepository.save(any(FertilizerRecommendation.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(irrigationRepository.save(any(IrrigationRecommendation.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        FertilizerRequest fertReq = new FertilizerRequest();
        fertReq.setFarmId(10L);
        fertReq.setCropName("Rice");
        fertReq.setNitrogen(30.0);
        fertReq.setPhosphorus(40.0);
        fertReq.setPotassium(40.0);
        fertReq.setSoilPh(6.3);
        fertReq.setCultivatedArea(2.0);

        FertilizerResponse fertRes = fertService.recommend("farmer@example.com", fertReq);
        assertEquals("46-0-0", fertRes.getNpkComposition());
        assertEquals("RULE_BASED_CALCULATION", fertRes.getSource());
        assertTrue(fertRes.getSuggestedQuantity() > 0);

        IrrigationRequest irrigReq = new IrrigationRequest();
        irrigReq.setFarmId(10L);
        irrigReq.setCropName("Rice");
        irrigReq.setSoilType(SoilType.ALLUVIAL);
        irrigReq.setSoilMoisture(20.0);
        irrigReq.setTemperature(33.0);
        irrigReq.setHumidity(60.0);
        irrigReq.setRainfall(2.0);
        irrigReq.setCultivatedArea(2.0);
        irrigReq.setIrrigationType(IrrigationType.DRIP);

        IrrigationResponse irrigRes = irrigService.recommend("farmer@example.com", irrigReq);
        assertTrue(Boolean.TRUE.equals(irrigRes.getIrrigationNeededNow()));
        assertNotNull(irrigRes.getLimitations());
    }

    @Test
    void unconfiguredExternalProviders_failCleanlyWithServiceUnavailable() {
        RestClient client = RestClient.create();

        OpenWeatherProvider weather = new OpenWeatherProvider(client, "", "https://api.openweathermap.org/data/2.5");
        assertThrows(ServiceUnavailableException.class, () -> weather.getCurrentWeather("Bhubaneswar"));

        ExternalMandiDataProvider mandi = new ExternalMandiDataProvider(client, "", "");
        assertThrows(ServiceUnavailableException.class, () -> mandi.fetchPrices("Rice", null, null, null, null));

        ExternalAssistantProvider assistant = new ExternalAssistantProvider(client, false, false, "");
        assertThrows(ServiceUnavailableException.class, () -> assistant.generateReply(1L, "Hello", "en"));
    }
}
