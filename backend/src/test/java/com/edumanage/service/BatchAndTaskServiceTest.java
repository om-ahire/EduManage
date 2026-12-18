package com.edumanage.service;

import com.edumanage.domain.*;
import com.edumanage.dto.TaskDtos.CreateTaskRequest;
import com.edumanage.dto.TaskDtos.GradeSubmissionRequest;
import com.edumanage.dto.TaskDtos.SubmitTaskRequest;
import com.edumanage.dto.TaskDtos.TaskSubmissionResponse;
import com.edumanage.exception.ApiException;
import com.edumanage.repository.BatchEnrollmentRepository;
import com.edumanage.repository.BatchRepository;
import com.edumanage.repository.TaskRepository;
import com.edumanage.repository.TaskSubmissionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BatchAndTaskServiceTest {

    @Mock
    private BatchRepository batchRepository;
    @Mock
    private BatchEnrollmentRepository enrollmentRepository;
    @Mock
    private CourseService courseService;
    @Mock
    private UserService userService;

    @InjectMocks
    private BatchService batchService;

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private TaskSubmissionRepository submissionRepository;
    @Mock
    private BatchService mockedBatchService;

    @InjectMocks
    private TaskService taskService;

    @Test
    void allocateStudentRejectsWhenBatchIsAtCapacity() {
        Batch batch = new Batch();
        batch.setId(10L);
        batch.setMaxCapacity(1);

        User student = new User();
        student.setId(20L);
        student.setRole(Role.STUDENT);
        student.setActive(true);

        when(batchRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(batch));
        when(userService.findEntity(20L)).thenReturn(student);
        when(enrollmentRepository.findByBatchIdAndStudentId(10L, 20L)).thenReturn(Optional.empty());
        when(enrollmentRepository.countByBatchIdAndStatus(10L, EnrollmentStatus.ACTIVE)).thenReturn(1L);

        ApiException ex = assertThrows(ApiException.class, () -> batchService.allocateStudent(10L, 20L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void createTaskRejectsUnassignedTrainer() {
        User otherTrainer = new User();
        otherTrainer.setId(99L);

        Batch batch = new Batch();
        batch.setId(1L);
        batch.setTrainer(otherTrainer);

        when(mockedBatchService.findEntityWithDetails(1L)).thenReturn(batch);

        CreateTaskRequest req = new CreateTaskRequest(
                1L, "Test", "Desc", TaskType.ASSIGNMENT, LocalDateTime.now().plusDays(2), 100);

        ApiException ex = assertThrows(ApiException.class, () -> taskService.createTask(55L, req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatus());
    }

    @Test
    void gradeSubmissionRejectsScoreAboveMaxScore() {
        User trainer = new User();
        trainer.setId(5L);

        Batch batch = new Batch();
        batch.setId(1L);
        batch.setTrainer(trainer);

        Task task = new Task();
        task.setId(3L);
        task.setBatch(batch);
        task.setMaxScore(50);

        TaskSubmission sub = new TaskSubmission();
        sub.setId(8L);
        sub.setTask(task);

        when(submissionRepository.findByIdWithDetails(8L)).thenReturn(Optional.of(sub));

        ApiException ex = assertThrows(ApiException.class,
                () -> taskService.gradeSubmission(5L, 8L, new GradeSubmissionRequest(60, "Too high")));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void submitTaskMarksLateWhenPastDueDate() {
        Course course = new Course();
        course.setTitle("Java");
        User trainer = new User();
        trainer.setId(2L);
        trainer.setFullName("Trainer");

        Batch batch = new Batch();
        batch.setId(1L);
        batch.setName("B1");
        batch.setCourse(course);
        batch.setTrainer(trainer);

        Task task = new Task();
        task.setId(7L);
        task.setBatch(batch);
        task.setTitle("Lab 1");
        task.setMaxScore(100);
        task.setDueDate(LocalDateTime.now().minusHours(2));

        User student = new User();
        student.setId(11L);
        student.setFullName("Student One");
        student.setEnrollmentNumber("STU-1");

        when(taskRepository.findByIdWithDetails(7L)).thenReturn(Optional.of(task));
        when(enrollmentRepository.existsByBatchIdAndStudentIdAndStatus(1L, 11L, EnrollmentStatus.ACTIVE))
                .thenReturn(true);
        when(userService.findEntity(11L)).thenReturn(student);
        when(submissionRepository.findByTaskIdAndStudentId(7L, 11L)).thenReturn(Optional.empty());
        when(submissionRepository.save(any(TaskSubmission.class))).thenAnswer(inv -> {
            TaskSubmission s = inv.getArgument(0);
            s.setId(100L);
            return s;
        });

        TaskSubmissionResponse res = taskService.submitTask(11L, 7L, new SubmitTaskRequest("My solution", null));
        assertEquals(SubmissionStatus.LATE, res.status());
    }
}
