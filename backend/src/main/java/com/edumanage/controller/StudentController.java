package com.edumanage.controller;

import com.edumanage.domain.Role;
import com.edumanage.dto.AttendanceDtos.AttendanceReportResponse;
import com.edumanage.dto.AttendanceDtos.ReportPeriod;
import com.edumanage.dto.BatchDtos.BatchDetailResponse;
import com.edumanage.dto.BatchDtos.BatchResponse;
import com.edumanage.dto.DashboardDtos.StudentDashboardResponse;
import com.edumanage.dto.TaskDtos.StudentTaskViewResponse;
import com.edumanage.dto.TaskDtos.SubmitTaskRequest;
import com.edumanage.dto.TaskDtos.TaskSubmissionResponse;
import com.edumanage.security.CustomUserDetails;
import com.edumanage.service.AttendanceService;
import com.edumanage.service.BatchService;
import com.edumanage.service.DashboardService;
import com.edumanage.service.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/student")
@Tag(name = "Student Module", description = "Student batches, attendance status, task submissions, and trainer feedback")
public class StudentController {

    private final DashboardService dashboardService;
    private final BatchService batchService;
    private final AttendanceService attendanceService;
    private final TaskService taskService;

    public StudentController(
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
    @Operation(summary = "Get student dashboard overview")
    public ResponseEntity<StudentDashboardResponse> dashboard(@AuthenticationPrincipal CustomUserDetails student) {
        return ResponseEntity.ok(dashboardService.getStudentDashboard(student.getId()));
    }

    @GetMapping("/batches")
    @Operation(summary = "List batches the student is enrolled in")
    public ResponseEntity<List<BatchResponse>> myBatches(@AuthenticationPrincipal CustomUserDetails student) {
        return ResponseEntity.ok(batchService.getBatchesForStudent(student.getId()));
    }

    @GetMapping("/batches/{batchId}")
    @Operation(summary = "View enrolled batch schedule, trainer, and roster")
    public ResponseEntity<BatchDetailResponse> batchDetail(
            @AuthenticationPrincipal CustomUserDetails student,
            @PathVariable Long batchId) {
        return ResponseEntity.ok(batchService.getStudentBatchDetail(student.getId(), batchId));
    }

    @GetMapping("/attendance/report")
    @Operation(summary = "View student's personal attendance status and history")
    public ResponseEntity<AttendanceReportResponse> attendanceReport(
            @AuthenticationPrincipal CustomUserDetails student,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) ReportPeriod period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(attendanceService.generateReport(
                Role.STUDENT, student.getId(), batchId, student.getId(), period, referenceDate, startDate, endDate));
    }

    @GetMapping("/tasks")
    @Operation(summary = "View assigned tasks and student's submission/grading status")
    public ResponseEntity<List<StudentTaskViewResponse>> myTasks(@AuthenticationPrincipal CustomUserDetails student) {
        return ResponseEntity.ok(taskService.listStudentTasks(student.getId()));
    }

    @PostMapping("/tasks/{taskId}/submit")
    @Operation(summary = "Submit or update a task submission")
    public ResponseEntity<TaskSubmissionResponse> submitTask(
            @AuthenticationPrincipal CustomUserDetails student,
            @PathVariable Long taskId,
            @Valid @RequestBody SubmitTaskRequest request) {
        return ResponseEntity.ok(taskService.submitTask(student.getId(), taskId, request));
    }
}
