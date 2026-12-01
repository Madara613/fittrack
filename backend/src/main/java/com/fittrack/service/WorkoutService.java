package com.fittrack.service;

import com.fittrack.dto.WorkoutRequest;
import com.fittrack.dto.WorkoutResponse;
import com.fittrack.entity.User;
import com.fittrack.entity.Workout;
import com.fittrack.exception.BadRequestException;
import com.fittrack.exception.DataAccessFailureException;
import com.fittrack.exception.ForbiddenException;
import com.fittrack.exception.ResourceNotFoundException;
import com.fittrack.exception.UnauthorizedException;
import com.fittrack.repository.UserRepository;
import com.fittrack.repository.WorkoutRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service orchestrating CRUD operations and authorization rules for user workout sessions.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final UserRepository userRepository;

    /**
     * Records and persists a new workout entry assigned to the authenticated user.
     *
     * @param request   DTO containing exercise type, sets, reps, duration, and calories
     * @param userEmail email of the authenticated user
     * @return {@link WorkoutResponse} containing persisted workout information
     * @throws BadRequestException if the workout type is null or blank
     * @throws UnauthorizedException if user email is not authenticated
     * @throws ResourceNotFoundException if user entity does not exist
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional
    public WorkoutResponse createWorkout(WorkoutRequest request, String userEmail) {
        User user = getUserByEmail(userEmail);

        if (request.getType() == null || request.getType().trim().isEmpty()) {
            throw new BadRequestException("Workout type is required");
        }

        Workout workout = Workout.builder()
                .user(user)
                .type(request.getType().trim())
                .sets(request.getSets())
                .reps(request.getReps())
                .durationMinutes(request.getDurationMinutes())
                .calories(request.getCalories())
                .date(request.getDate() != null ? request.getDate() : LocalDate.now())
                .build();

        try {
            Workout saved = workoutRepository.save(workout);
            return WorkoutResponse.fromEntity(saved);
        } catch (DataAccessException e) {
            log.error("Database error saving workout for user {}: {}", userEmail, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to save workout due to database error", e);
        }
    }

    /**
     * Lists all workouts logged by the authenticated user in descending chronological order.
     *
     * @param userEmail email of the authenticated user
     * @return List of {@link WorkoutResponse} objects belonging solely to the requesting user
     * @throws UnauthorizedException if user email is not authenticated
     * @throws ResourceNotFoundException if user entity does not exist
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional(readOnly = true)
    public List<WorkoutResponse> getUserWorkouts(String userEmail) {
        User user = getUserByEmail(userEmail);

        try {
            return workoutRepository.findByUserOrderByDateDesc(user)
                    .stream()
                    .map(WorkoutResponse::fromEntity)
                    .collect(Collectors.toList());
        } catch (DataAccessException e) {
            log.error("Database error fetching workouts for user {}: {}", userEmail, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to fetch workouts due to database error", e);
        }
    }

    /**
     * Retrieves a single workout by its unique identifier, verifying resource ownership.
     *
     * @param id        the unique workout ID
     * @param userEmail email of the authenticated user
     * @return {@link WorkoutResponse} of the requested workout
     * @throws ResourceNotFoundException if workout with the given ID cannot be found
     * @throws ForbiddenException        if the workout does not belong to the requesting user
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional(readOnly = true)
    public WorkoutResponse getWorkoutById(Long id, String userEmail) {
        User user = getUserByEmail(userEmail);

        Workout workout;
        try {
            workout = workoutRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Workout not found with id: " + id));
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (DataAccessException e) {
            log.error("Database error fetching workout with id {}: {}", id, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to retrieve workout due to database error", e);
        }

        if (!workout.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not authorized to access this workout");
        }

        return WorkoutResponse.fromEntity(workout);
    }

    /**
     * Updates fields of an existing workout entry, verifying that the current user owns it.
     *
     * @param id        the unique workout ID to update
     * @param request   DTO with optional fields to patch
     * @param userEmail email of the authenticated user
     * @return {@link WorkoutResponse} with updated workout attributes
     * @throws ResourceNotFoundException if workout with the given ID does not exist
     * @throws ForbiddenException        if the workout belongs to another user
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional
    public WorkoutResponse updateWorkout(Long id, WorkoutRequest request, String userEmail) {
        User user = getUserByEmail(userEmail);

        Workout workout;
        try {
            workout = workoutRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Workout not found with id: " + id));
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (DataAccessException e) {
            log.error("Database error fetching workout for update with id {}: {}", id, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to retrieve workout for update due to database error", e);
        }

        if (!workout.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not authorized to modify this workout");
        }

        if (request.getType() != null && !request.getType().trim().isEmpty()) {
            workout.setType(request.getType().trim());
        }
        if (request.getSets() != null) {
            workout.setSets(request.getSets());
        }
        if (request.getReps() != null) {
            workout.setReps(request.getReps());
        }
        if (request.getDurationMinutes() != null) {
            workout.setDurationMinutes(request.getDurationMinutes());
        }
        if (request.getCalories() != null) {
            workout.setCalories(request.getCalories());
        }
        if (request.getDate() != null) {
            workout.setDate(request.getDate());
        }

        try {
            Workout updated = workoutRepository.save(workout);
            return WorkoutResponse.fromEntity(updated);
        } catch (DataAccessException e) {
            log.error("Database error saving updated workout with id {}: {}", id, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to update workout due to database error", e);
        }
    }

    /**
     * Deletes a workout entry after verifying ownership.
     *
     * @param id        the unique workout ID to delete
     * @param userEmail email of the authenticated user
     * @throws ResourceNotFoundException if workout with the given ID does not exist
     * @throws ForbiddenException        if the workout belongs to another user
     * @throws DataAccessFailureException if an underlying database error occurs
     */
    @Transactional
    public void deleteWorkout(Long id, String userEmail) {
        User user = getUserByEmail(userEmail);

        Workout workout;
        try {
            workout = workoutRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Workout not found with id: " + id));
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (DataAccessException e) {
            log.error("Database error fetching workout for deletion with id {}: {}", id, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to retrieve workout for deletion due to database error", e);
        }

        if (!workout.getUser().getId().equals(user.getId())) {
            throw new ForbiddenException("You are not authorized to modify this workout");
        }

        try {
            workoutRepository.delete(workout);
        } catch (DataAccessException e) {
            log.error("Database error deleting workout with id {}: {}", id, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to delete workout due to database error", e);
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
