package com.edumanage.dto;

import com.edumanage.domain.Course;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class CourseDtos {
    private CourseDtos() {
    }

    public record CourseRequest(
            @NotBlank(message = "Course code is required")
            @Size(max = 30)
            String code,

            @NotBlank(message = "Course title is required")
            @Size(max = 150)
            String title,

            @Size(max = 1000)
            String description,

            @NotNull(message = "Duration weeks is required")
            @Min(value = 1, message = "Duration must be at least 1 week")
            Integer durationWeeks,

            Boolean active
    ) {
    }

    public record CourseResponse(
            Long id,
            String code,
            String title,
            String description,
            Integer durationWeeks,
            boolean active,
            LocalDateTime createdAt
    ) {
        public static CourseResponse from(Course course) {
            return new CourseResponse(
                    course.getId(),
                    course.getCode(),
                    course.getTitle(),
                    course.getDescription(),
                    course.getDurationWeeks(),
                    course.isActive(),
                    course.getCreatedAt()
            );
        }
    }
}
