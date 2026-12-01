package com.fittrack.service;

import com.fittrack.dto.AuthResponse;
import com.fittrack.dto.LoginRequest;
import com.fittrack.dto.SignupRequest;
import com.fittrack.entity.Profile;
import com.fittrack.entity.User;
import com.fittrack.exception.BadRequestException;
import com.fittrack.exception.DataAccessFailureException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.repository.ProfileRepository;
import com.fittrack.repository.UserRepository;
import com.fittrack.security.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * Service managing user authentication, registration, and JWT token issuance.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;

    /**
     * Registers a new user, automatically initializes their blank fitness profile,
     * and generates an initial JWT token.
     *
     * @param request the registration details including name, email, and raw password
     * @return {@link AuthResponse} containing the issued JWT token and basic user details
     * @throws BadRequestException if the provided email is already registered
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional
    public AuthResponse signup(SignupRequest request) {
        String email = request.getEmail().toLowerCase().trim();

        boolean exists;
        try {
            exists = userRepository.existsByEmail(email);
        } catch (DataAccessException e) {
            log.error("Database error checking email existence for {}: {}", email, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to check email availability due to database error", e);
        }

        if (exists) {
            throw new BadRequestException("Email is already registered");
        }

        User user = User.builder()
                .name(request.getName().trim())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .build();

        try {
            user = userRepository.save(user);

            // Initialize empty profile for newly registered user
            Profile profile = Profile.builder()
                    .user(user)
                    .build();
            profileRepository.save(profile);
        } catch (DataIntegrityViolationException e) {
            log.error("Data integrity violation during user registration for {}: {}", email, e.getMessage());
            throw new BadRequestException("Email is already registered");
        } catch (DataAccessException e) {
            log.error("Database error saving new user {}: {}", email, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to register user due to database error", e);
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", user.getId());
        extraClaims.put("name", user.getName());

        String token = jwtService.generateToken(extraClaims, userDetails);

        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .build();
    }

    /**
     * Authenticates existing user credentials and produces a valid JWT token.
     *
     * @param request the login request containing email and raw password
     * @return {@link AuthResponse} containing the JWT token and user details
     * @throws ResourceNotFoundException if the user cannot be located after authentication
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().toLowerCase().trim();

        // Delegate authentication to Spring Security's AuthenticationManager
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword())
        );

        User user;
        try {
            user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (DataAccessException e) {
            log.error("Database error fetching user for login {}: {}", email, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to retrieve user data due to database error", e);
        }

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        Map<String, Object> extraClaims = new HashMap<>();
        extraClaims.put("userId", user.getId());
        extraClaims.put("name", user.getName());

        String token = jwtService.generateToken(extraClaims, userDetails);

        return AuthResponse.builder()
                .token(token)
                .type("Bearer")
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .build();
    }
}
