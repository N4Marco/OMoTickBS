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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * POST /api/v1/auth/register
     *
     * <p> Đăng ký tài khoản người dùng mới.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterResponse>> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse result = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(result));
    }

    /**
     * POST /api/v1/auth/login
     *
     * <p> Đăng nhập và nhận token.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        AuthTokenResponse result = authService.login(request, response);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * POST /api/v1/auth/refresh
     *
     * <p> Refresh token, tự động được gửi qua HttpOnly cookie.
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refresh(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        AuthTokenResponse result = authService.refresh(request, response);
        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * POST /api/v1/auth/logout
     *
     * <p> Đăng xuất (yêu cầu Bearer token hợp lệ).
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Claims claims = null;
        if (auth != null && auth.getCredentials() instanceof Claims validClaims) {
            claims = validClaims;
        }
        authService.logout(claims, response);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
