package com.edumanage.repository;

import com.edumanage.domain.Role;
import com.edumanage.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEnrollmentNumberIgnoreCase(String enrollmentNumber);
    List<User> findByRoleOrderByFullNameAsc(Role role);
    List<User> findByRoleAndActiveTrueOrderByFullNameAsc(Role role);
    long countByRole(Role role);
    long countByRoleAndActiveTrue(Role role);
}
