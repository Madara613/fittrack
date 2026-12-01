package com.fittrack.security;

import com.fittrack.exception.DataAccessFailureException;
import com.fittrack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

/**
 * Implementation of Spring Security's {@link UserDetailsService} bridging database user entities
 * with Spring Security authentication framework.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /**
     * Loads a user by their email address for Spring Security authentication.
     *
     * @param email user's email address
     * @return UserDetails representation of user
     * @throws UsernameNotFoundException if user record with the email cannot be found
     * @throws DataAccessFailureException if a database error occurs during retrieval
     */
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        try {
            var user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found with email: " + email));

            return new org.springframework.security.core.userdetails.User(
                    user.getEmail(),
                    user.getPassword(),
                    Collections.emptyList()
            );
        } catch (UsernameNotFoundException e) {
            throw e;
        } catch (DataAccessException e) {
            log.error("Database failure while loading user details for email {}: {}", email, e.getMessage(), e);
            throw new DataAccessFailureException("Failed to load user credentials due to database error", e);
        }
    }
}
