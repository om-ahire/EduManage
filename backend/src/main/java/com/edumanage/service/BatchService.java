package com.edumanage.service;

import com.edumanage.domain.*;
import com.edumanage.dto.BatchDtos.*;
import com.edumanage.exception.ApiException;
import com.edumanage.repository.BatchEnrollmentRepository;
import com.edumanage.repository.BatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BatchService {

    private final BatchRepository batchRepository;
    private final BatchEnrollmentRepository enrollmentRepository;
    private final CourseService courseService;
    private final UserService userService;

    public BatchService(
            BatchRepository batchRepository,
            BatchEnrollmentRepository enrollmentRepository,
            CourseService courseService,
            UserService userService) {
        this.batchRepository = batchRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseService = courseService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> listAllBatches() {
        return batchRepository.findAllWithDetails().stream()
                .map(this::toBatchResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BatchDetailResponse getBatchDetail(Long batchId) {
        Batch batch = findEntityWithDetails(batchId);
        return toBatchDetailResponse(batch);
    }

    @Transactional
    public BatchResponse createBatch(BatchRequest request) {
        String name = request.name().trim();
        if (batchRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Batch name already exists: " + name);
        }
        validateSchedule(request);

        Course course = courseService.findEntity(request.courseId());
        User trainer = validateTrainer(request.trainerId());

        Batch batch = new Batch();
        applyRequest(batch, request, name, course, trainer);
        return toBatchResponse(batchRepository.save(batch));
    }

    @Transactional
    public BatchResponse updateBatch(Long batchId, BatchRequest request) {
        Batch batch = findEntityWithDetails(batchId);
        String name = request.name().trim();
        if (!batch.getName().equalsIgnoreCase(name) && batchRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("Batch name already exists: " + name);
        }
        validateSchedule(request);

        long activeCount = enrollmentRepository.countByBatchIdAndStatus(batchId, EnrollmentStatus.ACTIVE);
        if (request.maxCapacity() < activeCount) {
            throw ApiException.badRequest("Max capacity (" + request.maxCapacity()
                    + ") cannot be smaller than currently active students (" + activeCount + ")");
        }

        Course course = courseService.findEntity(request.courseId());
        User trainer = validateTrainer(request.trainerId());
        applyRequest(batch, request, name, course, trainer);
        return toBatchResponse(batchRepository.save(batch));
    }

    @Transactional
    public void deleteBatch(Long batchId) {
        Batch batch = findEntityWithDetails(batchId);
        batchRepository.delete(batch);
    }

    @Transactional
    public EnrollmentResponse allocateStudent(Long batchId, Long studentId) {
        Batch batch = findEntityWithDetails(batchId);
        User student = userService.findEntity(studentId);
        if (student.getRole() != Role.STUDENT) {
            throw ApiException.badRequest("Only users with STUDENT role can be allocated to a batch");
        }
        if (!student.isActive()) {
            throw ApiException.badRequest("Cannot allocate an inactive student to a batch");
        }

        BatchEnrollment existing = enrollmentRepository.findByBatchIdAndStudentId(batchId, studentId).orElse(null);
        if (existing != null) {
            if (existing.getStatus() == EnrollmentStatus.ACTIVE) {
                throw ApiException.conflict("Student is already actively enrolled in this batch");
            }
            ensureCapacityAvailable(batch);
            existing.setStatus(EnrollmentStatus.ACTIVE);
            return EnrollmentResponse.from(enrollmentRepository.save(existing));
        }

        ensureCapacityAvailable(batch);
        BatchEnrollment enrollment = new BatchEnrollment();
        enrollment.setBatch(batch);
        enrollment.setStudent(student);
        enrollment.setStatus(EnrollmentStatus.ACTIVE);
        return EnrollmentResponse.from(enrollmentRepository.save(enrollment));
    }

    @Transactional
    public EnrollmentResponse updateEnrollmentStatus(Long batchId, Long studentId, EnrollmentStatus status) {
        Batch batch = findEntityWithDetails(batchId);
        BatchEnrollment enrollment = enrollmentRepository.findByBatchIdAndStudentId(batchId, studentId)
                .orElseThrow(() -> ApiException.notFound("Student enrollment not found for this batch"));
        if (status == EnrollmentStatus.ACTIVE && enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            ensureCapacityAvailable(batch);
        }
        enrollment.setStatus(status);
        return EnrollmentResponse.from(enrollmentRepository.save(enrollment));
    }

    @Transactional
    public void removeStudentFromBatch(Long batchId, Long studentId) {
        BatchEnrollment enrollment = enrollmentRepository.findByBatchIdAndStudentId(batchId, studentId)
                .orElseThrow(() -> ApiException.notFound("Student enrollment not found for this batch"));
        enrollmentRepository.delete(enrollment);
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getBatchesForTrainer(Long trainerId) {
        return batchRepository.findByTrainerIdWithDetails(trainerId).stream()
                .map(this::toBatchResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BatchDetailResponse getTrainerBatchDetail(Long trainerId, Long batchId) {
        Batch batch = findEntityWithDetails(batchId);
        if (!batch.getTrainer().getId().equals(trainerId)) {
            throw ApiException.forbidden("You are not assigned to this batch");
        }
        return toBatchDetailResponse(batch);
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getBatchesForStudent(Long studentId) {
        return enrollmentRepository.findByStudentIdWithBatchDetails(studentId).stream()
                .filter(e -> e.getStatus() != EnrollmentStatus.DROPPED)
                .map(e -> toBatchResponse(e.getBatch()))
                .toList();
    }

    @Transactional(readOnly = true)
    public BatchDetailResponse getStudentBatchDetail(Long studentId, Long batchId) {
        BatchEnrollment enrollment = enrollmentRepository.findByBatchIdAndStudentId(batchId, studentId)
                .orElseThrow(() -> ApiException.forbidden("You are not enrolled in this batch"));
        if (enrollment.getStatus() == EnrollmentStatus.DROPPED) {
            throw ApiException.forbidden("Your enrollment in this batch is inactive");
        }
        Batch batch = findEntityWithDetails(batchId);
        return toBatchDetailResponse(batch);
    }

    @Transactional(readOnly = true)
    public Batch findEntityWithDetails(Long batchId) {
        return batchRepository.findByIdWithDetails(batchId)
                .orElseThrow(() -> ApiException.notFound("Batch not found with id: " + batchId));
    }

    public BatchResponse toBatchResponse(Batch batch) {
        long enrolled = enrollmentRepository.countByBatchIdAndStatus(batch.getId(), EnrollmentStatus.ACTIVE);
        return BatchResponse.from(batch, enrolled);
    }

    private BatchDetailResponse toBatchDetailResponse(Batch batch) {
        List<EnrollmentResponse> roster = enrollmentRepository.findByBatchIdWithStudent(batch.getId()).stream()
                .map(EnrollmentResponse::from)
                .toList();
        long activeCount = roster.stream().filter(e -> e.status() == EnrollmentStatus.ACTIVE).count();
        return new BatchDetailResponse(BatchResponse.from(batch, activeCount), roster);
    }

    private void ensureCapacityAvailable(Batch batch) {
        long activeCount = enrollmentRepository.countByBatchIdAndStatus(batch.getId(), EnrollmentStatus.ACTIVE);
        if (activeCount >= batch.getMaxCapacity()) {
            throw ApiException.conflict("Batch has reached its maximum capacity of " + batch.getMaxCapacity());
        }
    }

    private User validateTrainer(Long trainerId) {
        User trainer = userService.findEntity(trainerId);
        if (trainer.getRole() != Role.TRAINER) {
            throw ApiException.badRequest("Assigned user must have TRAINER role");
        }
        if (!trainer.isActive()) {
            throw ApiException.badRequest("Assigned trainer is inactive");
        }
        return trainer;
    }

    private void validateSchedule(BatchRequest request) {
        if (!request.endTime().isAfter(request.startTime())) {
            throw ApiException.badRequest("End time must be after start time");
        }
        if (request.endDate().isBefore(request.startDate())) {
            throw ApiException.badRequest("End date cannot be before start date");
        }
    }

    private void applyRequest(Batch batch, BatchRequest request, String name, Course course, User trainer) {
        batch.setName(name);
        batch.setCourse(course);
        batch.setTrainer(trainer);
        batch.setScheduleDays(request.scheduleDays().trim());
        batch.setStartTime(request.startTime());
        batch.setEndTime(request.endTime());
        batch.setStartDate(request.startDate());
        batch.setEndDate(request.endDate());
        batch.setMaxCapacity(request.maxCapacity());
        batch.setStatus(request.status() != null ? request.status() : BatchStatus.ACTIVE);
    }
}
