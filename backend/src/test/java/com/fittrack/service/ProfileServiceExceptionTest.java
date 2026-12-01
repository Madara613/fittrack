package com.fittrack.service;

import com.fittrack.dto.ProfileRequest;
import com.fittrack.entity.Profile;
import com.fittrack.entity.User;
import com.fittrack.exception.DataAccessFailureException;
import com.fittrack.repository.ProfileRepository;
import com.fittrack.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.QueryTimeoutException;

import java.lang.reflect.Proxy;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying that ProfileService wraps repository failures into DataAccessFailureException.
 */
class ProfileServiceExceptionTest {

    private ProfileRepository profileRepository;
    private UserRepository userRepository;
    private ProfileService profileService;

    private boolean findUserThrowsDataAccessException = false;
    private boolean findProfileThrowsDataAccessException = false;
    private boolean saveProfileThrowsDataAccessException = false;

    @BeforeEach
    void setUp() {
        findUserThrowsDataAccessException = false;
        findProfileThrowsDataAccessException = false;
        saveProfileThrowsDataAccessException = false;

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

        profileRepository = (ProfileRepository) Proxy.newProxyInstance(
                ProfileRepository.class.getClassLoader(),
                new Class<?>[]{ProfileRepository.class},
                (proxy, method, args) -> {
                    if ("findByUser".equals(method.getName())) {
                        if (findProfileThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database failure reading profile");
                        }
                        User u = (User) args[0];
                        return Optional.of(Profile.builder().id(1L).user(u).height(180.0).weight(75.0).build());
                    }
                    if ("save".equals(method.getName())) {
                        if (saveProfileThrowsDataAccessException) {
                            throw new QueryTimeoutException("Database failure saving profile");
                        }
                        return args[0];
                    }
                    return null;
                }
        );

        profileService = new ProfileService(profileRepository, userRepository);
    }

    @Test
    @DisplayName("getProfile throws DataAccessFailureException when profileRepository.findByUser fails")
    void getProfileThrowsDataAccessFailureOnRead() {
        findProfileThrowsDataAccessException = true;

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> profileService.getProfile("athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to retrieve profile data"));
    }

    @Test
    @DisplayName("updateProfile throws DataAccessFailureException when profileRepository.save fails")
    void updateProfileThrowsDataAccessFailureOnSave() {
        saveProfileThrowsDataAccessException = true;

        ProfileRequest request = ProfileRequest.builder()
                .weight(76.5)
                .build();

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> profileService.updateProfile(request, "athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to update profile data"));
    }

    @Test
    @DisplayName("getProfile throws DataAccessFailureException when userRepository.findByEmail fails")
    void getProfileThrowsDataAccessFailureOnUserLookup() {
        findUserThrowsDataAccessException = true;

        DataAccessFailureException ex = assertThrows(
                DataAccessFailureException.class,
                () -> profileService.getProfile("athlete@example.com")
        );
        assertTrue(ex.getMessage().contains("Failed to retrieve user data"));
    }
}
