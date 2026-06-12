package com.n4marco.omotickbsserver.unitTests.user.controller;

import com.n4marco.omotickbsserver.shared.response.ApiResponse;
import com.n4marco.omotickbsserver.user.controller.ManagerUserController;
import com.n4marco.omotickbsserver.user.dto.UserProfileManagerResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.service.ManagerUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManagerUserControllerTest {

    @Mock
    private ManagerUserService managerUserService;

    @InjectMocks
    private ManagerUserController managerUserController;

    private static final UUID USER_ID = UUID.randomUUID();

    @Test
    @DisplayName("getManagerProfile - success")
    void getManagerProfile_success() {
        User currentUser = new User();
        UserProfileManagerResponse mockResponse = new UserProfileManagerResponse(
                USER_ID, "test@example.com", "Name", "Phone", null, true, OffsetDateTime.now(), Collections.emptyList()
        );

        when(managerUserService.getUserProfile(currentUser)).thenReturn(mockResponse);

        ResponseEntity<ApiResponse<UserProfileManagerResponse>> response = managerUserController.getManagerProfile(currentUser);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().success()).isTrue();
        assertThat(response.getBody().data()).isEqualTo(mockResponse);
    }
}
