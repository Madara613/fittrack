package com.fittrack.dto;

import com.fittrack.entity.ProgressLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Data transfer object returning recorded progress log check-in details.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProgressLogResponse {

    /**
     * Unique identifier for the progress log entry.
     */
    private Long id;

    /**
     * ID of the user who logged the progress entry.
     */
    private Long userId;

    /**
     * Weight measurement recorded in kilograms.
     */
    private Double weight;

    /**
     * Date of the progress check-in.
     */
    private LocalDate date;

    /**
     * Maps a {@link ProgressLog} persistent entity to client response DTO.
     *
     * @param log persistent entity
     * @return constructed response DTO
     */
    public static ProgressLogResponse fromEntity(ProgressLog log) {
        if (log == null) return null;
        return ProgressLogResponse.builder()
                .id(log.getId())
                .userId(log.getUser() != null ? log.getUser().getId() : null)
                .weight(log.getWeight())
                .date(log.getDate())
                .build();
    }
}
