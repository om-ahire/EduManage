package com.edumanage.dto;

import com.edumanage.domain.Batch;
import com.edumanage.domain.BatchEnrollment;
import com.edumanage.domain.BatchStatus;
import com.edumanage.domain.EnrollmentStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public final class BatchDtos {
    private BatchDtos() {
    }

    public record BatchRequest(
            @NotBlank(message = "Batch name is required")
            @Size(max = 120)
            String name,

            @NotNull(message = "Course ID is required")
            Long courseId,

            @NotNull(message = "Trainer ID is required")
            Long trainerId,

            @NotBlank(message = "Schedule days are required")
            @Size(max = 80)
            String scheduleDays,

            @NotNull(message = "Start time is required")
            LocalTime startTime,

            @NotNull(message = "End time is required")
            LocalTime endTime,

            @NotNull(message = "Start date is required")
            LocalDate startDate,

            @NotNull(message = "End date is required")
            LocalDate endDate,

            @NotNull(message = "Max capacity is required")
            @Min(value = 1, message = "Capacity must be at least 1")
            Integer maxCapacity,

            BatchStatus status
    ) {
    }

    public record AllocateStudentRequest(
            @NotNull(message = "Student ID is required")
            Long studentId
    ) {
    }

    public record UpdateEnrollmentStatusRequest(
            @NotNull(message = "Enrollment status is required")
            EnrollmentStatus status
    ) {
    }

    public record EnrollmentResponse(
            Long enrollmentId,
            Long studentId,
            String studentName,
            String studentEmail,
            String enrollmentNumber,
            EnrollmentStatus status,
            LocalDateTime enrolledAt
    ) {
        public static EnrollmentResponse from(BatchEnrollment e) {
            return new EnrollmentResponse(
                    e.getId(),
                    e.getStudent().getId(),
                    e.getStudent().getFullName(),
                    e.getStudent().getEmail(),
                    e.getStudent().getEnrollmentNumber(),
                    e.getStatus(),
                    e.getEnrolledAt()
            );
        }
    }

    public record BatchResponse(
            Long id,
            String name,
            Long courseId,
            String courseCode,
            String courseTitle,
            Long trainerId,
            String trainerName,
            String trainerEmail,
            String scheduleDays,
            LocalTime startTime,
            LocalTime endTime,
            LocalDate startDate,
            LocalDate endDate,
            Integer maxCapacity,
            long enrolledCount,
            BatchStatus status
    ) {
        public static BatchResponse from(Batch batch, long enrolledCount) {
            return new BatchResponse(
                    batch.getId(),
                    batch.getName(),
                    batch.getCourse().getId(),
                    batch.getCourse().getCode(),
                    batch.getCourse().getTitle(),
                    batch.getTrainer().getId(),
                    batch.getTrainer().getFullName(),
                    batch.getTrainer().getEmail(),
                    batch.getScheduleDays(),
                    batch.getStartTime(),
                    batch.getEndTime(),
                    batch.getStartDate(),
                    batch.getEndDate(),
                    batch.getMaxCapacity(),
                    enrolledCount,
                    batch.getStatus()
            );
        }
    }

    public record BatchDetailResponse(
            BatchResponse batch,
            List<EnrollmentResponse> roster
    ) {
    }
}
