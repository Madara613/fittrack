package com.fittrack.service;

import com.fittrack.dto.WorkoutRequest;
import com.fittrack.entity.User;
import com.fittrack.entity.Workout;
import com.fittrack.exception.DataAccessFailureException;
import com.fittrack.repository.UserRepository;
import com.fittrack.repository.WorkoutRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying that WorkoutService wraps repository failures into DataAccessFailureException.
 */
class WorkoutServiceExceptionTest {

    private WorkoutRepository workoutRepository;
    private UserRepository userRepository;
    private WorkoutService workoutService;

    private boolean findUserThrowsDataAccessException = false;
    private boolean saveWorkoutThrowsDataAccessException = false;
    private boolean findByUserThrowsDataAccessException = false;
    private boolean findByIdThrowsDataAccessException = false;
    private boolean deleteThrowsDataAccessException = false;

    @BeforeEach
    void setUp() {
        findUserThrowsDataAccessException = false;
        saveWorkoutThrowsDataAccessException = false;
        findByUserThrowsDataAccessException = false;
        findByIdThrowsDataAccessException = false;
        deleteThrowsDataAccessException = false;

        userRepository = (UserRepository) Proxy.newProxyInstance(
                UserRepository.class.getClassLoader(),
                new Class<?>[]{UserRepository.class},
                (proxy, method, args) -> {
                    if ("findByEmail".equals(method.getName())) {
                        if (findUserThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database failure reading user");
                        }
                        return Optional.of(User.builder().id(1L).email((String) args[0]).name("Athlete").build());
                    }
                    return null;
                }
        );

        workoutRepository = (WorkoutRepository) Proxy.newProxyInstance(
                WorkoutRepository.class.getClassLoader(),
                new Class<?>[]{WorkoutRepository.class},
                (proxy, method, args) -> {
                    if ("save".equals(method.getName())) {
                        if (saveWorkoutThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database failure saving workout");
                        }
                        Workout w = (Workout) args[0];
                        return Workout.builder().id(10L).user(w.getUser()).type(w.getType()).build();
                    }
                    if ("findByUserOrderByDateDesc".equals(method.getName())) {
                        if (findByUserThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database failure listing workouts");
                        }
                        return java.util.Collections.emptyList();
                    }
                    if ("findById".equals(method.getName())) {
                        if (findByIdThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database failure fetching workout");
                        }
                        User owner = User.builder().id(1L).email("athlete@example.com").build();
                        return Optional.of(Workout.builder().id(10L).user(owner).type("Running").build());
                    }
                    if ("delete".equals(method.getName())) {
                        if (deleteThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database failure deleting workout");
                        }
                        return null;
                    }
                    return null;
                }
        );

        workoutService = new WorkoutService(workoutRepository, userRepository);
    }

    @Test
    @DisplayName("createWorkout throws DataAccessFailureException when saving fails")
    void createWorkoutThrowsDataAccessFailureOnSave() {
        saveWorkoutThrowsDataAccessException = true;

        WorkoutRequest request = WorkoutRequest.builder()
                .type("Running")
                .durationMinutes(30)
                .build();

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> workoutService.createWorkout(request, "athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to save workout"));
    }

    @Test
    @DisplayName("getUserWorkouts throws DataAccessFailureException when repository query fails")
    void getUserWorkoutsThrowsDataAccessFailureOnList() {
        findByUserThrowsDataAccessException = true;

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> workoutService.getUserWorkouts("athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to fetch workouts"));
    }

    @Test
    @DisplayName("getWorkoutById throws DataAccessFailureException when findById fails")
    void getWorkoutByIdThrowsDataAccessFailure() {
        findByIdThrowsDataAccessException = true;

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> workoutService.getWorkoutById(10L, "athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to retrieve workout"));
    }

    @Test
    @DisplayName("updateWorkout throws DataAccessFailureException when saving update fails")
    void updateWorkoutThrowsDataAccessFailureOnSave() {
        saveWorkoutThrowsDataAccessException = true;

        WorkoutRequest request = WorkoutRequest.builder()
                .type("Sprinting")
                .durationMinutes(20)
                .build();

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> workoutService.updateWorkout(10L, request, "athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to update workout"));
    }

    @Test
    @DisplayName("deleteWorkout throws DataAccessFailureException when deletion fails")
    void deleteWorkoutThrowsDataAccessFailureOnDelete() {
        deleteThrowsDataAccessException = true;

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> workoutService.deleteWorkout(10L, "athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to delete workout"));
    }

    @Test
    @DisplayName("Any operation throws DataAccessFailureException when getUserByEmail fails")
    void operationThrowsDataAccessFailureWhenUserLookupFails() {
        findUserThrowsDataAccessException = true;

        WorkoutRequest request = WorkoutRequest.builder()
                .type("Running")
                .build();

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> workoutService.createWorkout(request, "athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to retrieve user data"));
    }
}
