package com.edumanage.repository;

import com.edumanage.domain.SubmissionStatus;
import com.edumanage.domain.TaskSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskSubmissionRepository extends JpaRepository<TaskSubmission, Long> {

    Optional<TaskSubmission> findByTaskIdAndStudentId(Long taskId, Long studentId);

    @Query("SELECT s FROM TaskSubmission s JOIN FETCH s.task t JOIN FETCH t.batch JOIN FETCH s.student LEFT JOIN FETCH s.gradedBy " +
           "WHERE s.task.id = :taskId ORDER BY s.submittedAt DESC")
    List<TaskSubmission> findByTaskIdWithDetails(@Param("taskId") Long taskId);

    @Query("SELECT s FROM TaskSubmission s JOIN FETCH s.task t JOIN FETCH t.batch LEFT JOIN FETCH s.gradedBy " +
           "WHERE s.student.id = :studentId ORDER BY s.submittedAt DESC")
    List<TaskSubmission> findByStudentIdWithDetails(@Param("studentId") Long studentId);

    @Query("SELECT s FROM TaskSubmission s JOIN FETCH s.task t JOIN FETCH t.batch JOIN FETCH s.student LEFT JOIN FETCH s.gradedBy " +
           "WHERE s.id = :id")
    Optional<TaskSubmission> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT COUNT(s) FROM TaskSubmission s WHERE s.task.batch.trainer.id = :trainerId AND s.status IN ('SUBMITTED', 'LATE')")
    long countPendingGradingByTrainerId(@Param("trainerId") Long trainerId);

    long countByStatus(SubmissionStatus status);

    long countByTaskId(Long taskId);
}
