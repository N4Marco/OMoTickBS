package com.n4marco.omotickbsserver.unitTests.user.service;

import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.service.StorageService;
import com.n4marco.omotickbsserver.user.dto.UpdateProfileRequest;
import com.n4marco.omotickbsserver.user.dto.UserProfileResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import com.n4marco.omotickbsserver.user.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StorageService storageService;

    @InjectMocks
    private UserService userService;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String EMAIL = "test@example.com";

    @Test
    @DisplayName("getUserProfile - success")
    void getUserProfile_success() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);
        
        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));

        UserProfileResponse response = userService.getUserProfile(user);

        assertThat(response).isNotNull();
        assertThat(response.email()).isEqualTo(EMAIL);
    }

    @Test
    @DisplayName("getUserProfile - not found")
    void getUserProfile_notFound() {
        User user = new User();
        user.setEmail(EMAIL);

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserProfile(user))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                });
    }

    @Test
    @DisplayName("updateProfile - success without avatar")
    void updateProfile_success_withoutAvatar() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);
        user.setFullName("Old Name");
        user.setPhone("0123456789");

        UpdateProfileRequest request = new UpdateProfileRequest("New Name", "0987654321", null, null);

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));
        when(userRepository.existsByPhoneAndIdNot("0987654321", USER_ID)).thenReturn(false);
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserProfileResponse response = userService.updateProfile(user, request);

        assertThat(response.fullName()).isEqualTo("New Name");
        assertThat(response.phone()).isEqualTo("0987654321");
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("updateProfile - phone conflict")
    void updateProfile_phoneConflict() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);

        UpdateProfileRequest request = new UpdateProfileRequest("New Name", "0987654321", null, null);

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));
        when(userRepository.existsByPhoneAndIdNot("0987654321", USER_ID)).thenReturn(true);

        assertThatThrownBy(() -> userService.updateProfile(user, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
                });
    }

    @Test
    @DisplayName("updateProfile - success with avatar")
    void updateProfile_success_withAvatar() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);
        user.setAvatarUrl("old-avatar-url");

        MockMultipartFile avatar = new MockMultipartFile("avatar", "new.jpg", "image/jpeg", "test".getBytes());
        UpdateProfileRequest request = new UpdateProfileRequest(null, null, null, avatar);

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));
        doNothing().when(storageService).deleteFile("old-avatar-url");
        when(storageService.uploadFile(any(MultipartFile.class), eq(StorageService.USER_AVATARS_FOLDER))).thenReturn("new-avatar-url");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserProfileResponse response = userService.updateProfile(user, request);

        assertThat(response.avatarUrl()).isEqualTo("new-avatar-url");
        verify(storageService).deleteFile("old-avatar-url");
        verify(storageService).uploadFile(avatar, StorageService.USER_AVATARS_FOLDER);
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("updateProfile - empty avatar throws VALIDATION")
    void updateProfile_emptyAvatarThrows() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);
        user.setAvatarUrl("old-avatar-url");

        MockMultipartFile avatar = new MockMultipartFile("avatar", new byte[0]); // empty
        UpdateProfileRequest request = new UpdateProfileRequest(null, null, null, avatar);

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.updateProfile(user, request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> {
                    AppException appEx = (AppException) ex;
                    assertThat(appEx.getErrorCode()).isEqualTo(ErrorCode.VALIDATION);
                });
    }

    @Test
    @DisplayName("updateProfile - success with removeAvatar")
    void updateProfile_success_withRemoveAvatar() {
        User user = new User();
        user.setId(USER_ID);
        user.setEmail(EMAIL);
        user.setAvatarUrl("old-avatar-url");

        UpdateProfileRequest request = new UpdateProfileRequest(null, null, true, null);

        when(userRepository.findByEmailWithRoles(EMAIL)).thenReturn(Optional.of(user));
        doNothing().when(storageService).deleteFile("old-avatar-url");
        when(userRepository.save(any(User.class))).thenReturn(user);

        UserProfileResponse response = userService.updateProfile(user, request);

        assertThat(response.avatarUrl()).isNull();
        verify(storageService).deleteFile("old-avatar-url");
        verify(userRepository).save(user);
    }
}
