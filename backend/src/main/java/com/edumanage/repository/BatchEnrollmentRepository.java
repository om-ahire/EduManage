package com.edumanage.repository;

import com.edumanage.domain.BatchEnrollment;
import com.edumanage.domain.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BatchEnrollmentRepository extends JpaRepository<BatchEnrollment, Long> {

    Optional<BatchEnrollment> findByBatchIdAndStudentId(Long batchId, Long studentId);

    boolean existsByBatchIdAndStudentIdAndStatus(Long batchId, Long studentId, EnrollmentStatus status);

    long countByBatchIdAndStatus(Long batchId, EnrollmentStatus status);

    @Query("SELECT e FROM BatchEnrollment e JOIN FETCH e.student WHERE e.batch.id = :batchId ORDER BY e.student.fullName ASC")
    List<BatchEnrollment> findByBatchIdWithStudent(@Param("batchId") Long batchId);

    @Query("SELECT e FROM BatchEnrollment e JOIN FETCH e.student WHERE e.batch.id = :batchId AND e.status = :status ORDER BY e.student.fullName ASC")
    List<BatchEnrollment> findByBatchIdAndStatusWithStudent(@Param("batchId") Long batchId, @Param("status") EnrollmentStatus status);

    @Query("SELECT e FROM BatchEnrollment e JOIN FETCH e.batch b JOIN FETCH b.course JOIN FETCH b.trainer WHERE e.student.id = :studentId ORDER BY b.startDate DESC")
    List<BatchEnrollment> findByStudentIdWithBatchDetails(@Param("studentId") Long studentId);
}
