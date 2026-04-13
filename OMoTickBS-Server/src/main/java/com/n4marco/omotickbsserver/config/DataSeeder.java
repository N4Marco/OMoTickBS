package com.n4marco.omotickbsserver.config;

import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.RoleRepository;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seed Super Admin lúc khởi động ứng dụng.
 * <p>
 * - Đọc từ env vars {@code SETUP_ADMIN_EMAIL} và {@code SETUP_ADMIN_PASSWORD}.
 * - Nếu cả hai đều không được set → bỏ qua với warning (không crash).
 * - Nếu email hoặc password sai định dạng → ném {@link IllegalStateException}
 *   để fail-fast khi khởi động.
 * - Nếu email đã tồn tại → bỏ qua (idempotent, an toàn khi restart app).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    // Regex tương đương với @Email của Jakarta Validation (Hibernate Validator)
    private static final String EMAIL_REGEX =
            "^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${SETUP_ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${SETUP_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(String... args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.warn("SETUP_ADMIN_EMAIL hoặc SETUP_ADMIN_PASSWORD chưa được cấu hình — bỏ qua seed Super Admin.");
            return;
        }

        validateAdminCredentials();

        if (userRepository.existsByEmail(adminEmail)) {
            log.info("Super Admin '{}' đã tồn tại — bỏ qua seed.", adminEmail);
            return;
        }

        User admin = User.builder()
                .email(adminEmail)
                .fullName("Quản trị viên hệ thống")
                .passwordHash(passwordEncoder.encode(adminPassword))
                .isActive(true)
                .build();

        admin = userRepository.save(admin);

        var superAdminRole = roleRepository.findByRoleName("SUPER_ADMIN")
                .orElseThrow(() -> new IllegalStateException(
                        "Role SUPER_ADMIN không tìm thấy trong DB. Hãy chắc chắn V1 migration đã chạy."));

        UserRoleScope scope = new UserRoleScope();
        scope.setUser(admin);
        scope.setRole(superAdminRole);
        // brandId = null, cinemaId = null → phạm vi toàn hệ thống (platform-level)
        userRoleScopeRepository.save(scope);

        log.info("Super Admin seeded thành công: {}", adminEmail);
    }

    private void validateAdminCredentials() {
        if (!adminEmail.matches(EMAIL_REGEX)) {
            throw new IllegalStateException(
                    "SETUP_ADMIN_EMAIL không hợp lệ: \"" + adminEmail + "\". Kiểm tra lại .env.");
        }
        int len = adminPassword.length();
        if (len < 8 || len > 128) {
            throw new IllegalStateException(
                    "SETUP_ADMIN_PASSWORD phải từ 8 đến 128 ký tự (nhận được: " + len + ").");
        }
    }
}
