package com.example.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ActivityDTO {
    private Long id;

    @NotBlank(message = "Activity title is required")
    private String title;

    private String coverImage;
    private String content;
    private String summary;
    private String posterUrl;

    @NotNull(message = "Organizer ID is required")
    private Long organizerId;

    private String activityType;
    private String location;
    private Integer maxParticipants;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private LocalDateTime registrationStart;
    private LocalDateTime registrationEnd;
    private Integer status;
    private String tags;
}
