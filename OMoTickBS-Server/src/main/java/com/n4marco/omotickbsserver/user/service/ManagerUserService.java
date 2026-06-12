package com.n4marco.omotickbsserver.user.service;

import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
import com.n4marco.omotickbsserver.user.dto.UserProfileManagerResponse;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ManagerUserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public UserProfileManagerResponse getUserProfile(User currentUser) {
        User user = userRepository.findByEmailWithRoles(currentUser.getEmail())
                .orElseThrow(() -> new AppException(ErrorCode.NOT_FOUND));
        return UserProfileManagerResponse.from(user);
    }
}
