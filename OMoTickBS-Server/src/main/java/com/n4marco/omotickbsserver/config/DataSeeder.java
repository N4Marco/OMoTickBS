package com.n4marco.omotickbsserver.config;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;
import com.n4marco.omotickbsserver.user.entity.Role;
import com.n4marco.omotickbsserver.user.entity.User;
import com.n4marco.omotickbsserver.user.entity.UserRoleScope;
import com.n4marco.omotickbsserver.user.repository.RoleRepository;
import com.n4marco.omotickbsserver.user.repository.UserRepository;
import com.n4marco.omotickbsserver.user.repository.UserRoleScopeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Objects;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final String DEFAULT_PASSWORD = "change-me";
    private static final String EMAIL_REGEX = "^[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}$";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleScopeRepository userRoleScopeRepository;
    private final BrandRepository brandRepository;
    private final CinemaRepository cinemaRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Value("${SETUP_ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${SETUP_ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(String... args) {
        boolean isDev = Arrays.asList(environment.getActiveProfiles()).contains("dev");
        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");

        if (isDev) {
            log.info("Chạy seeder cho môi trường dev.");
            seedDevData();
        } else if (isProd) {
            log.info("Chạy seeder cho môi trường prod.");
            seedConfiguredSuperAdmin();
        } else {
            log.info("Bỏ qua seeder do không tìm thấy profile.");
        }
    }

    private void seedDevData() {
        User superAdmin = ensureUser(
                "superadmin@dev.local",
                "Dev Super Admin",
                DEFAULT_PASSWORD
        );
        grantRoleScope(superAdmin, "SUPER_ADMIN", null, null);

        User lotteOwner = ensureUser(
                "brandlotte@dev.local",
                "Brand Admin Lotte",
                DEFAULT_PASSWORD
        );
        User starlightOwner = ensureUser(
                "brandstarlight@dev.local",
                "Brand Admin Starlight",
                DEFAULT_PASSWORD
        );

        Brand lotte = ensureBrand(
                "Lotte Cinema",
                lotteOwner,
                "Lotte Cinema - hệ thống rạp lớn",
                "https://upload.wikimedia.org/wikipedia/commons/6/6b/Lotte_Cinema_logo.png"
        );
        Brand starlight = ensureBrand(
                "Starlight",
                starlightOwner,
                "Starlight - rạp chiếu phim trẻ trung",
                "https://starlight.vn/favicon.ico"
        );

        User lotteManager = ensureUser(
                "managerlotte@dev.local",
                "Cinema Manager Lotte",
                DEFAULT_PASSWORD
        );
        User lotteBranchManager = ensureUser(
                "managerlottebranch@dev.local",
                "Cinema Manager Lotte Branch",
                DEFAULT_PASSWORD
        );
        User starlightManager = ensureUser(
                "managerstarlight@dev.local",
                "Cinema Manager Starlight",
                DEFAULT_PASSWORD
        );
        User starlightBranchManager = ensureUser(
                "managerstarlightbranch@dev.local",
                "Cinema Manager Starlight Branch",
                DEFAULT_PASSWORD
        );

        Cinema lotteMain = ensureCinema(
                lotte,
                "Lotte Hà Nội",
                "123 Đường Láng, Đống Đa, Hà Nội",
                "Hà Nội",
                "21.02100000",
                "105.81000000",
                "02412345678",
                true,
                superAdmin
        );
        Cinema lotteBranch = ensureCinema(
                lotte,
                "Lotte Hải Phòng",
                "456 Lê Hồng Phong, Hải Phòng",
                "Hải Phòng",
                "20.86100000",
                "106.68000000",
                "022587654321",
                false,
                superAdmin
        );
        Cinema starlightMain = ensureCinema(
                starlight,
                "Starlight Hồ Chí Minh",
                "789 Nguyễn Trãi, Quận 5, TP.HCM",
                "Hồ Chí Minh",
                "10.76262200",
                "106.66017200",
                "02811223344",
                true,
                superAdmin
        );
        Cinema starlightBranch = ensureCinema(
                starlight,
                "Starlight Cần Thơ",
                "321 Lý Tự Trọng, Ninh Kiều, Cần Thơ",
                "Cần Thơ",
                "10.04516200",
                "105.74685700",
                "029255667788",
                false,
                superAdmin
        );

        // Đăng ký brand grant cả 2 brand và primary cinema
        grantRoleScope(lotteOwner, "BRAND_ADMIN", lotte, starlightMain);
        grantRoleScope(starlightOwner, "BRAND_ADMIN", starlight, starlightBranch);

        // Đăng ký cinema mới cấp quyền manager
        grantRoleScope(lotteManager, "CINEMA_MANAGER", null, lotteMain);
        grantRoleScope(lotteBranchManager, "CINEMA_MANAGER", null, lotteBranch);
        grantRoleScope(starlightManager, "CINEMA_MANAGER", null, starlightMain);
        grantRoleScope(starlightBranchManager, "CINEMA_MANAGER", null, starlightBranch);

        grantRoleScope(ensureUser(
                "stafflotte@dev.local",
                "Ticket Staff Lotte",
                DEFAULT_PASSWORD),
                "TICKET_STAFF",
                lotte,
                lotteMain
        );
        grantRoleScope(ensureUser(
                "stafflottebranch@dev.local",
                "Ticket Staff Lotte Branch",
                DEFAULT_PASSWORD),
                "TICKET_STAFF",
                lotte,
                lotteBranch
        );
        grantRoleScope(ensureUser(
                "staffstarlight@dev.local",
                "Ticket Staff Starlight",
                DEFAULT_PASSWORD),
                "TICKET_STAFF",
                starlight,
                starlightMain
        );
        grantRoleScope(ensureUser(
                "staffstarlightbranch@dev.local",
                "Ticket Staff Starlight Branch",
                DEFAULT_PASSWORD),
                "TICKET_STAFF",
                starlight,
                starlightBranch
        );

        seedUserWithGlobalRole("member1@dev.local", "Member 1", "MEMBER", DEFAULT_PASSWORD);
        seedUserWithGlobalRole("member2@dev.local", "Member 2", "MEMBER", DEFAULT_PASSWORD);

        log.info("Khởi tạo dữ liệu mẫu thành công.");
    }

    private void seedConfiguredSuperAdmin() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("Bỏ qua tạo Super Admin do chưa cấu hình.");
            return;
        }

        validateAdminCredentials();
        seedUserWithGlobalRole(adminEmail, "System Administrator", "SUPER_ADMIN", adminPassword);
        log.info("Tạo Super Admin thành công.");
    }

    private void seedUserWithGlobalRole(String email, String fullName, String roleName, String password) {
        User user = ensureUser(email, fullName, password);
        grantRoleScope(user, roleName, null, null);
    }

    private User ensureUser(String email, String fullName, String password) {
        return userRepository.findByEmail(email).orElseGet(() -> userRepository.save(User.builder()
                .email(email)
                .fullName(fullName)
                .passwordHash(passwordEncoder.encode(password))
                .isActive(true)
                .build()));
    }

    private void grantRoleScope(User user, String roleName, Brand brand, Cinema cinema) {
        Role role = roleRepository.findByRoleName(roleName);

        if (userRoleScopeRepository.existsByUserAndRoleAndBrandAndCinema(user, role, brand, cinema)) {
            return; // already exists
        }

        UserRoleScope assignment = new UserRoleScope();
        assignment.setUser(user);
        assignment.setRole(role);
        assignment.setBrand(brand);
        assignment.setCinema(cinema);
        userRoleScopeRepository.save(assignment);

        log.info("Cấp quyền '{}' cho user '{}' (Brand: {}, Cinema: {})",
                roleName,
                user.getEmail(),
                brand != null ? brand.getName() : null,
                cinema != null ? cinema.getName() : null);

    }

    private Brand ensureBrand(String name, User owner, String description, String logoUrl) {
        return brandRepository.findByNameIgnoreCase(name).orElseGet(() -> brandRepository.save(Brand.builder()
                .name(name)
                .owner(owner)
                .status(BrandStatus.ACTIVE)
                .description(description)
                .logoUrl(logoUrl)
                .build()));
    }

    private Cinema ensureCinema(
            Brand brand,
            String name,
            String address,
            String provinceName,
            String lat,
            String lng,
            String hotline,
            boolean isPrimary,
            User manager) {
        Cinema cinema = cinemaRepository.findByNameAndBrand_Id(name, brand.getId())
                .orElseGet(() -> cinemaRepository.save(Cinema.builder()
                        .brand(brand)
                        .name(name)
                        .address(address)
                        .provinceName(provinceName)
                        .logoUrl(brand.getLogoUrl())
                        .lat(new BigDecimal(lat))
                        .lng(new BigDecimal(lng))
                        .hotline(hotline)
                        .isPrimary(isPrimary)
                        .status(CinemaStatus.ACTIVE)
                        .activatedBy(manager)
                        .verifyAt(java.time.OffsetDateTime.now())
                        .verifyBy("Hệ thống")
                        .build()));

        if (!Objects.equals(
                cinema.getActivatedBy() != null ? cinema.getActivatedBy().getId() : null,
                manager != null ? manager.getId() : null)) {
            cinema.setActivatedBy(manager);
            cinema = cinemaRepository.save(cinema);
        }

        return cinema;
    }

    private void validateAdminCredentials() {
        if (!adminEmail.matches(EMAIL_REGEX)) {
            throw new IllegalStateException();
        }

        int len = adminPassword.length();
        if (len < 8 || len > 128) {
            throw new IllegalStateException();
        }
    }
}
