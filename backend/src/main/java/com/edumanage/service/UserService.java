package com.edumanage.service;

import com.edumanage.domain.Role;
import com.edumanage.domain.User;
import com.edumanage.dto.UserDtos.CreateUserRequest;
import com.edumanage.dto.UserDtos.UpdateUserRequest;
import com.edumanage.dto.UserDtos.UserResponse;
import com.edumanage.exception.ApiException;
import com.edumanage.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers(Role role) {
        List<User> users = (role != null)
                ? userRepository.findByRoleOrderByFullNameAsc(role)
                : userRepository.findAll().stream()
                        .sorted((a, b) -> a.getFullName().compareToIgnoreCase(b.getFullName()))
                        .toList();
        return users.stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        User user = findEntity(id);
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw ApiException.conflict("Email is already registered: " + normalizedEmail);
        }

        String enrollmentNo = normalizeOptional(request.enrollmentNumber());
        if (request.role() == Role.STUDENT && enrollmentNo == null) {
            enrollmentNo = generateEnrollmentNumber();
        }
        if (enrollmentNo != null && userRepository.existsByEnrollmentNumberIgnoreCase(enrollmentNo)) {
            throw ApiException.conflict("Enrollment number already exists: " + enrollmentNo);
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setPhone(normalizeOptional(request.phone()));
        user.setSpecialization(normalizeOptional(request.specialization()));
        user.setEnrollmentNumber(enrollmentNo);
        user.setActive(true);

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        User user = findEntity(id);

        String normalizedEmail = request.email().trim().toLowerCase();
        if (!user.getEmail().equalsIgnoreCase(normalizedEmail)
                && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw ApiException.conflict("Email is already registered: " + normalizedEmail);
        }

        String enrollmentNo = normalizeOptional(request.enrollmentNumber());
        if (enrollmentNo != null
                && (user.getEnrollmentNumber() == null || !user.getEnrollmentNumber().equalsIgnoreCase(enrollmentNo))
                && userRepository.existsByEnrollmentNumberIgnoreCase(enrollmentNo)) {
            throw ApiException.conflict("Enrollment number already exists: " + enrollmentNo);
        }

        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        user.setPhone(normalizeOptional(request.phone()));
        user.setSpecialization(normalizeOptional(request.specialization()));
        user.setEnrollmentNumber(enrollmentNo);
        if (request.active() != null) {
            user.setActive(request.active());
        }

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id, Long currentAdminId) {
        if (id.equals(currentAdminId)) {
            throw ApiException.badRequest("Administrators cannot delete their own account");
        }
        User user = findEntity(id);
        userRepository.delete(user);
    }

    @Transactional(readOnly = true)
    public User findEntity(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("User not found with id: " + id));
    }

    private String normalizeOptional(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String generateEnrollmentNumber() {
        long nextSeq = userRepository.countByRole(Role.STUDENT) + 101;
        String candidate = "STU-" + nextSeq;
        while (userRepository.existsByEnrollmentNumberIgnoreCase(candidate)) {
            nextSeq++;
            candidate = "STU-" + nextSeq;
        }
        return candidate;
    }
}
