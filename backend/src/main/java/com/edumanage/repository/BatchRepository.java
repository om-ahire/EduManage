package com.edumanage.repository;

import com.edumanage.domain.Batch;
import com.edumanage.domain.BatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    boolean existsByNameIgnoreCase(String name);

    @Query("SELECT b FROM Batch b JOIN FETCH b.course JOIN FETCH b.trainer ORDER BY b.startDate DESC, b.id DESC")
    List<Batch> findAllWithDetails();

    @Query("SELECT b FROM Batch b JOIN FETCH b.course JOIN FETCH b.trainer WHERE b.id = :id")
    Optional<Batch> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT b FROM Batch b JOIN FETCH b.course JOIN FETCH b.trainer WHERE b.trainer.id = :trainerId ORDER BY b.startDate DESC, b.id DESC")
    List<Batch> findByTrainerIdWithDetails(@Param("trainerId") Long trainerId);

    long countByStatus(BatchStatus status);
}
