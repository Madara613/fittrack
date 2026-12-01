package com.fittrack.service;

import com.fittrack.dto.ProgressLogRequest;
import com.fittrack.dto.ProgressLogResponse;
import com.fittrack.entity.ProgressLog;
import com.fittrack.entity.User;
import com.fittrack.exception.BadRequestException;
import com.fittrack.exception.DataAccessFailureException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.exception.UnauthorizedException;
import com.fittrack.repository.ProgressLogRepository;
import com.fittrack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service managing body weight progress logs, chronological retrieval, and data persistence.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProgressService {

    private final ProgressLogRepository progressLogRepository;
    private final UserRepository userRepository;

    /**
     * Records and persists a new weight check-in for the authenticated user.
     *
     * @param request   DTO containing weight and date
     * @param userEmail email of the authenticated user
     * @return constructed {@link ProgressLogResponse}
     * @throws BadRequestException if weight is missing, zero, or negative
     * @throws UnauthorizedException if email is null or unauthenticated
     * @throws ResourceNotFoundException if user entity does not exist
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional
    public ProgressLogResponse createProgressLog(ProgressLogRequest request, String userEmail) {
        User user = getUserByEmail(userEmail);

        if (request == null || request.getWeight() == null) {
            throw new BadRequestException("Weight is required");
        }

        if (request.getWeight() <= 0) {
            throw new BadRequestException("Weight must be greater than zero");
        }

        ProgressLog progressLog = ProgressLog.builder()
                .user(user)
                .weight(request.getWeight())
                .date(request.getDate() != null ? request.getDate() : LocalDate.now())
                .build();

        try {
            ProgressLog saved = progressLogRepository.save(progressLog);
            return ProgressLogResponse.fromEntity(saved);
        } catch (DataAccessException e) {
            log.error("Database error saving progress log for user {}: {}", userEmail, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to save progress log due to database error", e);
        }
    }

    /**
     * Retrieves all weight check-ins for the authenticated user ordered chronologically by date.
     *
     * @param userEmail email of the authenticated user
     * @return list of {@link ProgressLogResponse} ordered by date ascending
     * @throws UnauthorizedException if email is null or unauthenticated
     * @throws ResourceNotFoundException if user entity does not exist
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional(readOnly = true)
    public List<ProgressLogResponse> getProgressLogs(String userEmail) {
        User user = getUserByEmail(userEmail);

        try {
            List<ProgressLog> logs = progressLogRepository.findByUserOrderByDateAsc(user);
            return logs.stream()
                    .map(ProgressLogResponse::fromEntity)
                    .collect(Collectors.toList());
        } catch (DataAccessException e) {
            log.error("Database error retrieving progress logs for user {}: {}", userEmail, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to retrieve progress logs due to database error", e);
        }
    }

    /**
     * Resolves and validates a {@link User} entity by email address.
     *
     * @param email user's email address
     * @return resolved {@link User} entity
     * @throws UnauthorizedException if email is null or empty
     * @throws ResourceNotFoundException if no user matches the given email
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    private User getUserByEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new UnauthorizedException("User is not authenticated");
        }
        try {
            return userRepository.findByEmail(email.toLowerCase().trim())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (DataAccessException e) {
            log.error("Database error resolving user by email {}: {}", email, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to retrieve user data due to database error", e);
        }
    }
}
