package com.edumanage.dto;

import com.edumanage.domain.SubmissionStatus;
import com.edumanage.domain.Task;
import com.edumanage.domain.TaskSubmission;
import com.edumanage.domain.TaskType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class TaskDtos {
    private TaskDtos() {
    }

    public record CreateTaskRequest(
            @NotNull(message = "Batch ID is required")
            Long batchId,

            @NotBlank(message = "Task title is required")
            @Size(max = 180)
            String title,

            @NotBlank(message = "Task description is required")
            @Size(max = 2000)
            String description,

            @NotNull(message = "Task type is required")
            TaskType taskType,

            @NotNull(message = "Due date is required")
            LocalDateTime dueDate,

            @NotNull(message = "Max score is required")
            @Min(value = 1, message = "Max score must be at least 1")
            Integer maxScore
    ) {
    }

    public record UpdateTaskRequest(
            @NotBlank(message = "Task title is required")
            @Size(max = 180)
            String title,

            @NotBlank(message = "Task description is required")
            @Size(max = 2000)
            String description,

            @NotNull(message = "Task type is required")
            TaskType taskType,

            @NotNull(message = "Due date is required")
            LocalDateTime dueDate,

            @NotNull(message = "Max score is required")
            @Min(value = 1, message = "Max score must be at least 1")
            Integer maxScore
    ) {
    }

    public record SubmitTaskRequest(
            @NotBlank(message = "Submission text is required")
            @Size(max = 4000)
            String submissionText,

            @Size(max = 500)
            String attachmentUrl
    ) {
    }

    public record GradeSubmissionRequest(
            @NotNull(message = "Score is required")
            @Min(value = 0, message = "Score cannot be negative")
            Integer score,

            @Size(max = 1500)
            String feedback
    ) {
    }

    public record TaskResponse(
            Long id,
            Long batchId,
            String batchName,
            String courseTitle,
            String title,
            String description,
            TaskType taskType,
            LocalDateTime dueDate,
            Integer maxScore,
            String createdByName,
            long submissionCount,
            LocalDateTime createdAt
    ) {
        public static TaskResponse from(Task task, long submissionCount) {
            return new TaskResponse(
                    task.getId(),
                    task.getBatch().getId(),
                    task.getBatch().getName(),
                    task.getBatch().getCourse().getTitle(),
                    task.getTitle(),
                    task.getDescription(),
                    task.getTaskType(),
                    task.getDueDate(),
                    task.getMaxScore(),
                    task.getCreatedBy().getFullName(),
                    submissionCount,
                    task.getCreatedAt()
            );
        }
    }

    public record TaskSubmissionResponse(
            Long id,
            Long taskId,
            String taskTitle,
            Integer taskMaxScore,
            Long batchId,
            String batchName,
            Long studentId,
            String studentName,
            String enrollmentNumber,
            String submissionText,
            String attachmentUrl,
            LocalDateTime submittedAt,
            SubmissionStatus status,
            Integer score,
            String feedback,
            String gradedByName,
            LocalDateTime gradedAt
    ) {
        public static TaskSubmissionResponse from(TaskSubmission sub) {
            return new TaskSubmissionResponse(
                    sub.getId(),
                    sub.getTask().getId(),
                    sub.getTask().getTitle(),
                    sub.getTask().getMaxScore(),
                    sub.getTask().getBatch().getId(),
                    sub.getTask().getBatch().getName(),
                    sub.getStudent().getId(),
                    sub.getStudent().getFullName(),
                    sub.getStudent().getEnrollmentNumber(),
                    sub.getSubmissionText(),
                    sub.getAttachmentUrl(),
                    sub.getSubmittedAt(),
                    sub.getStatus(),
                    sub.getScore(),
                    sub.getFeedback(),
                    sub.getGradedBy() != null ? sub.getGradedBy().getFullName() : null,
                    sub.getGradedAt()
            );
        }
    }

    public record StudentTaskViewResponse(
            TaskResponse task,
            TaskSubmissionResponse mySubmission
    ) {
    }
}
