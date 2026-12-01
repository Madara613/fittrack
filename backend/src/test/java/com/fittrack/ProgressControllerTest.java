package com.fittrack;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fittrack.dto.ProgressLogRequest;
import com.fittrack.dto.SignupRequest;
import com.fittrack.repository.ProfileRepository;
import com.fittrack.repository.ProgressLogRepository;
import com.fittrack.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests verifying weight progress logging endpoints, chronological ordering,
 * input validation, and authenticated user isolation on an isolated in-memory H2 database.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.driverClassName=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ProgressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private ProgressLogRepository progressLogRepository;

    private String user1Token;
    private String user2Token;

    @BeforeEach
    void setUp() throws Exception {
        progressLogRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();

        // Register user 1
        SignupRequest signupUser1 = SignupRequest.builder()
                .name("Progress User One")
                .email("user1@example.com")
                .password("password123")
                .build();

        MvcResult result1 = mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupUser1)))
                .andExpect(status().isCreated())
                .andReturn();

        user1Token = objectMapper.readTree(result1.getResponse().getContentAsString()).get("token").asText();

        // Register user 2
        SignupRequest signupUser2 = SignupRequest.builder()
                .name("Progress User Two")
                .email("user2@example.com")
                .password("password456")
                .build();

        MvcResult result2 = mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupUser2)))
                .andExpect(status().isCreated())
                .andReturn();

        user2Token = objectMapper.readTree(result2.getResponse().getContentAsString()).get("token").asText();
    }

    @AfterEach
    void tearDown() {
        progressLogRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /progress should record a new weight log and return 201 Created")
    void createProgressLog_Success() throws Exception {
        ProgressLogRequest request = ProgressLogRequest.builder()
                .weight(76.5)
                .date(LocalDate.of(2026, 11, 25))
                .build();

        mockMvc.perform(post("/progress")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.weight", is(76.5)))
                .andExpect(jsonPath("$.date", is("2026-11-25")));
    }

    @Test
    @DisplayName("POST /progress should default to current date when date is omitted")
    void createProgressLog_DefaultDate() throws Exception {
        ProgressLogRequest request = ProgressLogRequest.builder()
                .weight(75.0)
                .build();

        mockMvc.perform(post("/progress")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.weight", is(75.0)))
                .andExpect(jsonPath("$.date", is(LocalDate.now().toString())));
    }

    @Test
    @DisplayName("POST /progress without weight should return 400 Bad Request")
    void createProgressLog_MissingWeight() throws Exception {
        ProgressLogRequest request = ProgressLogRequest.builder()
                .date(LocalDate.now())
                .build();

        mockMvc.perform(post("/progress")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Weight is required")));
    }

    @Test
    @DisplayName("POST /progress with negative or zero weight should return 400 Bad Request")
    void createProgressLog_ZeroOrNegativeWeight() throws Exception {
        ProgressLogRequest zeroRequest = ProgressLogRequest.builder()
                .weight(0.0)
                .build();

        mockMvc.perform(post("/progress")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(zeroRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Weight must be greater than zero")));

        ProgressLogRequest negativeRequest = ProgressLogRequest.builder()
                .weight(-5.5)
                .build();

        mockMvc.perform(post("/progress")
                        .header("Authorization", "Bearer " + user1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(negativeRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Weight must be greater than zero")));
    }

    @Test
    @DisplayName("GET /progress should return user's logs ordered by date ascending")
    void getProgressLogs_ChronologicalOrder() throws Exception {
        // Log entries out of order
        ProgressLogRequest log1 = ProgressLogRequest.builder()
                .weight(77.0)
                .date(LocalDate.of(2026, 11, 20))
                .build();

        ProgressLogRequest log2 = ProgressLogRequest.builder()
                .weight(75.5)
                .date(LocalDate.of(2026, 11, 28))
                .build();

        ProgressLogRequest log3 = ProgressLogRequest.builder()
                .weight(76.2)
                .date(LocalDate.of(2026, 11, 24))
                .build();

        mockMvc.perform(post("/progress").header("Authorization", "Bearer " + user1Token)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(log1)));
        mockMvc.perform(post("/progress").header("Authorization", "Bearer " + user1Token)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(log2)));
        mockMvc.perform(post("/progress").header("Authorization", "Bearer " + user1Token)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(log3)));

        mockMvc.perform(get("/progress")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].date", is("2026-11-20")))
                .andExpect(jsonPath("$[0].weight", is(77.0)))
                .andExpect(jsonPath("$[1].date", is("2026-11-24")))
                .andExpect(jsonPath("$[1].weight", is(76.2)))
                .andExpect(jsonPath("$[2].date", is("2026-11-28")))
                .andExpect(jsonPath("$[2].weight", is(75.5)));
    }

    @Test
    @DisplayName("GET /progress must be strictly scoped to the authenticated user")
    void getProgressLogs_UserScopedIsolation() throws Exception {
        // User 1 logs
        ProgressLogRequest user1Log = ProgressLogRequest.builder()
                .weight(80.0)
                .date(LocalDate.of(2026, 11, 10))
                .build();

        mockMvc.perform(post("/progress")
                .header("Authorization", "Bearer " + user1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user1Log)));

        // User 2 logs
        ProgressLogRequest user2Log = ProgressLogRequest.builder()
                .weight(65.0)
                .date(LocalDate.of(2026, 11, 12))
                .build();

        mockMvc.perform(post("/progress")
                .header("Authorization", "Bearer " + user2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user2Log)));

        // User 1 retrieves progress
        mockMvc.perform(get("/progress")
                        .header("Authorization", "Bearer " + user1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].weight", is(80.0)));

        // User 2 retrieves progress
        mockMvc.perform(get("/progress")
                        .header("Authorization", "Bearer " + user2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].weight", is(65.0)));
    }

    @Test
    @DisplayName("Unauthenticated requests to /progress should return 401 Unauthorized")
    void unauthenticatedAccess_Returns401() throws Exception {
        mockMvc.perform(get("/progress"))
                .andExpect(status().isUnauthorized());

        ProgressLogRequest req = ProgressLogRequest.builder()
                .weight(70.0)
                .build();

        mockMvc.perform(post("/progress")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }
}
