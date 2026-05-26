package com.n4marco.omotickbsserver.user.controller;

import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.dto.UpdateProfileRequest;
import com.n4marco.omotickbsserver.user.dto.UserProfileResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Validated
public class UserController {

    private final UserService userService;

    /**
     * GET /api/v1/users/profile
     */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(
            @AuthenticationPrincipal User currentUser
    ) {
        UserProfileResponse profile = userService.getUserProfile(currentUser);
        return ResponseEntity.ok(ApiResponse.success(profile));
    }

    /**
     * PATCH /api/v1/users/profile
     *
     * <p>Cap nhat thong tin profile va avatar trong cung mot request multipart.
     */
    @PatchMapping(value = "/profile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
            @Valid @RequestBody UpdateProfileRequest updateProfileRequest,
            @RequestParam(value = "avatar", required = false) MultipartFile avatar,
            @AuthenticationPrincipal User currentUser
    ) {
        UserProfileResponse profile = userService.updateProfile(
                currentUser,
                updateProfileRequest,
                avatar
        );
        return ResponseEntity.ok(ApiResponse.success(profile));
    }
}
