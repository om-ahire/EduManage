package com.edumanage.controller;

import com.edumanage.dto.AuthDtos.AuthResponse;
import com.edumanage.dto.AuthDtos.AuthUser;
import com.edumanage.dto.AuthDtos.LoginRequest;
import com.edumanage.security.CustomUserDetails;
import com.edumanage.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Login and current user profile")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate user and return JWT token")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    @Operation(summary = "Get currently authenticated user profile")
    public ResponseEntity<AuthUser> me(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(authService.getCurrentUser(user.getId()));
    }
}
