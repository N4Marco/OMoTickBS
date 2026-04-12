package com.n4marco.omotickbsserver.auth.controller;

import com.n4marco.omotickbsserver.auth.dto.*;
import com.n4marco.omotickbsserver.auth.service.AuthService;
import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /** POST /api/v1/auth/register */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(
            @Valid @RequestBody RegisterRequest request) {
        RegisterResponse result = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /** POST /api/v1/auth/login */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response) {
        AuthTokenResponse result = authService.login(request, response);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /** POST /api/v1/auth/refresh — refresh token sent automatically via HttpOnly cookie */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refresh(
            HttpServletRequest request,
            HttpServletResponse response) {
        AuthTokenResponse result = authService.refresh(request, response);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /** POST /api/v1/auth/logout — requires valid Bearer token */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest request,
            HttpServletResponse response) {
        // Claims were stored as credentials by JwtAuthFilter
        Claims claims = (Claims) SecurityContextHolder.getContext()
                .getAuthentication()
                .getCredentials();
        authService.logout(claims, request, response);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
