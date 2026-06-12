package com.n4marco.omotickbsserver.user.service;

import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.shared.service.StorageService;
import com.n4marco.omotickbsserver.user.dto.UpdateProfileRequest;
import com.n4marco.omotickbsserver.user.dto.UserProfileResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final StorageService storageService;

    @Transactional(readOnly = true)
    public UserProfileResponse getUserProfile(User currentUser) {
        User user = userRepository.findByEmailWithRoles(currentUser.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(User currentUser, UpdateProfileRequest request) {
        User user = userRepository.findByEmailWithRoles(currentUser.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));

        if (request.getFullName() != null) {
            user.setFullName(request.getFullName().trim());
        }

        if (request.getPhone() != null) {
            String phone = request.getPhone().trim();
            if (phone.isEmpty()) {
                user.setPhone(null);
            } else {
                if (userRepository.existsByPhoneAndIdNot(phone, user.getId())) {
                    throw new AppException(ErrorCode.CONFLICT);
                }
                user.setPhone(phone);
            }
        }

        if (Boolean.TRUE.equals(request.getRemoveAvatar()) && user.getAvatarUrl() != null) {
            storageService.deleteFile(user.getAvatarUrl());
            user.setAvatarUrl(null);
        }

        MultipartFile avatar = request.getAvatar();
        if (avatar != null) {
            if (avatar.isEmpty()) {
                throw new AppException(ErrorCode.VALIDATION);
            }
            if (user.getAvatarUrl() != null) {
                storageService.deleteFile(user.getAvatarUrl());
            }
            user.setAvatarUrl(storageService.uploadFile(avatar, StorageService.USER_AVATARS_FOLDER));
        }

        userRepository.save(user);

        return UserProfileResponse.from(user);
    }
}
