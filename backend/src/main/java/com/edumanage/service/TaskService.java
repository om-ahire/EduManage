package com.edumanage.service;

import com.edumanage.domain.*;
import com.edumanage.dto.TaskDtos.*;
import com.edumanage.exception.ApiException;
import com.edumanage.repository.BatchEnrollmentRepository;
import com.edumanage.repository.TaskRepository;
import com.edumanage.repository.TaskSubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final TaskSubmissionRepository submissionRepository;
    private final BatchEnrollmentRepository enrollmentRepository;
    private final BatchService batchService;
    private final UserService userService;

    public TaskService(
            TaskRepository taskRepository,
            TaskSubmissionRepository submissionRepository,
            BatchEnrollmentRepository enrollmentRepository,
            BatchService batchService,
            UserService userService) {
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.batchService = batchService;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listAllTasks() {
        return taskRepository.findAllWithDetails().stream()
                .map(t -> TaskResponse.from(t, submissionRepository.countByTaskId(t.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTrainerTasks(Long trainerId) {
        return taskRepository.findByTrainerIdWithDetails(trainerId).stream()
                .map(t -> TaskResponse.from(t, submissionRepository.countByTaskId(t.getId())))
                .toList();
    }

    @Transactional
    public TaskResponse createTask(Long trainerId, CreateTaskRequest request) {
        Batch batch = batchService.findEntityWithDetails(request.batchId());
        if (!batch.getTrainer().getId().equals(trainerId)) {
            throw ApiException.forbidden("You can only create tasks for batches assigned to you");
        }
        User trainer = userService.findEntity(trainerId);

        Task task = new Task();
        task.setBatch(batch);
        task.setCreatedBy(trainer);
        task.setTitle(request.title().trim());
        task.setDescription(request.description().trim());
        task.setTaskType(request.taskType());
        task.setDueDate(request.dueDate());
        task.setMaxScore(request.maxScore());

        Task saved = taskRepository.save(task);
        return TaskResponse.from(saved, 0);
    }

    @Transactional
    public TaskResponse updateTask(Long trainerId, Long taskId, UpdateTaskRequest request) {
        Task task = findTaskWithDetails(taskId);
        if (!task.getBatch().getTrainer().getId().equals(trainerId)) {
            throw ApiException.forbidden("You can only modify tasks in your assigned batches");
        }
        task.setTitle(request.title().trim());
        task.setDescription(request.description().trim());
        task.setTaskType(request.taskType());
        task.setDueDate(request.dueDate());
        task.setMaxScore(request.maxScore());

        Task saved = taskRepository.save(task);
        return TaskResponse.from(saved, submissionRepository.countByTaskId(saved.getId()));
    }

    @Transactional
    public void deleteTask(Long trainerId, Long taskId) {
        Task task = findTaskWithDetails(taskId);
        if (!task.getBatch().getTrainer().getId().equals(trainerId)) {
            throw ApiException.forbidden("You can only delete tasks in your assigned batches");
        }
        taskRepository.delete(task);
    }

    @Transactional(readOnly = true)
    public List<TaskSubmissionResponse> listTaskSubmissions(Long actorId, Role actorRole, Long taskId) {
        Task task = findTaskWithDetails(taskId);
        if (actorRole == Role.TRAINER && !task.getBatch().getTrainer().getId().equals(actorId)) {
            throw ApiException.forbidden("You can only view submissions for your assigned batches");
        }
        return submissionRepository.findByTaskIdWithDetails(taskId).stream()
                .map(TaskSubmissionResponse::from)
                .toList();
    }

    @Transactional
    public TaskSubmissionResponse gradeSubmission(Long trainerId, Long submissionId, GradeSubmissionRequest request) {
        TaskSubmission submission = submissionRepository.findByIdWithDetails(submissionId)
                .orElseThrow(() -> ApiException.notFound("Submission not found with id: " + submissionId));
        Task task = submission.getTask();
        if (!task.getBatch().getTrainer().getId().equals(trainerId)) {
            throw ApiException.forbidden("You can only grade submissions for your assigned batches");
        }
        if (request.score() > task.getMaxScore()) {
            throw ApiException.badRequest("Score (" + request.score() + ") cannot exceed task max score (" + task.getMaxScore() + ")");
        }

        User trainer = userService.findEntity(trainerId);
        submission.setScore(request.score());
        submission.setFeedback(request.feedback() != null && !request.feedback().isBlank() ? request.feedback().trim() : null);
        submission.setStatus(SubmissionStatus.GRADED);
        submission.setGradedBy(trainer);
        submission.setGradedAt(LocalDateTime.now());

        return TaskSubmissionResponse.from(submissionRepository.save(submission));
    }

    @Transactional(readOnly = true)
    public List<StudentTaskViewResponse> listStudentTasks(Long studentId) {
        List<Task> tasks = taskRepository.findForStudentWithDetails(studentId);
        Map<Long, TaskSubmission> submissionsByTaskId = submissionRepository.findByStudentIdWithDetails(studentId)
                .stream()
                .collect(Collectors.toMap(s -> s.getTask().getId(), Function.identity()));

        return tasks.stream()
                .map(task -> {
                    TaskSubmission sub = submissionsByTaskId.get(task.getId());
                    return new StudentTaskViewResponse(
                            TaskResponse.from(task, submissionRepository.countByTaskId(task.getId())),
                            sub != null ? TaskSubmissionResponse.from(sub) : null
                    );
                })
                .toList();
    }

    @Transactional
    public TaskSubmissionResponse submitTask(Long studentId, Long taskId, SubmitTaskRequest request) {
        Task task = findTaskWithDetails(taskId);
        boolean enrolled = enrollmentRepository.existsByBatchIdAndStudentIdAndStatus(
                task.getBatch().getId(), studentId, EnrollmentStatus.ACTIVE);
        if (!enrolled) {
            throw ApiException.forbidden("You must be actively enrolled in this batch to submit the task");
        }

        User student = userService.findEntity(studentId);
        TaskSubmission submission = submissionRepository.findByTaskIdAndStudentId(taskId, studentId)
                .orElseGet(TaskSubmission::new);

        if (submission.getStatus() == SubmissionStatus.GRADED) {
            throw ApiException.conflict("This task has already been graded and cannot be resubmitted");
        }

        LocalDateTime now = LocalDateTime.now();
        submission.setTask(task);
        submission.setStudent(student);
        submission.setSubmissionText(request.submissionText().trim());
        submission.setAttachmentUrl(request.attachmentUrl() != null && !request.attachmentUrl().isBlank()
                ? request.attachmentUrl().trim()
                : null);
        submission.setSubmittedAt(now);
        submission.setStatus(now.isAfter(task.getDueDate()) ? SubmissionStatus.LATE : SubmissionStatus.SUBMITTED);

        return TaskSubmissionResponse.from(submissionRepository.save(submission));
    }

    private Task findTaskWithDetails(Long taskId) {
        return taskRepository.findByIdWithDetails(taskId)
                .orElseThrow(() -> ApiException.notFound("Task not found with id: " + taskId));
    }
}
