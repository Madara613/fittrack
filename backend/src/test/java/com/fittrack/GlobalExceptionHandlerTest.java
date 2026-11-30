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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying that the {@link GlobalExceptionHandler} translates exceptions
 * into standardized {@link ErrorResponse} DTOs with appropriate HTTP status codes.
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
     * Verifies catch-all handler for unexpected {@link Exception} yields 500 Internal Server Error.
     */
    @Test
    @DisplayName("handleGenericException should return 500 INTERNAL_SERVER_ERROR")
    void testHandleGenericException() {
        RuntimeException ex = new RuntimeException("Unexpected error");
        ResponseEntity<ErrorResponse> response = exceptionHandler.handleGenericException(ex, request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        ErrorResponse body = response.getBody();
        assertNotNull(body);
        assertEquals(500, body.getStatus());
        assertTrue(body.getMessage().contains("Unexpected error"));
    }
}
