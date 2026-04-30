package com.usedcar.trade;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UsedCarTradeApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerAndLoginShouldWork() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "newuser01",
                                "password", "Admin@123",
                                "confirmPassword", "Admin@123",
                                "phone", "13900000001",
                                "email", "newuser01@example.com"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.user.username").value("newuser01"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", "newuser01",
                                "password", "Admin@123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty());
    }

    @Test
    void filterCarsShouldReturnOnSaleCars() throws Exception {
        mockMvc.perform(get("/api/cars")
                        .param("brand", "Honda")
                        .param("page", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total", greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.records", hasSize(1)))
                .andExpect(jsonPath("$.data.records[0].status").value("ON_SALE"));
    }

    @Test
    void createInquiryShouldWorkForBuyer() throws Exception {
        String token = loginAndGetToken("buyer01", "Admin@123");
        mockMvc.perform(post("/api/orders/inquiry")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "carId", 1,
                                "message", "Can I inspect the car this weekend?"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("INIT"));
    }

    @Test
    void adminReviewShouldApprovePendingCar() throws Exception {
        String token = loginAndGetToken("admin", "Admin@123");
        mockMvc.perform(post("/api/admin/cars/2/review")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "approved", true,
                                "comment", "Review passed"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ON_SALE"));
    }

    @Test
    void predictPriceShouldReturnResult() throws Exception {
        mockMvc.perform(post("/api/predict/price")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "brand", "Honda",
                                "model", "Accord",
                                "regYear", 2019,
                                "mileage", 70000,
                                "gearbox", "自动",
                                "fuelType", "汽油"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.predictedPrice").isNumber())
                .andExpect(jsonPath("$.data.confidence").exists());
    }

    private String loginAndGetToken(String username, String password) throws Exception {
        String content = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "username", username,
                                "password", password
                        ))))
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode node = objectMapper.readTree(content);
        return node.path("data").path("token").asText();
    }
}
