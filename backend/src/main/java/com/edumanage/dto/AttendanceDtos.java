package com.edumanage.dto;

import com.edumanage.domain.AttendanceRecord;
import com.edumanage.domain.AttendanceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AttendanceDtos {
    private AttendanceDtos() {
    }

    public enum ReportPeriod {
        SESSION,
        WEEKLY,
        MONTHLY,
        CUSTOM
    }

    public record AttendanceEntryRequest(
            @NotNull(message = "Student ID is required")
            Long studentId,

            @NotNull(message = "Attendance status is required")
            AttendanceStatus status,

            @Size(max = 300)
            String remarks
    ) {
    }

    public record MarkAttendanceRequest(
            @NotNull(message = "Batch ID is required")
            Long batchId,

            @NotNull(message = "Session date is required")
            LocalDate sessionDate,

            @NotEmpty(message = "At least one attendance entry is required")
            @Valid
            List<AttendanceEntryRequest> entries
    ) {
    }

    public record AttendanceRecordResponse(
            Long id,
            Long batchId,
            String batchName,
            Long studentId,
            String studentName,
            String enrollmentNumber,
            LocalDate sessionDate,
            AttendanceStatus status,
            String remarks,
            String markedByName,
            LocalDateTime markedAt
    ) {
        public static AttendanceRecordResponse from(AttendanceRecord record) {
            return new AttendanceRecordResponse(
                    record.getId(),
                    record.getBatch().getId(),
                    record.getBatch().getName(),
                    record.getStudent().getId(),
                    record.getStudent().getFullName(),
                    record.getStudent().getEnrollmentNumber(),
                    record.getSessionDate(),
                    record.getStatus(),
                    record.getRemarks(),
                    record.getMarkedBy().getFullName(),
                    record.getMarkedAt()
            );
        }
    }

    public record StudentAttendanceSummary(
            Long studentId,
            String studentName,
            String enrollmentNumber,
            long totalRecords,
            long presentCount,
            long lateCount,
            long absentCount,
            long excusedCount,
            double attendancePercentage
    ) {
    }

    public record SessionAttendanceSummary(
            LocalDate sessionDate,
            Long batchId,
            String batchName,
            long totalMarked,
            long presentCount,
            long lateCount,
            long absentCount,
            long excusedCount,
            double attendancePercentage
    ) {
    }

    public record AttendanceReportResponse(
            LocalDate startDate,
            LocalDate endDate,
            long totalRecords,
            long presentCount,
            long lateCount,
            long absentCount,
            long excusedCount,
            double overallAttendancePercentage,
            List<StudentAttendanceSummary> studentSummaries,
            List<SessionAttendanceSummary> sessionSummaries,
            List<AttendanceRecordResponse> records
    ) {
    }
}
