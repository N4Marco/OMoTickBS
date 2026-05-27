package com.n4marco.omotickbsserver.unitTests.user.controller;

import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.controller.UserController;
import com.n4marco.omotickbsserver.user.dto.UpdateProfileRequest;
import com.n4marco.omotickbsserver.user.dto.UserProfileResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private static final UUID USER_ID = UUID.randomUUID();

    @Test
    @DisplayName("getProfile - success")
    void getProfile_success() {
        User currentUser = new User();
        UserProfileResponse mockResponse = new UserProfileResponse(
                USER_ID, "test@example.com", "Name", "Phone", null, true, OffsetDateTime.now()
        );

        when(userService.getUserProfile(currentUser)).thenReturn(mockResponse);

        ResponseEntity<ApiResponse<UserProfileResponse>> response = userController.getProfile(currentUser);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isTrue();
        assertThat(response.getBody().data()).isEqualTo(mockResponse);
    }

    @Test
    @DisplayName("updateProfile - success")
    void updateProfile_success() {
        User currentUser = new User();
        UpdateProfileRequest request = new UpdateProfileRequest("New Name", null, null);
        MultipartFile avatar = new MockMultipartFile("avatar", "test.jpg", "image/jpeg", "test".getBytes());
        
        UserProfileResponse mockResponse = new UserProfileResponse(
                USER_ID, "test@example.com", "New Name", "Phone", "url", true, OffsetDateTime.now()
        );

        when(userService.updateProfile(eq(currentUser), eq(request), eq(avatar))).thenReturn(mockResponse);

        ResponseEntity<ApiResponse<UserProfileResponse>> response = userController.updateProfile(request, avatar, currentUser);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isTrue();
        assertThat(response.getBody().data()).isEqualTo(mockResponse);
    }
}
