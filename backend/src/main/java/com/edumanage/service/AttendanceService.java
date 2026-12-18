package com.edumanage.service;

import com.edumanage.domain.*;
import com.edumanage.dto.AttendanceDtos.*;
import com.edumanage.exception.ApiException;
import com.edumanage.repository.AttendanceRecordRepository;
import com.edumanage.repository.BatchEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AttendanceService {

    private final AttendanceRecordRepository attendanceRepository;
    private final BatchEnrollmentRepository enrollmentRepository;
    private final BatchService batchService;
    private final UserService userService;

    public AttendanceService(
            AttendanceRecordRepository attendanceRepository,
            BatchEnrollmentRepository enrollmentRepository,
            BatchService batchService,
            UserService userService) {
        this.attendanceRepository = attendanceRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.batchService = batchService;
        this.userService = userService;
    }

    @Transactional
    public List<AttendanceRecordResponse> markAttendance(Long actorId, Role actorRole, MarkAttendanceRequest request) {
        Batch batch = batchService.findEntityWithDetails(request.batchId());
        if (actorRole == Role.TRAINER && !batch.getTrainer().getId().equals(actorId)) {
            throw ApiException.forbidden("You can only mark attendance for batches assigned to you");
        }
        User markedBy = userService.findEntity(actorId);

        Set<Long> enrolledStudentIds = enrollmentRepository
                .findByBatchIdAndStatusWithStudent(batch.getId(), EnrollmentStatus.ACTIVE)
                .stream()
                .map(e -> e.getStudent().getId())
                .collect(Collectors.toSet());

        List<AttendanceRecord> saved = new ArrayList<>();
        for (AttendanceEntryRequest entry : request.entries()) {
            if (!enrolledStudentIds.contains(entry.studentId())) {
                throw ApiException.badRequest("Student " + entry.studentId() + " is not actively enrolled in batch " + batch.getName());
            }
            User student = userService.findEntity(entry.studentId());
            AttendanceRecord record = attendanceRepository
                    .findByBatchIdAndStudentIdAndSessionDate(batch.getId(), student.getId(), request.sessionDate())
                    .orElseGet(AttendanceRecord::new);

            record.setBatch(batch);
            record.setStudent(student);
            record.setMarkedBy(markedBy);
            record.setSessionDate(request.sessionDate());
            record.setStatus(entry.status());
            record.setRemarks(entry.remarks() != null && !entry.remarks().isBlank() ? entry.remarks().trim() : null);

            saved.add(attendanceRepository.save(record));
        }

        return saved.stream().map(AttendanceRecordResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> getSessionAttendance(Long batchId, LocalDate sessionDate, Long actorId, Role actorRole) {
        Batch batch = batchService.findEntityWithDetails(batchId);
        if (actorRole == Role.TRAINER && !batch.getTrainer().getId().equals(actorId)) {
            throw ApiException.forbidden("You are not assigned to this batch");
        }
        return attendanceRepository.findByBatchIdAndSessionDateWithDetails(batchId, sessionDate).stream()
                .map(AttendanceRecordResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AttendanceReportResponse generateReport(
            Role actorRole,
            Long actorId,
            Long batchId,
            Long studentId,
            ReportPeriod period,
            LocalDate referenceDate,
            LocalDate startDate,
            LocalDate endDate) {

        DateWindow window = resolveDateWindow(period, referenceDate, startDate, endDate);

        List<AttendanceRecord> records;
        if (actorRole == Role.ADMIN) {
            records = attendanceRepository.findForReport(batchId, studentId, window.start(), window.end());
        } else if (actorRole == Role.TRAINER) {
            if (batchId != null) {
                Batch batch = batchService.findEntityWithDetails(batchId);
                if (!batch.getTrainer().getId().equals(actorId)) {
                    throw ApiException.forbidden("You are not assigned to this batch");
                }
            }
            records = attendanceRepository.findForTrainerReport(actorId, batchId, studentId, window.start(), window.end());
        } else {
            records = attendanceRepository.findForReport(batchId, actorId, window.start(), window.end());
        }

        return buildReport(window.start(), window.end(), records);
    }

    public double calculateAttendancePercentage(Collection<AttendanceRecord> records) {
        if (records.isEmpty()) return 0.0;
        long attended = records.stream()
                .filter(r -> r.getStatus() == AttendanceStatus.PRESENT || r.getStatus() == AttendanceStatus.LATE)
                .count();
        return roundTwoDecimals((attended * 100.0) / records.size());
    }

    private AttendanceReportResponse buildReport(LocalDate startDate, LocalDate endDate, List<AttendanceRecord> records) {
        long present = countByStatus(records, AttendanceStatus.PRESENT);
        long late = countByStatus(records, AttendanceStatus.LATE);
        long absent = countByStatus(records, AttendanceStatus.ABSENT);
        long excused = countByStatus(records, AttendanceStatus.EXCUSED);
        double overallPct = calculateAttendancePercentage(records);

        Map<Long, List<AttendanceRecord>> byStudent = records.stream()
                .collect(Collectors.groupingBy(r -> r.getStudent().getId(), LinkedHashMap::new, Collectors.toList()));
        List<StudentAttendanceSummary> studentSummaries = byStudent.values().stream()
                .map(list -> {
                    User s = list.get(0).getStudent();
                    return new StudentAttendanceSummary(
                            s.getId(),
                            s.getFullName(),
                            s.getEnrollmentNumber(),
                            list.size(),
                            countByStatus(list, AttendanceStatus.PRESENT),
                            countByStatus(list, AttendanceStatus.LATE),
                            countByStatus(list, AttendanceStatus.ABSENT),
                            countByStatus(list, AttendanceStatus.EXCUSED),
                            calculateAttendancePercentage(list)
                    );
                })
                .sorted(Comparator.comparing(StudentAttendanceSummary::studentName, String.CASE_INSENSITIVE_ORDER))
                .toList();

        record SessionKey(LocalDate date, Long batchId) {
        }
        Map<SessionKey, List<AttendanceRecord>> bySession = records.stream()
                .collect(Collectors.groupingBy(
                        r -> new SessionKey(r.getSessionDate(), r.getBatch().getId()),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
        List<SessionAttendanceSummary> sessionSummaries = bySession.values().stream()
                .map(list -> {
                    AttendanceRecord first = list.get(0);
                    return new SessionAttendanceSummary(
                            first.getSessionDate(),
                            first.getBatch().getId(),
                            first.getBatch().getName(),
                            list.size(),
                            countByStatus(list, AttendanceStatus.PRESENT),
                            countByStatus(list, AttendanceStatus.LATE),
                            countByStatus(list, AttendanceStatus.ABSENT),
                            countByStatus(list, AttendanceStatus.EXCUSED),
                            calculateAttendancePercentage(list)
                    );
                })
                .toList();

        List<AttendanceRecordResponse> recordDtos = records.stream()
                .map(AttendanceRecordResponse::from)
                .toList();

        return new AttendanceReportResponse(
                startDate,
                endDate,
                records.size(),
                present,
                late,
                absent,
                excused,
                overallPct,
                studentSummaries,
                sessionSummaries,
                recordDtos
        );
    }

    private long countByStatus(List<AttendanceRecord> records, AttendanceStatus status) {
        return records.stream().filter(r -> r.getStatus() == status).count();
    }

    private record DateWindow(LocalDate start, LocalDate end) {
    }

    private DateWindow resolveDateWindow(ReportPeriod period, LocalDate referenceDate, LocalDate startDate, LocalDate endDate) {
        if (period == null) {
            if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
                throw ApiException.badRequest("End date cannot be before start date");
            }
            return new DateWindow(startDate, endDate);
        }
        LocalDate ref = referenceDate != null ? referenceDate : LocalDate.now();
        return switch (period) {
            case SESSION -> new DateWindow(ref, ref);
            case WEEKLY -> new DateWindow(
                    ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                    ref.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
            );
            case MONTHLY -> new DateWindow(
                    ref.withDayOfMonth(1),
                    ref.withDayOfMonth(ref.lengthOfMonth())
            );
            case CUSTOM -> {
                if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
                    throw ApiException.badRequest("End date cannot be before start date");
                }
                yield new DateWindow(startDate, endDate);
            }
        };
    }

    private double roundTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
