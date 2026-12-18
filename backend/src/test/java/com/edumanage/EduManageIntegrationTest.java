package com.edumanage;

import com.edumanage.domain.*;
import com.edumanage.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class EduManageIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String adminToken;

    @BeforeEach
    void setupAdmin() throws Exception {
        User admin = new User();
        admin.setFullName("Test Admin");
        admin.setEmail("admin@test.com");
        admin.setPasswordHash(passwordEncoder.encode("Admin123!"));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);

        adminToken = loginAndGetToken("admin@test.com", "Admin123!");
    }

    @Test
    void fullInstituteWorkflowFromBatchAllocationToGradingAndReports() throws Exception {
        // 1. Unauthenticated request is rejected with 401
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized());

        // 2. Admin creates a Trainer and a Student
        MvcResult trainerRes = mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Prof. Vikram",
                                  "email": "vikram@test.com",
                                  "password": "Password123",
                                  "role": "TRAINER",
                                  "specialization": "Spring Boot"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long trainerId = readId(trainerRes);

        MvcResult studentRes = mockMvc.perform(post("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Maya Rao",
                                  "email": "maya@test.com",
                                  "password": "Password123",
                                  "role": "STUDENT",
                                  "enrollmentNumber": "STU-900"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long studentId = readId(studentRes);

        // 3. Admin creates Course & Batch and allocates Student
        MvcResult courseRes = mockMvc.perform(post("/api/admin/courses")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "SB-101",
                                  "title": "Spring Boot Mastery",
                                  "description": "Backend engineering",
                                  "durationWeeks": 10
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        long courseId = readId(courseRes);

        MvcResult batchRes = mockMvc.perform(post("/api/admin/batches")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "SB-Batch-A",
                                  "courseId": %d,
                                  "trainerId": %d,
                                  "scheduleDays": "Mon, Wed, Fri",
                                  "startTime": "10:00:00",
                                  "endTime": "12:00:00",
                                  "startDate": "%s",
                                  "endDate": "%s",
                                  "maxCapacity": 20,
                                  "status": "ACTIVE"
                                }
                                """.formatted(courseId, trainerId, LocalDate.now(), LocalDate.now().plusWeeks(10))))
                .andExpect(status().isCreated())
                .andReturn();
        long batchId = readId(batchRes);

        mockMvc.perform(post("/api/admin/batches/" + batchId + "/enrollments")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\": " + studentId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 4. Trainer logs in, checks RBAC against admin endpoints, marks attendance, creates task
        String trainerToken = loginAndGetToken("vikram@test.com", "Password123");

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + trainerToken))
                .andExpect(status().isForbidden());

        String todayStr = LocalDate.now().toString();
        mockMvc.perform(post("/api/trainer/attendance/mark")
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "batchId": %d,
                                  "sessionDate": "%s",
                                  "entries": [
                                    {
                                      "studentId": %d,
                                      "status": "PRESENT",
                                      "remarks": "Active participation"
                                    }
                                  ]
                                }
                                """.formatted(batchId, todayStr, studentId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PRESENT"));

        mockMvc.perform(get("/api/trainer/attendance/report")
                        .header("Authorization", "Bearer " + trainerToken)
                        .param("batchId", String.valueOf(batchId))
                        .param("period", "WEEKLY")
                        .param("referenceDate", todayStr))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRecords").value(1))
                .andExpect(jsonPath("$.overallAttendancePercentage").value(100.0));

        MvcResult taskRes = mockMvc.perform(post("/api/trainer/tasks")
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "batchId": %d,
                                  "title": "Build REST Controller",
                                  "description": "Implement CRUD endpoints with validation",
                                  "taskType": "ASSIGNMENT",
                                  "dueDate": "%s",
                                  "maxScore": 100
                                }
                                """.formatted(batchId, LocalDateTime.now().plusDays(3).withNano(0))))
                .andExpect(status().isCreated())
                .andReturn();
        long taskId = readId(taskRes);

        // 5. Student logs in, views batch & attendance, submits task
        String studentToken = loginAndGetToken("maya@test.com", "Password123");

        mockMvc.perform(get("/api/student/batches")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("SB-Batch-A"));

        MvcResult subRes = mockMvc.perform(post("/api/student/tasks/" + taskId + "/submit")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "submissionText": "Implemented all REST endpoints and integration tests.",
                                  "attachmentUrl": "https://github.com/maya/sb-crud"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn();
        long submissionId = readId(subRes);

        // 6. Trainer grades submission and Student sees grade + feedback
        mockMvc.perform(patch("/api/trainer/submissions/" + submissionId + "/grade")
                        .header("Authorization", "Bearer " + trainerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "score": 95,
                                  "feedback": "Excellent clean code and test coverage."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("GRADED"))
                .andExpect(jsonPath("$.score").value(95));

        mockMvc.perform(get("/api/student/tasks")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mySubmission.score").value(95))
                .andExpect(jsonPath("$[0].mySubmission.feedback", containsString("Excellent")));
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "password": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }

    private long readId(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("id").asLong();
    }
}
