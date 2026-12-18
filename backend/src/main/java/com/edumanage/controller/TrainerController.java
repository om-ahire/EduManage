package com.edumanage.controller;

import com.edumanage.domain.Role;
import com.edumanage.dto.AttendanceDtos.AttendanceRecordResponse;
import com.edumanage.dto.AttendanceDtos.AttendanceReportResponse;
import com.edumanage.dto.AttendanceDtos.MarkAttendanceRequest;
import com.edumanage.dto.AttendanceDtos.ReportPeriod;
import com.edumanage.dto.BatchDtos.BatchDetailResponse;
import com.edumanage.dto.BatchDtos.BatchResponse;
import com.edumanage.dto.DashboardDtos.TrainerDashboardResponse;
import com.edumanage.dto.TaskDtos.*;
import com.edumanage.security.CustomUserDetails;
import com.edumanage.service.AttendanceService;
import com.edumanage.service.BatchService;
import com.edumanage.service.DashboardService;
import com.edumanage.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/trainer")
@Tag(name = "Trainer Module", description = "Trainer dashboard, assigned batches, attendance marking, and task assignment/grading")
public class TrainerController {

    private final DashboardService dashboardService;
    private final BatchService batchService;
    private final AttendanceService attendanceService;
    private final TaskService taskService;

    public TrainerController(
            DashboardService dashboardService,
            BatchService batchService,
            AttendanceService attendanceService,
            TaskService taskService) {
        this.dashboardService = dashboardService;
        this.batchService = batchService;
        this.attendanceService = attendanceService;
        this.taskService = taskService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get trainer dashboard overview")
    public ResponseEntity<TrainerDashboardResponse> dashboard(@AuthenticationPrincipal CustomUserDetails trainer) {
        return ResponseEntity.ok(dashboardService.getTrainerDashboard(trainer.getId()));
    }

    @GetMapping("/batches")
    @Operation(summary = "List batches assigned to the trainer")
    public ResponseEntity<List<BatchResponse>> myBatches(@AuthenticationPrincipal CustomUserDetails trainer) {
        return ResponseEntity.ok(batchService.getBatchesForTrainer(trainer.getId()));
    }

    @GetMapping("/batches/{batchId}")
    @Operation(summary = "Get assigned batch details and student roster")
    public ResponseEntity<BatchDetailResponse> batchDetail(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @PathVariable Long batchId) {
        return ResponseEntity.ok(batchService.getTrainerBatchDetail(trainer.getId(), batchId));
    }

    @GetMapping("/attendance/session")
    @Operation(summary = "Get existing attendance records for a batch on a session date")
    public ResponseEntity<List<AttendanceRecordResponse>> sessionAttendance(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @RequestParam Long batchId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(attendanceService.getSessionAttendance(batchId, date, trainer.getId(), Role.TRAINER));
    }

    @PostMapping("/attendance/mark")
    @Operation(summary = "Mark or update student attendance for a batch session")
    public ResponseEntity<List<AttendanceRecordResponse>> markAttendance(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @Valid @RequestBody MarkAttendanceRequest request) {
        return ResponseEntity.ok(attendanceService.markAttendance(trainer.getId(), Role.TRAINER, request));
    }

    @GetMapping("/attendance/report")
    @Operation(summary = "Generate attendance report for trainer's assigned batches")
    public ResponseEntity<AttendanceReportResponse> attendanceReport(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) ReportPeriod period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(attendanceService.generateReport(
                Role.TRAINER, trainer.getId(), batchId, studentId, period, referenceDate, startDate, endDate));
    }

    @GetMapping("/tasks")
    @Operation(summary = "List tasks created for trainer's batches")
    public ResponseEntity<List<TaskResponse>> myTasks(@AuthenticationPrincipal CustomUserDetails trainer) {
        return ResponseEntity.ok(taskService.listTrainerTasks(trainer.getId()));
    }

    @PostMapping("/tasks")
    @Operation(summary = "Create and assign a new task to a batch")
    public ResponseEntity<TaskResponse> createTask(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @Valid @RequestBody CreateTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(taskService.createTask(trainer.getId(), request));
    }

    @PutMapping("/tasks/{taskId}")
    @Operation(summary = "Update a task")
    public ResponseEntity<TaskResponse> updateTask(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @PathVariable Long taskId,
            @Valid @RequestBody UpdateTaskRequest request) {
        return ResponseEntity.ok(taskService.updateTask(trainer.getId(), taskId, request));
    }

    @DeleteMapping("/tasks/{taskId}")
    @Operation(summary = "Delete a task")
    public ResponseEntity<Void> deleteTask(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @PathVariable Long taskId) {
        taskService.deleteTask(trainer.getId(), taskId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/tasks/{taskId}/submissions")
    @Operation(summary = "List student submissions for a task")
    public ResponseEntity<List<TaskSubmissionResponse>> taskSubmissions(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.listTaskSubmissions(trainer.getId(), Role.TRAINER, taskId));
    }

    @PatchMapping("/submissions/{submissionId}/grade")
    @Operation(summary = "Grade a student task submission with score and feedback")
    public ResponseEntity<TaskSubmissionResponse> gradeSubmission(
            @AuthenticationPrincipal CustomUserDetails trainer,
            @PathVariable Long submissionId,
            @Valid @RequestBody GradeSubmissionRequest request) {
        return ResponseEntity.ok(taskService.gradeSubmission(trainer.getId(), submissionId, request));
    }
}
