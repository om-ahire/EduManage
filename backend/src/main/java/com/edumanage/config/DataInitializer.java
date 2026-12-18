package com.edumanage.config;

import com.edumanage.domain.*;
import com.edumanage.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final BatchRepository batchRepository;
    private final BatchEnrollmentRepository enrollmentRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final TaskRepository taskRepository;
    private final TaskSubmissionRepository submissionRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            UserRepository userRepository,
            CourseRepository courseRepository,
            BatchRepository batchRepository,
            BatchEnrollmentRepository enrollmentRepository,
            AttendanceRecordRepository attendanceRepository,
            TaskRepository taskRepository,
            TaskSubmissionRepository submissionRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.courseRepository = courseRepository;
        this.batchRepository = batchRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.attendanceRepository = attendanceRepository;
        this.taskRepository = taskRepository;
        this.submissionRepository = submissionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User admin = createUser("System Administrator", "admin@edumanage.com", "Admin@123",
                Role.ADMIN, "+91-9800000001", "Institute Operations", null);

        User trainer1 = createUser("Dr. Arjun Mehta", "trainer1@edumanage.com", "Trainer@123",
                Role.TRAINER, "+91-9800000011", "Java, Spring Boot & Microservices", null);
        User trainer2 = createUser("Priya Nair", "trainer2@edumanage.com", "Trainer@123",
                Role.TRAINER, "+91-9800000012", "React, TypeScript & Cloud Architecture", null);

        User student1 = createUser("Aarav Sharma", "student1@edumanage.com", "Student@123",
                Role.STUDENT, "+91-9811100001", null, "STU-101");
        User student2 = createUser("Ananya Verma", "student2@edumanage.com", "Student@123",
                Role.STUDENT, "+91-9811100002", null, "STU-102");
        User student3 = createUser("Rohan Kapoor", "student3@edumanage.com", "Student@123",
                Role.STUDENT, "+91-9811100003", null, "STU-103");
        User student4 = createUser("Sneha Iyer", "student4@edumanage.com", "Student@123",
                Role.STUDENT, "+91-9811100004", null, "STU-104");
        User student5 = createUser("Kabir Das", "student5@edumanage.com", "Student@123",
                Role.STUDENT, "+91-9811100005", null, "STU-105");

        Course javaCourse = createCourse("FSJ-301", "Enterprise Java & Spring Boot",
                "Backend engineering with Spring Boot 3, Hibernate ORM 6, PostgreSQL, and REST APIs.", 16);
        Course reactCourse = createCourse("FER-204", "Modern React & TypeScript",
                "Component architecture, state management, REST integration, and testing.", 12);

        LocalDate today = LocalDate.now();
        Batch javaBatch = createBatch("FSJ-Morning-2026", javaCourse, trainer1,
                "Mon, Wed, Fri", LocalTime.of(9, 30), LocalTime.of(12, 0),
                today.minusWeeks(4), today.plusWeeks(12), 25, BatchStatus.ACTIVE);
        Batch reactBatch = createBatch("FER-Evening-2026", reactCourse, trainer2,
                "Tue, Thu, Sat", LocalTime.of(18, 0), LocalTime.of(20, 30),
                today.minusWeeks(2), today.plusWeeks(10), 20, BatchStatus.ACTIVE);

        for (User s : List.of(student1, student2, student3, student4)) {
            enroll(javaBatch, s);
        }
        for (User s : List.of(student1, student3, student5)) {
            enroll(reactBatch, s);
        }

        // Seed attendance records for recent sessions
        LocalDate s1Date = today.minusDays(6);
        LocalDate s2Date = today.minusDays(4);
        LocalDate s3Date = today.minusDays(2);

        mark(javaBatch, student1, trainer1, s1Date, AttendanceStatus.PRESENT, "On time");
        mark(javaBatch, student2, trainer1, s1Date, AttendanceStatus.PRESENT, null);
        mark(javaBatch, student3, trainer1, s1Date, AttendanceStatus.LATE, "Joined 10 mins late");
        mark(javaBatch, student4, trainer1, s1Date, AttendanceStatus.ABSENT, "Informed leave");

        mark(javaBatch, student1, trainer1, s2Date, AttendanceStatus.PRESENT, null);
        mark(javaBatch, student2, trainer1, s2Date, AttendanceStatus.LATE, null);
        mark(javaBatch, student3, trainer1, s2Date, AttendanceStatus.PRESENT, null);
        mark(javaBatch, student4, trainer1, s2Date, AttendanceStatus.PRESENT, null);

        mark(javaBatch, student1, trainer1, s3Date, AttendanceStatus.PRESENT, null);
        mark(javaBatch, student2, trainer1, s3Date, AttendanceStatus.PRESENT, null);
        mark(javaBatch, student3, trainer1, s3Date, AttendanceStatus.EXCUSED, "Medical appointment");
        mark(javaBatch, student4, trainer1, s3Date, AttendanceStatus.PRESENT, null);

        mark(reactBatch, student1, trainer2, today.minusDays(3), AttendanceStatus.PRESENT, null);
        mark(reactBatch, student3, trainer2, today.minusDays(3), AttendanceStatus.PRESENT, null);
        mark(reactBatch, student5, trainer2, today.minusDays(3), AttendanceStatus.ABSENT, null);

        // Seed tasks and submissions
        Task t1 = createTask(javaBatch, trainer1, "REST API & JPA Entity Modeling",
                "Design normalized Hibernate entities and REST endpoints for a Library domain with Bean Validation.",
                TaskType.ASSIGNMENT, LocalDateTime.now().plusDays(4), 100);
        Task t2 = createTask(javaBatch, trainer1, "Spring Security JWT Capstone",
                "Implement role-based access control using Spring Security 6 and JJWT.",
                TaskType.PROJECT, LocalDateTime.now().plusDays(10), 150);
        Task t3 = createTask(reactBatch, trainer2, "React Hooks & Form Validation Quiz",
                "Complete the state management and custom hooks assessment.",
                TaskType.EXAM, LocalDateTime.now().plusDays(2), 50);

        TaskSubmission sub1 = submit(t1, student1,
                "Implemented Book, Author, and Loan entities with @ManyToOne mappings and DTO validation.",
                "https://github.com/aarav/library-jpa", LocalDateTime.now().minusDays(1), SubmissionStatus.GRADED);
        sub1.setScore(94);
        sub1.setFeedback("Clean entity design and proper fetch strategies. Great work!");
        sub1.setGradedBy(trainer1);
        sub1.setGradedAt(LocalDateTime.now().minusHours(12));
        submissionRepository.save(sub1);

        submit(t1, student2,
                "Completed JPA entities and Swagger documentation for all endpoints.",
                "https://github.com/ananya/edulib-api", LocalDateTime.now().minusHours(5), SubmissionStatus.SUBMITTED);

        submit(t3, student1,
                "Submitted custom useDebounce and form state reducer implementation.",
                null, LocalDateTime.now().minusHours(2), SubmissionStatus.SUBMITTED);

        // Keep admin reference utilized cleanly
        if (admin.getId() == null) {
            throw new IllegalStateException("Admin user failed to persist");
        }
    }

    private User createUser(String name, String email, String rawPass, Role role,
                            String phone, String specialization, String enrollmentNo) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPass));
        u.setRole(role);
        u.setPhone(phone);
        u.setSpecialization(specialization);
        u.setEnrollmentNumber(enrollmentNo);
        u.setActive(true);
        return userRepository.save(u);
    }

    private Course createCourse(String code, String title, String desc, int weeks) {
        Course c = new Course();
        c.setCode(code);
        c.setTitle(title);
        c.setDescription(desc);
        c.setDurationWeeks(weeks);
        c.setActive(true);
        return courseRepository.save(c);
    }

    private Batch createBatch(String name, Course course, User trainer, String days,
                              LocalTime start, LocalTime end, LocalDate startDate, LocalDate endDate,
                              int cap, BatchStatus status) {
        Batch b = new Batch();
        b.setName(name);
        b.setCourse(course);
        b.setTrainer(trainer);
        b.setScheduleDays(days);
        b.setStartTime(start);
        b.setEndTime(end);
        b.setStartDate(startDate);
        b.setEndDate(endDate);
        b.setMaxCapacity(cap);
        b.setStatus(status);
        return batchRepository.save(b);
    }

    private void enroll(Batch batch, User student) {
        BatchEnrollment e = new BatchEnrollment();
        e.setBatch(batch);
        e.setStudent(student);
        e.setStatus(EnrollmentStatus.ACTIVE);
        enrollmentRepository.save(e);
    }

    private void mark(Batch batch, User student, User markedBy, LocalDate date, AttendanceStatus status, String remarks) {
        AttendanceRecord a = new AttendanceRecord();
        a.setBatch(batch);
        a.setStudent(student);
        a.setMarkedBy(markedBy);
        a.setSessionDate(date);
        a.setStatus(status);
        a.setRemarks(remarks);
        attendanceRepository.save(a);
    }

    private Task createTask(Batch batch, User trainer, String title, String desc, TaskType type,
                            LocalDateTime due, int maxScore) {
        Task t = new Task();
        t.setBatch(batch);
        t.setCreatedBy(trainer);
        t.setTitle(title);
        t.setDescription(desc);
        t.setTaskType(type);
        t.setDueDate(due);
        t.setMaxScore(maxScore);
        return taskRepository.save(t);
    }

    private TaskSubmission submit(Task task, User student, String text, String url,
                                  LocalDateTime submittedAt, SubmissionStatus status) {
        TaskSubmission s = new TaskSubmission();
        s.setTask(task);
        s.setStudent(student);
        s.setSubmissionText(text);
        s.setAttachmentUrl(url);
        s.setSubmittedAt(submittedAt);
        s.setStatus(status);
        return submissionRepository.save(s);
    }
}
