package com.krishinova.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krishinova.backend.entity.AssistantMessage;
import com.krishinova.backend.entity.MandiPrice;
import com.krishinova.backend.entity.Notification;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.enums.NotificationType;
import com.krishinova.backend.enums.Role;
import com.krishinova.backend.repository.AssistantMessageRepository;
import com.krishinova.backend.repository.MandiPriceRepository;
import com.krishinova.backend.repository.NotificationRepository;
import com.krishinova.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FullModulesIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private MandiPriceRepository mandiPriceRepository;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private AssistantMessageRepository assistantMessageRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private String registerAndLoginFarmer(String email, String phone) throws Exception {
        String registerPayload = String.format("""
                {
                  "fullName": "Full Test Farmer",
                  "email": "%s",
                  "phone": "%s",
                  "password": "password123",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """, email, phone);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated());

        return loginToken(email, "password123");
    }

    private String loginToken(String email, String password) throws Exception {
        String payload = String.format("""
                { "email": "%s", "password": "%s" }
                """, email, password);
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("accessToken").asText();
    }

    private User seedAdmin(String email, String phone) {
        User admin = new User();
        admin.setFullName("Full Test Admin");
        admin.setEmail(email);
        admin.setPhone(phone);
        admin.setPassword("adminPass123");
        admin.setState("Odisha");
        admin.setDistrict("Khordha");
        admin.setVillage("Bhubaneswar");
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        return userRepository.save(admin);
    }

    private long createFarm(String token, String name) throws Exception {
        String payload = String.format("""
                {
                  "farmName": "%s",
                  "landArea": 3.0,
                  "landUnit": "ACRE",
                  "soilType": "ALLUVIAL",
                  "irrigationType": "CANAL",
                  "state": "Odisha",
                  "district": "Ganjam",
                  "village": "Brahmapur"
                }
                """, name);
        MvcResult result = mockMvc.perform(post("/api/farms")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("data").get("id").asLong();
    }

    @Test
    void soilCropRecommendationYieldFertilizerIrrigationPlannerFinanceReports_endToEnd() throws Exception {
        String tokenA = registerAndLoginFarmer("full.farmer.a@example.com", "9456789011");
        String tokenB = registerAndLoginFarmer("full.farmer.b@example.com", "9456789012");
        long farmA = createFarm(tokenA, "Farmer A Main Plot");

        // 1. Soil CRUD + cross-farmer ownership check
        MvcResult soilCreate = mockMvc.perform(post("/api/soil")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "soilType": "ALLUVIAL",
                                  "phValue": 6.4,
                                  "nitrogen": 65.0,
                                  "phosphorus": 38.0,
                                  "potassium": 42.0,
                                  "moisture": 30.0
                                }
                                """, farmA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.phValue").value(6.4))
                .andReturn();
        long soilId = objectMapper.readTree(soilCreate.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        mockMvc.perform(get("/api/soil/farm/" + farmA).header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(get("/api/soil/" + soilId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/soil/" + soilId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "soilType": "LOAMY",
                                  "phValue": 6.7,
                                  "nitrogen": 72.0,
                                  "phosphorus": 40.0,
                                  "potassium": 45.0
                                }
                                """, farmA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.soilType").value("LOAMY"));

        // 2. Crop catalog + CropCycle CRUD + ownership
        MvcResult cropsRes = mockMvc.perform(get("/api/crops")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").isNotEmpty())
                .andReturn();
        long cropId = objectMapper.readTree(cropsRes.getResponse().getContentAsString())
                .get("data").get("content").get(0).get("id").asLong();

        MvcResult cycleRes = mockMvc.perform(post("/api/crop-cycles")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "cropId": %d,
                                  "sowingDate": "2026-07-01",
                                  "expectedHarvestDate": "2026-10-30",
                                  "actualHarvestDate": "2026-10-28",
                                  "cultivatedArea": 2.5,
                                  "status": "HARVESTED",
                                  "expectedYield": 40.0,
                                  "actualYield": 42.5
                                }
                                """, farmA, cropId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("HARVESTED"))
                .andReturn();
        long cycleId = objectMapper.readTree(cycleRes.getResponse().getContentAsString())
                .get("data").get("id").asLong();
        mockMvc.perform(get("/api/crop-cycles/" + cycleId).header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 3. Crop Recommendation (rule-based fallback)
        mockMvc.perform(post("/api/recommendations/crop")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "soilPh": 6.5,
                                  "nitrogen": 80.0,
                                  "phosphorus": 40.0,
                                  "potassium": 40.0,
                                  "temperature": 28.0,
                                  "humidity": 75.0,
                                  "rainfall": 900.0,
                                  "season": "KHARIF",
                                  "irrigationAvailable": true
                                }
                                """, farmA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.source").value("RULE_BASED_FALLBACK"))
                .andExpect(jsonPath("$.data.aiProviderConnected").value(false));

        // 4. Yield Prediction (baseline fallback, null confidence)
        mockMvc.perform(post("/api/yield/predict")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "cropId": %d,
                                  "cultivatedArea": 2.5,
                                  "soilPh": 6.5,
                                  "nitrogen": 80.0,
                                  "phosphorus": 40.0,
                                  "potassium": 40.0,
                                  "rainfall": 900.0,
                                  "temperature": 28.0,
                                  "irrigationType": "CANAL",
                                  "sowingDate": "2026-07-01"
                                }
                                """, farmA, cropId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.source").value("BASELINE_HEURISTIC_FALLBACK"))
                .andExpect(jsonPath("$.data.predictionConfidence").doesNotExist());

        // 5. Fertilizer & Irrigation advisors
        mockMvc.perform(post("/api/fertilizer/recommend")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "cropName": "Rice",
                                  "nitrogen": 45.0,
                                  "phosphorus": 35.0,
                                  "potassium": 35.0,
                                  "soilPh": 6.4,
                                  "cultivatedArea": 2.5
                                }
                                """, farmA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.source").value("RULE_BASED_CALCULATION"));

        mockMvc.perform(post("/api/irrigation/recommend")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "cropName": "Rice",
                                  "soilType": "ALLUVIAL",
                                  "soilMoisture": 25.0,
                                  "temperature": 31.0,
                                  "humidity": 65.0,
                                  "rainfall": 4.0,
                                  "cultivatedArea": 2.5,
                                  "irrigationType": "CANAL"
                                }
                                """, farmA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.irrigationNeededNow").value(true));

        // 6. Farm Planner activity + completion timestamp
        MvcResult actRes = mockMvc.perform(post("/api/planner/activities")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "cropCycleId": %d,
                                  "title": "Irrigate Plot",
                                  "activityType": "IRRIGATION",
                                  "scheduledDate": "2026-07-10",
                                  "priority": "HIGH"
                                }
                                """, farmA, cycleId)))
                .andExpect(status().isCreated())
                .andReturn();
        long actId = objectMapper.readTree(actRes.getResponse().getContentAsString())
                .get("data").get("id").asLong();

        mockMvc.perform(put("/api/planner/activities/" + actId)
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "cropCycleId": %d,
                                  "title": "Irrigate Plot",
                                  "activityType": "IRRIGATION",
                                  "scheduledDate": "2026-07-10",
                                  "status": "COMPLETED",
                                  "priority": "HIGH"
                                }
                                """, farmA, cycleId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());

        // 7. Finance BigDecimal expenses + income + summary
        mockMvc.perform(post("/api/finance/expenses")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "cropCycleId": %d,
                                  "category": "SEEDS",
                                  "amount": 2500.50,
                                  "expenseDate": "2026-07-01"
                                }
                                """, farmA, cycleId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/finance/income")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(String.format("""
                                {
                                  "farmId": %d,
                                  "cropCycleId": %d,
                                  "amount": 10000.75,
                                  "quantity": 10.0,
                                  "saleDate": "2026-11-01"
                                }
                                """, farmA, cycleId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/finance/summary").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalExpenses").value(2500.5))
                .andExpect(jsonPath("$.data.totalIncome").value(10000.75))
                .andExpect(jsonPath("$.data.netProfitOrLoss").value(7500.25))
                .andExpect(jsonPath("$.data.status").value("PROFIT"));

        // 8. Reports reflect actual DB records
        mockMvc.perform(get("/api/reports/farm-summary").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalFarms").value(1));
        mockMvc.perform(get("/api/reports/crop-summary").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCropCycles").value(1));
        mockMvc.perform(get("/api/reports/financial-summary").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.netProfitOrLoss").value(7500.25));
        mockMvc.perform(get("/api/reports/yield-summary").header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.harvestedCyclesCount").value(1))
                .andExpect(jsonPath("$.data.totalActualHarvestedYield").value(42.5));
    }

    @Test
    void adminUserFarmManagement_diseaseWeatherMandiSchemesNotificationsAssistant_endToEnd() throws Exception {
        String farmerToken = registerAndLoginFarmer("ops.farmer@example.com", "9456789021");
        String otherToken = registerAndLoginFarmer("ops.other@example.com", "9456789022");
        User farmerUser = userRepository.findByEmail("ops.farmer@example.com").orElseThrow();
        User adminUser = seedAdmin("ops.admin@krishinova.com", "9456789023");
        String adminToken = loginToken("ops.admin@krishinova.com", "adminPass123");
        long farmId = createFarm(farmerToken, "Ops Test Farm");

        // Admin user details, farm list, farm details, status toggle, self-deactivate rejection
        mockMvc.perform(get("/api/admin/users/" + farmerUser.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("ops.farmer@example.com"))
                .andExpect(jsonPath("$.data.password").doesNotExist());

        mockMvc.perform(get("/api/admin/farms")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").isNumber());

        mockMvc.perform(get("/api/admin/farms/" + farmId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.farmName").value("Ops Test Farm"));

        mockMvc.perform(put("/api/admin/users/" + adminUser.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/admin/users/" + farmerUser.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.active").value(false));

        // Deactivated farmer's existing JWT is rejected with 401
        mockMvc.perform(get("/api/farms").header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isUnauthorized());

        // Re-activate farmer
        mockMvc.perform(put("/api/admin/users/" + farmerUser.getId() + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\": true}"))
                .andExpect(status().isOk());

        // Disease invalid upload -> 400; valid upload when AI unconfigured -> 503
        MockMultipartFile badFile = new MockMultipartFile("image", "bad.txt", "text/plain", "text".getBytes());
        mockMvc.perform(multipart("/api/disease/detect").file(badFile)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isBadRequest());

        MockMultipartFile jpgFile = new MockMultipartFile("image", "leaf.jpg", "image/jpeg", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/api/disease/detect").file(jpgFile)
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable());

        // Weather unconfigured -> 503
        mockMvc.perform(get("/api/weather/current?location=Bhubaneswar")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable());

        // Mandi DB empty & unconfigured -> 503; with DB record -> 200 filtered
        mockMvc.perform(get("/api/mandi/prices?crop=UnknownCrop")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isServiceUnavailable());

        MandiPrice price = new MandiPrice();
        price.setCropName("Rice");
        price.setMarketName("Brahmapur APMC");
        price.setState("Odisha");
        price.setDistrict("Ganjam");
        price.setMinPrice(new BigDecimal("2100.00"));
        price.setMaxPrice(new BigDecimal("2300.00"));
        price.setModalPrice(new BigDecimal("2200.00"));
        price.setPriceUnit("INR/QUINTAL");
        price.setRecordedDate(LocalDate.of(2026, 12, 1));
        price.setSource("TEST_SYNCED_RECORD");
        mandiPriceRepository.save(price);

        mockMvc.perform(get("/api/mandi/prices?crop=Rice&state=Odisha")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].marketName").value("Brahmapur APMC"));

        // Schemes seed retrieval & search
        mockMvc.perform(get("/api/schemes/search?query=PM-KISAN&state=Odisha")
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].verifiedCurrent").value(false));

        // Notifications ownership
        Notification notif = new Notification();
        notif.setUser(farmerUser);
        notif.setTitle("Soil Reminder");
        notif.setMessage("Schedule soil check");
        notif.setNotificationType(NotificationType.REMINDER);
        notif.setRead(false);
        notif = notificationRepository.save(notif);

        mockMvc.perform(get("/api/notifications/unread").header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
        mockMvc.perform(patch("/api/notifications/" + notif.getId() + "/read")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/notifications/read-all").header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updatedCount").value(1));
        mockMvc.perform(delete("/api/notifications/" + notif.getId())
                        .header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk());

        // Assistant provider failure -> 503; history ownership
        mockMvc.perform(post("/api/assistant/chat")
                        .header("Authorization", "Bearer " + farmerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"How to grow rice?\", \"language\": \"en\"}"))
                .andExpect(status().isServiceUnavailable());

        AssistantMessage msg = new AssistantMessage();
        msg.setUser(farmerUser);
        msg.setLanguage("en");
        msg.setUserMessage("Sample question");
        msg.setAssistantReply("Sample reply");
        msg.setProviderSource("EXTERNAL_AI");
        assistantMessageRepository.save(msg);

        mockMvc.perform(get("/api/assistant/history").header("Authorization", "Bearer " + farmerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
        mockMvc.perform(get("/api/assistant/history").header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }
}
