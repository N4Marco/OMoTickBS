package com.n4marco.omotickbsserver.user.controller;

import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.dto.UserProfileManagerResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.service.ManagerUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/manager/users")
@RequiredArgsConstructor
@Validated
public class ManagerUserController {

    private final ManagerUserService managerUserService;

    /**
     * GET /api/v1/manager/users/profile
     */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfileManagerResponse>> getManagerProfile(
            @AuthenticationPrincipal User currentUser
    ) {
        UserProfileManagerResponse profile = managerUserService.getUserProfile(currentUser);
        return ResponseEntity.ok(ApiResponse.success(profile));
    }
}
