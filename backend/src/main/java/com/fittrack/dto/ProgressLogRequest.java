package com.fittrack.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Data transfer object encapsulating body weight progress check-in parameters.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProgressLogRequest {

    /**
     * Recorded weight measurement in kilograms.
     */
    private Double weight;

    /**
     * Date of the progress measurement (defaults to today if omitted).
     */
    private LocalDate date;
}
