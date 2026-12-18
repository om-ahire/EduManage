package com.edumanage.dto;

import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {
    }

    public record AdminDashboardResponse(
            long totalTrainers,
            long activeTrainers,
            long totalStudents,
            long activeStudents,
            long totalCourses,
            long totalBatches,
            long activeBatches,
            long totalTasks,
            long totalSubmissions,
            long pendingGradingCount,
            double overallAttendancePercentage,
            List<BatchDtos.BatchResponse> recentBatches
    ) {
    }

    public record TrainerDashboardResponse(
            long assignedBatchesCount,
            long totalStudentsAcrossBatches,
            long totalTasksCreated,
            long pendingGradingCount,
            double batchAttendancePercentage,
            List<BatchDtos.BatchResponse> assignedBatches
    ) {
    }

    public record StudentDashboardResponse(
            long enrolledBatchesCount,
            long totalAssignedTasks,
            long submittedTasksCount,
            long gradedTasksCount,
            long pendingTasksCount,
            double attendancePercentage,
            List<BatchDtos.BatchResponse> enrolledBatches
    ) {
    }
}
