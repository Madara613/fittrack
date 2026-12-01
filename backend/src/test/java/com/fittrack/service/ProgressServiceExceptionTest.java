package com.fittrack.service;

import com.fittrack.dto.ProgressLogRequest;
import com.fittrack.entity.ProgressLog;
import com.fittrack.entity.User;
import com.fittrack.exception.DataAccessFailureException;
import com.fittrack.repository.ProgressLogRepository;
import com.fittrack.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying that ProgressService wraps underlying database failures
 * into meaningful DataAccessFailureException instances with SLF4J logging.
 */
class ProgressServiceExceptionTest {

    private ProgressLogRepository progressLogRepository;
    private UserRepository userRepository;
    private ProgressService progressService;

    private boolean findUserThrowsDataAccessException = false;
    private boolean findByUserOrderByDateAscThrowsDataAccessException = false;
    private boolean saveProgressLogThrowsDataAccessException = false;

    @BeforeEach
    void setUp() {
        findUserThrowsDataAccessException = false;
        findByUserOrderByDateAscThrowsDataAccessException = false;
        saveProgressLogThrowsDataAccessException = false;

        userRepository = (UserRepository) Proxy.newProxyInstance(
                UserRepository.class.getClassLoader(),
                new Class<?>[]{UserRepository.class},
                (proxy, method, args) -> {
                    if ("findByEmail".equals(method.getName())) {
                        if (findUserThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database failure reading user");
                        }
                        return Optional.of(User.builder().id(1L).email((String) args[0]).name("Progress Athlete").build());
                    }
                    return null;
                }
        );

        progressLogRepository = (ProgressLogRepository) Proxy.newProxyInstance(
                ProgressLogRepository.class.getClassLoader(),
                new Class<?>[]{ProgressLogRepository.class},
                (proxy, method, args) -> {
                    if ("findByUserOrderByDateAsc".equals(method.getName())) {
                        if (findByUserOrderByDateAscThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database timeout reading progress logs");
                        }
                        return Collections.emptyList();
                    }
                    if ("save".equals(method.getName())) {
                        if (saveProgressLogThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database timeout saving progress log");
                        }
                        ProgressLog log = (ProgressLog) args[0];
                        log.setId(100L);
                        return log;
                    }
                    return null;
                }
        );

        progressService = new ProgressService(progressLogRepository, userRepository);
    }

    @Test
    @DisplayName("createProgressLog throws DataAccessFailureException when repository.save fails")
    void createProgressLog_ThrowsDataAccessFailureOnSave() {
        saveProgressLogThrowsDataAccessException = true;

        ProgressLogRequest request = ProgressLogRequest.builder()
                .weight(74.5)
                .date(LocalDate.now())
                .build();

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> progressService.createProgressLog(request, "athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to save progress log due to database error"));
    }

    @Test
    @DisplayName("getProgressLogs throws DataAccessFailureException when repository.findByUserOrderByDateAsc fails")
    void getProgressLogs_ThrowsDataAccessFailureOnRead() {
        findByUserOrderByDateAscThrowsDataAccessException = true;

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> progressService.getProgressLogs("athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to retrieve progress logs due to database error"));
    }

    @Test
    @DisplayName("createProgressLog throws DataAccessFailureException when user lookup fails")
    void createProgressLog_ThrowsDataAccessFailureOnUserLookup() {
        findUserThrowsDataAccessException = true;

        ProgressLogRequest request = ProgressLogRequest.builder()
                .weight(74.5)
                .build();

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> progressService.createProgressLog(request, "athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to retrieve user data due to database error"));
    }
}
