package com.edumanage.controller;

import com.edumanage.domain.Role;
import com.edumanage.dto.AttendanceDtos.AttendanceRecordResponse;
import com.edumanage.dto.AttendanceDtos.AttendanceReportResponse;
import com.edumanage.dto.AttendanceDtos.MarkAttendanceRequest;
import com.edumanage.dto.AttendanceDtos.ReportPeriod;
import com.edumanage.dto.BatchDtos.*;
import com.edumanage.dto.CourseDtos.CourseRequest;
import com.edumanage.dto.CourseDtos.CourseResponse;
import com.edumanage.dto.DashboardDtos.AdminDashboardResponse;
import com.edumanage.dto.TaskDtos.TaskResponse;
import com.edumanage.dto.TaskDtos.TaskSubmissionResponse;
import com.edumanage.dto.UserDtos.CreateUserRequest;
import com.edumanage.dto.UserDtos.UpdateUserRequest;
import com.edumanage.dto.UserDtos.UserResponse;
import com.edumanage.security.CustomUserDetails;
import com.edumanage.service.*;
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
@RequestMapping("/api/admin")
@Tag(name = "Admin Module", description = "User management, courses, batch allocation, and institution-wide reports")
public class AdminController {

    private final DashboardService dashboardService;
    private final UserService userService;
    private final CourseService courseService;
    private final BatchService batchService;
    private final AttendanceService attendanceService;
    private final TaskService taskService;

    public AdminController(
            DashboardService dashboardService,
            UserService userService,
            CourseService courseService,
            BatchService batchService,
            AttendanceService attendanceService,
            TaskService taskService) {
        this.dashboardService = dashboardService;
        this.userService = userService;
        this.courseService = courseService;
        this.batchService = batchService;
        this.attendanceService = attendanceService;
        this.taskService = taskService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get admin dashboard metrics and recent batches")
    public ResponseEntity<AdminDashboardResponse> dashboard() {
        return ResponseEntity.ok(dashboardService.getAdminDashboard());
    }

    // --- User Management ---

    @GetMapping("/users")
    @Operation(summary = "List users optionally filtered by role")
    public ResponseEntity<List<UserResponse>> listUsers(@RequestParam(required = false) Role role) {
        return ResponseEntity.ok(userService.listUsers(role));
    }

    @PostMapping("/users")
    @Operation(summary = "Create a new trainer, student, or admin user")
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @PutMapping("/users/{id}")
    @Operation(summary = "Update user profile or active status")
    public ResponseEntity<UserResponse> updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(userService.updateUser(id, request));
    }

    @DeleteMapping("/users/{id}")
    @Operation(summary = "Delete a user record")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, @AuthenticationPrincipal CustomUserDetails currentAdmin) {
        userService.deleteUser(id, currentAdmin.getId());
        return ResponseEntity.noContent().build();
    }

    // --- Course Management ---

    @GetMapping("/courses")
    @Operation(summary = "List all courses")
    public ResponseEntity<List<CourseResponse>> listCourses() {
        return ResponseEntity.ok(courseService.listCourses());
    }

    @PostMapping("/courses")
    @Operation(summary = "Create a course")
    public ResponseEntity<CourseResponse> createCourse(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(courseService.createCourse(request));
    }

    @PutMapping("/courses/{id}")
    @Operation(summary = "Update a course")
    public ResponseEntity<CourseResponse> updateCourse(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return ResponseEntity.ok(courseService.updateCourse(id, request));
    }

    @DeleteMapping("/courses/{id}")
    @Operation(summary = "Delete a course")
    public ResponseEntity<Void> deleteCourse(@PathVariable Long id) {
        courseService.deleteCourse(id);
        return ResponseEntity.noContent().build();
    }

    // --- Batch & Allocation Management ---

    @GetMapping("/batches")
    @Operation(summary = "List all batches")
    public ResponseEntity<List<BatchResponse>> listBatches() {
        return ResponseEntity.ok(batchService.listAllBatches());
    }

    @GetMapping("/batches/{id}")
    @Operation(summary = "Get batch details including student roster")
    public ResponseEntity<BatchDetailResponse> getBatchDetail(@PathVariable Long id) {
        return ResponseEntity.ok(batchService.getBatchDetail(id));
    }

    @PostMapping("/batches")
    @Operation(summary = "Create a batch and assign a trainer")
    public ResponseEntity<BatchResponse> createBatch(@Valid @RequestBody BatchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(batchService.createBatch(request));
    }

    @PutMapping("/batches/{id}")
    @Operation(summary = "Update batch schedule, capacity, or trainer")
    public ResponseEntity<BatchResponse> updateBatch(@PathVariable Long id, @Valid @RequestBody BatchRequest request) {
        return ResponseEntity.ok(batchService.updateBatch(id, request));
    }

    @DeleteMapping("/batches/{id}")
    @Operation(summary = "Delete a batch")
    public ResponseEntity<Void> deleteBatch(@PathVariable Long id) {
        batchService.deleteBatch(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/batches/{batchId}/enrollments")
    @Operation(summary = "Allocate a student to a batch")
    public ResponseEntity<EnrollmentResponse> allocateStudent(
            @PathVariable Long batchId,
            @Valid @RequestBody AllocateStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(batchService.allocateStudent(batchId, request.studentId()));
    }

    @PatchMapping("/batches/{batchId}/enrollments/{studentId}")
    @Operation(summary = "Update student enrollment status in a batch")
    public ResponseEntity<EnrollmentResponse> updateEnrollmentStatus(
            @PathVariable Long batchId,
            @PathVariable Long studentId,
            @Valid @RequestBody UpdateEnrollmentStatusRequest request) {
        return ResponseEntity.ok(batchService.updateEnrollmentStatus(batchId, studentId, request.status()));
    }

    @DeleteMapping("/batches/{batchId}/enrollments/{studentId}")
    @Operation(summary = "Remove a student from a batch")
    public ResponseEntity<Void> removeStudent(@PathVariable Long batchId, @PathVariable Long studentId) {
        batchService.removeStudentFromBatch(batchId, studentId);
        return ResponseEntity.noContent().build();
    }

    // --- Reports & Oversight ---

    @PostMapping("/attendance/mark")
    @Operation(summary = "Mark or update attendance for a batch session")
    public ResponseEntity<List<AttendanceRecordResponse>> markAttendance(
            @AuthenticationPrincipal CustomUserDetails admin,
            @Valid @RequestBody MarkAttendanceRequest request) {
        return ResponseEntity.ok(attendanceService.markAttendance(admin.getId(), Role.ADMIN, request));
    }

    @GetMapping("/attendance/report")
    @Operation(summary = "Generate institution-wide attendance report (weekly, monthly, session, or custom)")
    public ResponseEntity<AttendanceReportResponse> attendanceReport(
            @AuthenticationPrincipal CustomUserDetails admin,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) ReportPeriod period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate referenceDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(attendanceService.generateReport(
                Role.ADMIN, admin.getId(), batchId, studentId, period, referenceDate, startDate, endDate));
    }

    @GetMapping("/tasks")
    @Operation(summary = "List all tasks across all batches")
    public ResponseEntity<List<TaskResponse>> listAllTasks() {
        return ResponseEntity.ok(taskService.listAllTasks());
    }

    @GetMapping("/tasks/{taskId}/submissions")
    @Operation(summary = "View all submissions for a task")
    public ResponseEntity<List<TaskSubmissionResponse>> listTaskSubmissions(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long taskId) {
        return ResponseEntity.ok(taskService.listTaskSubmissions(admin.getId(), Role.ADMIN, taskId));
    }
}
