package com.fittrack.service;

import com.fittrack.dto.LoginRequest;
import com.fittrack.dto.SignupRequest;
import com.fittrack.entity.User;
import com.fittrack.exception.BadRequestException;
import com.fittrack.exception.DataAccessFailureException;
import com.fittrack.repository.ProfileRepository;
import com.fittrack.repository.UserRepository;
import com.fittrack.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying that AuthService wraps repository and data integrity failures
 * into meaningful exceptions (DataAccessFailureException, BadRequestException) with SLF4J logging.
 */
class AuthServiceExceptionTest {

    private AuthService authService;

    // Control flags for proxy behavior
    private boolean existsByEmailThrowsDataAccessException = false;
    private boolean saveUserThrowsDataIntegrityViolation = false;
    private boolean saveUserThrowsDataAccessException = false;
    private boolean findByEmailThrowsDataAccessException = false;

    @BeforeEach
    void setUp() {
        existsByEmailThrowsDataAccessException = false;
        saveUserThrowsDataIntegrityViolation = false;
        saveUserThrowsDataAccessException = false;
        findByEmailThrowsDataAccessException = false;

        UserRepository userRepository = (UserRepository) Proxy.newProxyInstance(
                UserRepository.class.getClassLoader(),
                new Class<?>[]{UserRepository.class},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return handleObjectMethod(proxy, method, args);
                    }
                    if ("existsByEmail".equals(method.getName())) {
                        if (existsByEmailThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database connection timeout");
                        }
                        return false;
                    }
                    if ("save".equals(method.getName())) {
                        if (saveUserThrowsDataIntegrityViolation) {
                            throw new DataIntegrityViolationException("Unique constraint violation");
                        }
                        if (saveUserThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database write failure");
                        }
                        User u = (User) args[0];
                        return User.builder().id(1L).name(u.getName()).email(u.getEmail()).password(u.getPassword()).build();
                    }
                    if ("findByEmail".equals(method.getName())) {
                        if (findByEmailThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database read failure");
                        }
                        return Optional.of(User.builder().id(1L).email((String) args[0]).password("encoded").build());
                    }
                    return null;
                }
        );

        ProfileRepository profileRepository = (ProfileRepository) Proxy.newProxyInstance(
                ProfileRepository.class.getClassLoader(),
                new Class<?>[]{ProfileRepository.class},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return handleObjectMethod(proxy, method, args);
                    }
                    if ("save".equals(method.getName())) {
                        return args[0];
                    }
                    return null;
                }
        );

        PasswordEncoder passwordEncoder = (PasswordEncoder) Proxy.newProxyInstance(
                PasswordEncoder.class.getClassLoader(),
                new Class<?>[]{PasswordEncoder.class},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return handleObjectMethod(proxy, method, args);
                    }
                    if ("encode".equals(method.getName())) {
                        return "encodedPassword";
                    }
                    return null;
                }
        );

        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(
                jwtService, "secretKey", "TestSecretKeyForJwtAuthenticationThatNeedsToBeVeryLongIndeed123456");
        ReflectionTestUtils.setField(
                jwtService, "jwtExpiration", 86400000L);

        AuthenticationManager authenticationManager = (AuthenticationManager) Proxy.newProxyInstance(
                AuthenticationManager.class.getClassLoader(),
                new Class<?>[]{AuthenticationManager.class},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return handleObjectMethod(proxy, method, args);
                    }
                    return args[0];
                }
        );

        UserDetails dummyUserDetails = org.springframework.security.core.userdetails.User.builder()
                .username("test@example.com")
                .password("encoded")
                .authorities("ROLE_USER")
                .build();

        UserDetailsService userDetailsService = (UserDetailsService) Proxy.newProxyInstance(
                UserDetailsService.class.getClassLoader(),
                new Class<?>[]{UserDetailsService.class},
                (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return handleObjectMethod(proxy, method, args);
                    }
                    return dummyUserDetails;
                }
        );

        authService = new AuthService(
                userRepository,
                profileRepository,
                passwordEncoder,
                jwtService,
                authenticationManager,
                userDetailsService
        );
    }

    private static Object handleObjectMethod(Object proxy, Method method, Object[] args) {
        return switch (method.getName()) {
            case "toString" -> proxy.getClass().getName() + "@" + Integer.toHexString(System.identityHashCode(proxy));
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> null;
        };
    }

    @Test
    @DisplayName("signup should throw DataAccessFailureException when existsByEmail encounters DataAccessException")
    void signupThrowsDataAccessFailureOnEmailCheckFailure() {
        existsByEmailThrowsDataAccessException = true;

        SignupRequest request = SignupRequest.builder()
                .name("Test User")
                .email("test@example.com")
                .password("password123")
                .build();

        DataAccessFailureException ex = assertThrows(DataAccessFailureException.class, () -> authService.signup(request));
        assertTrue(ex.getMessage().contains("Failed to check email availability"));
    }

    @Test
    @DisplayName("signup should throw BadRequestException when save triggers DataIntegrityViolationException (duplicate email)")
    void signupThrowsBadRequestOnDataIntegrityViolation() {
        saveUserThrowsDataIntegrityViolation = true;

        SignupRequest request = SignupRequest.builder()
                .name("Duplicate User")
                .email("duplicate@example.com")
                .password("password123")
                .build();

        BadRequestException ex = assertThrows(BadRequestException.class, () -> authService.signup(request));
        assertEquals("Email is already registered", ex.getMessage());
    }

    @Test
    @DisplayName("signup should throw DataAccessFailureException when save encounters generic DataAccessException")
    void signupThrowsDataAccessFailureOnUserSaveFailure() {
        saveUserThrowsDataAccessException = true;

        SignupRequest request = SignupRequest.builder()
                .name("Test User")
                .email("test@example.com")
                .password("password123")
                .build();

        DataAccessFailureException ex = assertThrows(DataAccessFailureException.class, () -> authService.signup(request));
        assertTrue(ex.getMessage().contains("Failed to register user due to database error"));
    }

    @Test
    @DisplayName("login should throw DataAccessFailureException when findByEmail encounters DataAccessException")
    void loginThrowsDataAccessFailureOnDatabaseError() {
        findByEmailThrowsDataAccessException = true;

        LoginRequest request = LoginRequest.builder()
                .email("test@example.com")
                .password("password123")
                .build();

        DataAccessFailureException ex = assertThrows(DataAccessFailureException.class, () -> authService.login(request));
        assertTrue(ex.getMessage().contains("Failed to retrieve user data"));
    }
}
