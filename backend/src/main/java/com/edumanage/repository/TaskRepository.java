package com.edumanage.repository;

import com.edumanage.domain.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    @Query("SELECT t FROM Task t JOIN FETCH t.batch b JOIN FETCH b.course JOIN FETCH t.createdBy ORDER BY t.dueDate DESC, t.id DESC")
    List<Task> findAllWithDetails();

    @Query("SELECT t FROM Task t JOIN FETCH t.batch b JOIN FETCH b.course JOIN FETCH t.createdBy WHERE t.id = :id")
    Optional<Task> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT t FROM Task t JOIN FETCH t.batch b JOIN FETCH b.course JOIN FETCH t.createdBy " +
           "WHERE b.trainer.id = :trainerId ORDER BY t.dueDate DESC, t.id DESC")
    List<Task> findByTrainerIdWithDetails(@Param("trainerId") Long trainerId);

    @Query("SELECT t FROM Task t JOIN FETCH t.batch b JOIN FETCH b.course JOIN FETCH t.createdBy " +
           "WHERE b.id = :batchId ORDER BY t.dueDate DESC, t.id DESC")
    List<Task> findByBatchIdWithDetails(@Param("batchId") Long batchId);

    @Query("SELECT t FROM Task t JOIN FETCH t.batch b JOIN FETCH b.course JOIN FETCH t.createdBy " +
           "WHERE b.id IN (SELECT e.batch.id FROM BatchEnrollment e WHERE e.student.id = :studentId AND e.status = com.edumanage.domain.EnrollmentStatus.ACTIVE) " +
           "ORDER BY t.dueDate ASC, t.id DESC")
    List<Task> findForStudentWithDetails(@Param("studentId") Long studentId);
}
