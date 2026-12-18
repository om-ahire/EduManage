package com.edumanage.service;

import com.edumanage.domain.*;
import com.edumanage.dto.BatchDtos.BatchResponse;
import com.edumanage.dto.DashboardDtos.AdminDashboardResponse;
import com.edumanage.dto.DashboardDtos.StudentDashboardResponse;
import com.edumanage.dto.DashboardDtos.TrainerDashboardResponse;
import com.edumanage.dto.TaskDtos.StudentTaskViewResponse;
import com.edumanage.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final BatchRepository batchRepository;
    private final BatchEnrollmentRepository enrollmentRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final TaskRepository taskRepository;
    private final TaskSubmissionRepository submissionRepository;
    private final BatchService batchService;
    private final AttendanceService attendanceService;
    private final TaskService taskService;

    public DashboardService(
            UserRepository userRepository,
            CourseRepository courseRepository,
            BatchRepository batchRepository,
            BatchEnrollmentRepository enrollmentRepository,
            AttendanceRecordRepository attendanceRepository,
            TaskRepository taskRepository,
            TaskSubmissionRepository submissionRepository,
            BatchService batchService,
            AttendanceService attendanceService,
            TaskService taskService) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.batchRepository = batchRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.batchService = batchService;
        this.attendanceService = attendanceService;
        this.taskService = taskService;
    }

    @Transactional(readOnly = true)
    public AdminDashboardResponse getAdminDashboard() {
        List<BatchResponse> batches = batchService.listAllBatches();
        List<AttendanceRecord> allAttendance = attendanceRepository.findAll();
        long pendingGrading = submissionRepository.countByStatus(SubmissionStatus.SUBMITTED)
                + submissionRepository.countByStatus(SubmissionStatus.LATE);

        return new AdminDashboardResponse(
                userRepository.countByRole(Role.TRAINER),
                userRepository.countByRoleAndActiveTrue(Role.TRAINER),
                userRepository.countByRole(Role.STUDENT),
                userRepository.countByRoleAndActiveTrue(Role.STUDENT),
                courseRepository.count(),
                batchRepository.count(),
                batchRepository.countByStatus(BatchStatus.ACTIVE),
                taskRepository.count(),
                submissionRepository.count(),
                pendingGrading,
                attendanceService.calculateAttendancePercentage(allAttendance),
                batches.stream().limit(6).toList()
        );
    }

    @Transactional(readOnly = true)
    public TrainerDashboardResponse getTrainerDashboard(Long trainerId) {
        List<BatchResponse> assignedBatches = batchService.getBatchesForTrainer(trainerId);
        long uniqueStudents = assignedBatches.stream()
                .flatMap(b -> enrollmentRepository.findByBatchIdAndStatusWithStudent(b.id(), EnrollmentStatus.ACTIVE).stream())
                .map(e -> e.getStudent().getId())
                .distinct()
                .count();
        long totalTasks = taskRepository.findByTrainerIdWithDetails(trainerId).size();
        long pendingGrading = submissionRepository.countPendingGradingByTrainerId(trainerId);
        List<AttendanceRecord> trainerAttendance = attendanceRepository
                .findForTrainerReport(trainerId, null, null, null, null);

        return new TrainerDashboardResponse(
                assignedBatches.size(),
                uniqueStudents,
                totalTasks,
                pendingGrading,
                attendanceService.calculateAttendancePercentage(trainerAttendance),
                assignedBatches
        );
    }

    @Transactional(readOnly = true)
    public StudentDashboardResponse getStudentDashboard(Long studentId) {
        List<BatchResponse> enrolledBatches = batchService.getBatchesForStudent(studentId);
        List<StudentTaskViewResponse> tasks = taskService.listStudentTasks(studentId);

        long submittedCount = tasks.stream().filter(t -> t.mySubmission() != null).count();
        long gradedCount = tasks.stream()
                .filter(t -> t.mySubmission() != null && t.mySubmission().status() == SubmissionStatus.GRADED)
                .count();
        long pendingCount = tasks.size() - submittedCount;

        List<AttendanceRecord> myAttendance = attendanceRepository.findForReport(null, studentId, null, null);

        return new StudentDashboardResponse(
                enrolledBatches.size(),
                tasks.size(),
                submittedCount,
                gradedCount,
                pendingCount,
                attendanceService.calculateAttendancePercentage(myAttendance),
                enrolledBatches
        );
    }
}
