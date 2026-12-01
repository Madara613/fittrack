package com.fittrack.controller;

import com.fittrack.dto.ProgressLogRequest;
import com.fittrack.dto.ProgressLogResponse;
import com.fittrack.exception.UnauthorizedException;
import com.fittrack.service.ProgressService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller exposing RESTful endpoints for recording and retrieving historical body weight progress check-ins.
 */
@RestController
@RequestMapping("/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService progressService;

    /**
     * Records a new body weight progress check-in for the authenticated user.
     *
     * @param request        progress log payload containing weight and optional date
     * @param authentication current security authentication token
     * @return 201 Created with persisted {@link ProgressLogResponse}
     */
    @PostMapping
    public ResponseEntity<ProgressLogResponse> createProgressLog(
            @RequestBody ProgressLogRequest request,
            Authentication authentication
    ) {
        String email = getAuthenticatedEmail(authentication);
        ProgressLogResponse response = progressService.createProgressLog(request, email);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Lists all body weight progress check-ins logged by the authenticated user in chronological order.
     *
     * @param authentication current security authentication token
     * @return 200 OK with list of {@link ProgressLogResponse} ordered by date
     */
    @GetMapping
    public ResponseEntity<List<ProgressLogResponse>> listProgressLogs(Authentication authentication) {
        String email = getAuthenticatedEmail(authentication);
        List<ProgressLogResponse> logs = progressService.getProgressLogs(email);
        return ResponseEntity.ok(logs);
    }

    /**
     * Extracts and validates the authenticated user's email address from the security context.
     *
     * @param authentication current security authentication token
     * @return the verified email address
     * @throws UnauthorizedException if authentication is missing or principal name is null
     */
    private String getAuthenticatedEmail(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication.getName() == null) {
            throw new UnauthorizedException("User is not authenticated");
        }
        return authentication.getName();
    }
}
