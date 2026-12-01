package com.fittrack;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fittrack.dto.LoginRequest;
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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for authentication endpoints, user registration, login flows, and validation rules.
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
class AuthControllerTest {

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

    /**
     * Cleans up repository state before each test to guarantee complete test isolation.
     */
    @BeforeEach
    void setUp() {
        progressLogRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    /**
     * Verifies that the public health check endpoint can be accessed without authentication.
     */
    @Test
    @DisplayName("GET /api/health should return 200 OK without requiring authentication")
    void healthCheckShouldBePermittedWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
    }

    /**
     * Verifies successful user registration with valid details returns 201 Created and a valid JWT token.
     */
    @Test
    @DisplayName("POST /auth/signup succeeds with valid credentials and returns JWT token")
    void signupSuccessReturnsTokenAndUserDetails() throws Exception {
        SignupRequest signupRequest = SignupRequest.builder()
                .name("Test User")
                .email("test@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signupRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.userId", notNullValue()))
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value("test@example.com"));
    }

    /**
     * Verifies that attempting to register with an already existing email returns 400 Bad Request.
     */
    @Test
    @DisplayName("POST /auth/signup fails when email is already registered")
    void signupFailsWhenEmailAlreadyExists() throws Exception {
        SignupRequest initialSignup = SignupRequest.builder()
                .name("Original User")
                .email("duplicate@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(initialSignup)))
                .andExpect(status().isCreated());

        SignupRequest duplicateSignup = SignupRequest.builder()
                .name("Another User")
                .email("duplicate@example.com")
                .password("otherpassword")
                .build();

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicateSignup)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message", containsString("Email is already registered")));
    }

    /**
     * Verifies that signup request with missing or invalid fields triggers validation errors.
     */
    @Test
    @DisplayName("POST /auth/signup fails with 400 when validation constraints are violated")
    void signupFailsWhenValidationErrors() throws Exception {
        // Missing name, invalid email format, short password (< 6 chars)
        SignupRequest invalidRequest = SignupRequest.builder()
                .name("")
                .email("not-a-valid-email")
                .password("123")
                .build();

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.validationErrors.name", notNullValue()))
                .andExpect(jsonPath("$.validationErrors.email", notNullValue()))
                .andExpect(jsonPath("$.validationErrors.password", notNullValue()));
    }

    /**
     * Verifies that an existing user can log in with valid credentials and receive a JWT token.
     */
    @Test
    @DisplayName("POST /auth/login succeeds with correct credentials")
    void loginSuccessWithValidCredentials() throws Exception {
        SignupRequest signup = SignupRequest.builder()
                .name("Login User")
                .email("login@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signup)))
                .andExpect(status().isCreated());

        LoginRequest loginRequest = LoginRequest.builder()
                .email("login@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.email").value("login@example.com"))
                .andExpect(jsonPath("$.name").value("Login User"));
    }

    /**
     * Verifies that login fails with 401 Unauthorized when an incorrect password is provided.
     */
    @Test
    @DisplayName("POST /auth/login fails with 401 when password is wrong")
    void loginFailsWithIncorrectPassword() throws Exception {
        SignupRequest signup = SignupRequest.builder()
                .name("User")
                .email("authfail@example.com")
                .password("correctpassword")
                .build();

        mockMvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(signup)))
                .andExpect(status().isCreated());

        LoginRequest badLogin = LoginRequest.builder()
                .email("authfail@example.com")
                .password("wrongpassword")
                .build();

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badLogin)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    /**
     * Verifies that login fails with 401 Unauthorized when the email does not exist.
     */
    @Test
    @DisplayName("POST /auth/login fails with 401 when email is not registered")
    void loginFailsWithUnregisteredEmail() throws Exception {
        LoginRequest nonExistentLogin = LoginRequest.builder()
                .email("nonexistent@example.com")
                .password("password123")
                .build();

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(nonExistentLogin)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    /**
     * Verifies that login fails with 400 Bad Request when mandatory fields are blank.
     */
    @Test
    @DisplayName("POST /auth/login fails with 400 when required fields are missing")
    void loginFailsWhenValidationErrors() throws Exception {
        LoginRequest invalidLogin = LoginRequest.builder()
                .email("")
                .password("")
                .build();

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidLogin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.validationErrors.email", notNullValue()))
                .andExpect(jsonPath("$.validationErrors.password", notNullValue()));
    }
}
