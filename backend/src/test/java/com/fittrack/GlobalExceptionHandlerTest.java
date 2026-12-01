package com.fittrack;

import com.fittrack.controller.AuthController;
import com.fittrack.dto.ErrorResponse;
import com.fittrack.dto.SignupRequest;
import com.fittrack.exception.*;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying that the {@link GlobalExceptionHandler} translates exceptions
 * into standardized {@link ErrorResponse} DTOs with appropriate HTTP status codes,
 * without leaking raw SQL, database internals, connection strings, or stack traces.
 */
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;
    private HttpServletRequest request;

    /**
     * Initializes handler and a mock HTTP request before each test.
     */
    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setRequestURI("/api/test");
        request = mockRequest;
    }

    /**
     * Verifies handling of {@link ResourceNotFoundException} yields 404 Not Found.
     */
    @Test
    @DisplayName("handleResourceNotFoundException should return 404 NOT_FOUND")
    void testHandleResourceNotFoundException() {
        ResourceNotFoundException ex = new ResourceNotFoundException("Workout not found with id: 123");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleResourceNotFoundException(ex, request);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(404, body.getStatus());
        assertEquals("Not Found", body.getError());
        assertEquals("Workout not found with id: 123", body.getMessage());
        assertEquals("/api/test", body.getPath());
        assertNotNull(body.getTimestamp());
    }

    /**
     * Verifies handling of {@link BadRequestException} yields 400 Bad Request.
     */
    @Test
    @DisplayName("handleBadRequestException should return 400 BAD_REQUEST")
    void testHandleBadRequestException() {
        BadRequestException ex = new BadRequestException("Workout type is required");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleBadRequestException(ex, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(400, body.getStatus());
        assertEquals("Bad Request", body.getError());
        assertEquals("Workout type is required", body.getMessage());
        assertEquals("/api/test", body.getPath());
    }

    /**
     * Verifies handling of {@link UnauthorizedException} yields 401 Unauthorized.
     */
    @Test
    @DisplayName("handleUnauthorizedException should return 401 UNAUTHORIZED")
    void testHandleUnauthorizedException() {
        UnauthorizedException ex = new UnauthorizedException("User is not authenticated");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleUnauthorizedException(ex, request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(401, body.getStatus());
        assertEquals("Unauthorized", body.getError());
        assertEquals("User is not authenticated", body.getMessage());
    }

    /**
     * Verifies handling of {@link ForbiddenException} yields 403 Forbidden.
     */
    @Test
    @DisplayName("handleForbiddenException should return 403 FORBIDDEN")
    void testHandleForbiddenException() {
        ForbiddenException ex = new ForbiddenException("You are not authorized to modify this workout");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleForbiddenException(ex, request);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(403, body.getStatus());
        assertEquals("Forbidden", body.getError());
        assertEquals("You are not authorized to modify this workout", body.getMessage());
    }

    /**
     * Verifies handling of {@link DataIntegrityViolationException} yields 409 Conflict with sanitized message.
     */
    @Test
    @DisplayName("handleDataIntegrityViolationException should return 409 CONFLICT with safe message")
    void testHandleDataIntegrityViolationException() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException("duplicate key value violates unique constraint 'users_email_key'");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleDataIntegrityViolationException(ex, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(409, body.getStatus());
        assertEquals("Conflict", body.getError());
        assertEquals("Data conflict or integrity constraint violation. Please verify your submitted data.", body.getMessage());
        assertEquals("/api/test", body.getPath());
        assertFalse(body.getMessage().contains("users_email_key"), "Must not leak internal table or constraint names");
    }

    /**
     * Verifies handling of custom {@link DataAccessFailureException} yields 503 Service Unavailable with safe message.
     */
    @Test
    @DisplayName("handleDataAccessFailureException should return 503 SERVICE_UNAVAILABLE with safe message")
    void testHandleDataAccessFailureException() {
        DataAccessFailureException ex = new DataAccessFailureException("Internal connection pool exhausted", new RuntimeException("HikariPool-1 - Connection is not available"));
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleDataAccessFailureException(ex, request);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(503, body.getStatus());
        assertEquals("Service Unavailable", body.getError());
        assertEquals("Database service is temporarily unavailable. Please try again later.", body.getMessage());
        assertEquals("/api/test", body.getPath());
        assertFalse(body.getMessage().contains("HikariPool"), "Must not leak internal pool details");
    }

    /**
     * Verifies handling of Spring DataAccessException yields 503 Service Unavailable.
     */
    @Test
    @DisplayName("handleDatabaseAndConnectionException with DataAccessException should return 503")
    void testHandleDataAccessException() {
        QueryTimeoutException ex = new QueryTimeoutException("Query timed out after 30 seconds");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleDatabaseAndConnectionException(ex, request);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(503, body.getStatus());
        assertEquals("Service Unavailable", body.getError());
        assertEquals("Database service is temporarily unavailable. Please try again later.", body.getMessage());
    }

    /**
     * Verifies handling of connection failures (e.g. CannotCreateTransactionException) yields 503 Service Unavailable.
     */
    @Test
    @DisplayName("handleDatabaseAndConnectionException with CannotCreateTransactionException should return 503")
    void testHandleCannotCreateTransactionException() {
        CannotCreateTransactionException ex = new CannotCreateTransactionException("Could not open JDBC Connection for transaction", new SQLException("Connection refused"));
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleDatabaseAndConnectionException(ex, request);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(503, body.getStatus());
        assertEquals("Service Unavailable", body.getError());
        assertEquals("Database service is temporarily unavailable. Please try again later.", body.getMessage());
    }

    /**
     * Verifies handling of raw SQLException yields 503 Service Unavailable with sanitized message.
     */
    @Test
    @DisplayName("handleDatabaseAndConnectionException with SQLException should return 503 without leaking SQL")
    void testHandleSQLException() {
        SQLException ex = new SQLException("SELECT * FROM secret_table WHERE id = 1 - connection closed", "08006");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleDatabaseAndConnectionException(ex, request);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(503, body.getStatus());
        assertEquals("Database service is temporarily unavailable. Please try again later.", body.getMessage());
        assertFalse(body.getMessage().contains("secret_table"), "Must never leak SQL statements or schema names");
    }

    /**
     * Verifies handling of legacy {@link ResponseStatusException} yields corresponding status.
     */
    @Test
    @DisplayName("handleResponseStatusException should return matching HTTP status")
    void testHandleResponseStatusException() {
        ResponseStatusException ex = new ResponseStatusException(HttpStatus.CONFLICT, "Already exists");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleResponseStatusException(ex, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(409, body.getStatus());
        assertEquals("Already exists", body.getMessage());
    }

    /**
     * Verifies handling of {@link BadCredentialsException} yields 401 Unauthorized with safe message.
     */
    @Test
    @DisplayName("handleBadCredentialsException should return 401 UNAUTHORIZED")
    void testHandleBadCredentialsException() {
        BadCredentialsException ex = new BadCredentialsException("Bad credentials");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleBadCredentialsException(ex, request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(401, body.getStatus());
        assertEquals("Invalid email or password", body.getMessage());
    }

    /**
     * Verifies handling of Spring Security {@link AccessDeniedException} yields 403 Forbidden.
     */
    @Test
    @DisplayName("handleAccessDeniedException should return 403 FORBIDDEN")
    void testHandleAccessDeniedException() {
        AccessDeniedException ex = new AccessDeniedException("Access denied");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleAccessDeniedException(ex, request);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(403, body.getStatus());
        assertEquals("Access denied", body.getMessage());
    }

    /**
     * Verifies handling of {@link MethodArgumentNotValidException} yields 400 with validation errors map.
     */
    @Test
    @DisplayName("handleValidationException should return 400 BAD_REQUEST with field error map")
    void testHandleValidationException() throws NoSuchMethodException {
        SignupRequest target = new SignupRequest();
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(target, "signupRequest");
        bindingResult.addError(new FieldError("signupRequest", "name", "Name is required"));
        bindingResult.addError(new FieldError("signupRequest", "email", "Invalid email format"));

        Method method = AuthController.class.getMethod("signup", SignupRequest.class);
        MethodParameter parameter = new MethodParameter(method, 0);

        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleValidationException(ex, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(400, body.getStatus());
        assertEquals("Bad Request", body.getError());
        assertEquals("Validation failed for request fields", body.getMessage());
        assertEquals("/api/test", body.getPath());
        assertNotNull(body.getValidationErrors());
        assertEquals("Name is required", body.getValidationErrors().get("name"));
        assertEquals("Invalid email format", body.getValidationErrors().get("email"));
    }

    /**
     * Verifies catch-all handler for unexpected {@link Exception} yields 500 Internal Server Error without leaking internal messages.
     */
    @Test
    @DisplayName("handleGenericException should return 500 INTERNAL_SERVER_ERROR with sanitized message")
    void testHandleGenericException() {
        RuntimeException ex = new RuntimeException("NullPointerException in proprietary algorithm at line 42");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGenericException(ex, request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(500, body.getStatus());
        assertEquals("An unexpected error occurred. Please try again later.", body.getMessage());
        assertFalse(body.getMessage().contains("proprietary algorithm"), "Must not leak internal exception details");
    }
}
