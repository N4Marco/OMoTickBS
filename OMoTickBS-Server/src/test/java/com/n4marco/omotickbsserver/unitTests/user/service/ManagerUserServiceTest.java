package com.n4marco.omotickbsserver.unitTests.user.service;

import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.user.dto.UserProfileManagerResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import com.n4marco.omotickbsserver.user.service.ManagerUserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ManagerUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ManagerUserService managerUserService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "test@example.com";

    @Test
    @DisplayName("getUserProfile - success")
    void getUserProfile_success() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));

        UserProfileManagerResponse response = managerUserService.getUserProfile(user);

        assertThat(response).isNotNull();
        assertThat(response.email()).isEqualTo(EMAIL);
    }

    @Test
    @DisplayName("getUserProfile - not found")
    void getUserProfile_notFound() {
        User user = new User();
        user.setEmail(EMAIL);

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> managerUserService.getUserProfile(user))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                });
    }
}
