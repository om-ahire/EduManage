package com.edumanage.repository;

import com.edumanage.domain.AttendanceRecord;
import com.edumanage.domain.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {

    Optional<AttendanceRecord> findByBatchIdAndStudentIdAndSessionDate(Long batchId, Long studentId, LocalDate sessionDate);

    @Query("SELECT a FROM AttendanceRecord a JOIN FETCH a.student JOIN FETCH a.batch JOIN FETCH a.markedBy " +
           "WHERE a.batch.id = :batchId AND a.sessionDate = :sessionDate ORDER BY a.student.fullName ASC")
    List<AttendanceRecord> findByBatchIdAndSessionDateWithDetails(@Param("batchId") Long batchId, @Param("sessionDate") LocalDate sessionDate);

    @Query("SELECT a FROM AttendanceRecord a JOIN FETCH a.student JOIN FETCH a.batch b JOIN FETCH b.course JOIN FETCH a.markedBy " +
           "WHERE (:batchId IS NULL OR b.id = :batchId) " +
           "AND (:studentId IS NULL OR a.student.id = :studentId) " +
           "AND (:startDate IS NULL OR a.sessionDate >= :startDate) " +
           "AND (:endDate IS NULL OR a.sessionDate <= :endDate) " +
           "ORDER BY a.sessionDate DESC, b.name ASC, a.student.fullName ASC")
    List<AttendanceRecord> findForReport(@Param("batchId") Long batchId,
                                         @Param("studentId") Long studentId,
                                         @Param("startDate") LocalDate startDate,
                                         @Param("endDate") LocalDate endDate);

    @Query("SELECT a FROM AttendanceRecord a JOIN FETCH a.student JOIN FETCH a.batch b JOIN FETCH b.course JOIN FETCH a.markedBy " +
           "WHERE b.trainer.id = :trainerId " +
           "AND (:batchId IS NULL OR b.id = :batchId) " +
           "AND (:studentId IS NULL OR a.student.id = :studentId) " +
           "AND (:startDate IS NULL OR a.sessionDate >= :startDate) " +
           "AND (:endDate IS NULL OR a.sessionDate <= :endDate) " +
           "ORDER BY a.sessionDate DESC, b.name ASC, a.student.fullName ASC")
    List<AttendanceRecord> findForTrainerReport(@Param("trainerId") Long trainerId,
                                                @Param("batchId") Long batchId,
                                                @Param("studentId") Long studentId,
                                                @Param("startDate") LocalDate startDate,
                                                @Param("endDate") LocalDate endDate);

    long countByStatus(AttendanceStatus status);
}
