package com.fittrack;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fittrack.dto.ProfileRequest;
import com.fittrack.dto.SignupRequest;
import com.fittrack.repository.ProfileRepository;
import com.fittrack.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests verifying user profile retrieval, full and partial updates, and authorization.
 * Uses an isolated in-memory H2 database configured inline to override any environment variables.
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
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private com.fittrack.repository.ProgressLogRepository progressLogRepository;

    private String userToken;
    private Long userId;

    /**
     * Cleans database state and provisions an authenticated test user before each test run.
     */
    @BeforeEach
    void setUp() throws Exception {
        progressLogRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();

        SignupRequest signup = SignupRequest.builder()
                .name("Profile Athlete")
                .email("profiletest@example.com")
                .password("password123")
                .build();

        MvcResult result = mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signup)))
                .andExpect(status().isCreated())
                .andReturn();

        var auth = objectMapper.readTree(result.getResponse().getContentAsString());
        userToken = auth.get("token").asText();
        userId = auth.get("userId").asLong();
    }

    /**
     * Verifies that profile endpoints reject unauthenticated requests with 401 Unauthorized.
     */
    @Test
    @DisplayName("Profile endpoints return 401 Unauthorized when requested without a token")
    void unauthenticatedProfileRequestsShouldFail() throws Exception {
        mockMvc.perform(get("/profile"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(put("/profile")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Verifies that authenticated user can retrieve their initial profile.
     */
    @Test
    @DisplayName("GET /profile returns initial profile data for the authenticated user")
    void getInitialProfileSuccess() throws Exception {
        mockMvc.perform(get("/profile")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.email").value("profiletest@example.com"))
                .andExpect(jsonPath("$.name").value("Profile Athlete"));
    }

    /**
     * Verifies that an authenticated user can update all profile fields and verify persistence.
     */
    @Test
    @DisplayName("PUT /profile updates all metrics and persists changes")
    void updateProfileShouldPersistAllMetrics() throws Exception {
        ProfileRequest updateReq = ProfileRequest.builder()
                .height(182.5)
                .weight(78.0)
                .goalWeight(74.0)
                .weeklyTarget(5)
                .build();

        mockMvc.perform(put("/profile")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.userId").value(userId))
                .andExpect(jsonPath("$.height").value(182.5))
                .andExpect(jsonPath("$.weight").value(78.0))
                .andExpect(jsonPath("$.goalWeight").value(74.0))
                .andExpect(jsonPath("$.weeklyTarget").value(5));

        // Subsequent GET verifies persistence
        mockMvc.perform(get("/profile")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.height").value(182.5))
                .andExpect(jsonPath("$.weight").value(78.0))
                .andExpect(jsonPath("$.goalWeight").value(74.0))
                .andExpect(jsonPath("$.weeklyTarget").value(5));
    }

    /**
     * Verifies that partial updates preserve unmodified profile metrics.
     */
    @Test
    @DisplayName("PUT /profile with partial payload preserves previously established metrics")
    void partialProfileUpdateShouldPreserveUnchangedFields() throws Exception {
        // First set initial height and weight
        ProfileRequest initialUpdate = ProfileRequest.builder()
                .height(175.0)
                .weight(70.0)
                .goalWeight(68.0)
                .weeklyTarget(4)
                .build();

        mockMvc.perform(put("/profile")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(initialUpdate)))
                .andExpect(status().isOk());

        // Now perform partial update changing only weight and weeklyTarget
        ProfileRequest partialUpdate = ProfileRequest.builder()
                .weight(69.5)
                .weeklyTarget(6)
                .build();

        mockMvc.perform(put("/profile")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(partialUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.height").value(175.0))
                .andExpect(jsonPath("$.weight").value(69.5))
                .andExpect(jsonPath("$.goalWeight").value(68.0))
                .andExpect(jsonPath("$.weeklyTarget").value(6));
    }
}
