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
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.n4marco.omotickbsserver.brand.entity.Brand;
import com.n4marco.omotickbsserver.brand.entity.BrandStatus;
import com.n4marco.omotickbsserver.brand.repository.BrandRepository;
import com.n4marco.omotickbsserver.cinema.entity.Cinema;
import com.n4marco.omotickbsserver.cinema.entity.CinemaStatus;
import com.n4marco.omotickbsserver.cinema.repository.CinemaRepository;

import java.math.BigDecimal;
import java.util.Arrays;

/**
 * Seeder xử lý tạo tài khoản mặc định dựa trên Active Profile.
 * - Profile 'dev': Seed dàn tài khoản test đa dạng các role.
 * - Profile 'prod': Chỉ seed 1 Super Admin bảo mật qua biến môi trường.
 */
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
            log.info("--- CHẠY DATA SEEDER CHO PROFILE DEV ---");
            seedSuperAdmin();
            seedDevData();
        } else if (isProd) {
            log.info("--- CHẠY DATA SEEDER CHO PROFILE PROD ---");
            seedSuperAdmin();
        } else {
            log.info("Không phát hiện profile 'dev' hay 'prod' — bỏ qua Data Seeder.");
        }
    }

    private void seedDevData() {
        // 1. Chỉ tạo tài khoản User cho Brand Owner (Chưa cấp quyền)
        User brandLotteOwner = createAccountOnly("brandlotte@dev.local", "Brand Admin Lotte");
        User brandStarlightOwner = createAccountOnly("brandstarlight@dev.local", "Brand Admin Starlight");

        // 2. Tạo Brands (Gắn owner là các User vừa tạo)
        Brand brandLotte = brandRepository.findByNameIgnoreCase("Lotte Cinema").orElseGet(() ->
                brandRepository.save(Brand.builder()
                        .name("Lotte Cinema")
                        .owner(brandLotteOwner)
                        .status(BrandStatus.ACTIVE)
                        .description("Lotte Cinema - hệ thống rạp lớn")
                        .logoUrl("https://upload.wikimedia.org/wikipedia/commons/6/6b/Lotte_Cinema_logo.png")
                        .build())
        );
        Brand brandStarlight = brandRepository.findByNameIgnoreCase("Starlight").orElseGet(() ->
                brandRepository.save(Brand.builder()
                        .name("Starlight")
                        .owner(brandStarlightOwner)
                        .status(BrandStatus.ACTIVE)
                        .description("Starlight - rạp chiếu phim trẻ trung")
                        .logoUrl("https://starlight.vn/favicon.ico")
                        .build())
        );

        // 2.5 Bây giờ Brand đã tồn tại, ta cấp quyền BRAND_ADMIN cho 2 tài khoản Owner kèm theo Brand chuẩn
        assignRoleScope(brandLotteOwner, "BRAND_ADMIN", brandLotte, null);
        assignRoleScope(brandStarlightOwner, "BRAND_ADMIN", brandStarlight, null);

        // 3. Tạo Cinemas
        Cinema cinemaLotteMain = cinemaRepository.findByNameAndBrand_BrandId("Lotte Hà Nội", brandLotte.getBrandId())
                .orElseGet(() -> cinemaRepository.save(Cinema.builder()
                        .brand(brandLotte)
                        .name("Lotte Hà Nội")
                        .address("123 Đường Láng, Đống Đa, Hà Nội")
                        .provinceName("Hà Nội")
                        .lat(new BigDecimal("21.02100000"))
                        .longitude(new BigDecimal("105.81000000"))
                        .hotline("02412345678")
                        .isPrimary(true)
                        .status(CinemaStatus.ACTIVE)
                        .build()));
        Cinema cinemaLotteBranch = cinemaRepository.findByNameAndBrand_BrandId("Lotte Hải Phòng", brandLotte.getBrandId())
                .orElseGet(() -> cinemaRepository.save(Cinema.builder()
                        .brand(brandLotte)
                        .name("Lotte Hải Phòng")
                        .address("456 Lê Hồng Phong, Hải Phòng")
                        .provinceName("Hải Phòng")
                        .lat(new BigDecimal("20.86100000"))
                        .longitude(new BigDecimal("106.68000000"))
                        .hotline("022587654321")
                        .isPrimary(false)
                        .status(CinemaStatus.ACTIVE)
                        .build()));

        Cinema cinemaStarlightMain = cinemaRepository.findByNameAndBrand_BrandId("Starlight Hồ Chí Minh", brandStarlight.getBrandId())
                .orElseGet(() -> cinemaRepository.save(Cinema.builder()
                        .brand(brandStarlight)
                        .name("Starlight Hồ Chí Minh")
                        .address("789 Nguyễn Trãi, Quận 5, TP.HCM")
                        .provinceName("Hồ Chí Minh")
                        .lat(new BigDecimal("10.76262200"))
                        .longitude(new BigDecimal("106.66017200"))
                        .hotline("02811223344")
                        .isPrimary(true)
                        .status(CinemaStatus.ACTIVE)
                        .build()));
        Cinema cinemaStarlightBranch = cinemaRepository.findByNameAndBrand_BrandId("Starlight Cần Thơ", brandStarlight.getBrandId())
                .orElseGet(() -> cinemaRepository.save(Cinema.builder()
                        .brand(brandStarlight)
                        .name("Starlight Cần Thơ")
                        .address("321 Lý Tự Trọng, Ninh Kiều, Cần Thơ")
                        .provinceName("Cần Thơ")
                        .lat(new BigDecimal("10.04516200"))
                        .longitude(new BigDecimal("105.74685700"))
                        .hotline("029255667788")
                        .isPrimary(false)
                        .status(CinemaStatus.ACTIVE)
                        .build()));

        // 4. Cinema Managers
        seedUser("managerlotte@dev.local", "Cinema Manager Lotte", "CINEMA_MANAGER", brandLotte, cinemaLotteMain);
        seedUser("managerlottebranch@dev.local", "Cinema Manager Lotte Branch", "CINEMA_MANAGER", brandLotte, cinemaLotteBranch);
        seedUser("managerstarlight@dev.local", "Cinema Manager Starlight", "CINEMA_MANAGER", brandStarlight, cinemaStarlightMain);
        seedUser("managerstarlightbranch@dev.local", "Cinema Manager Starlight Branch", "CINEMA_MANAGER", brandStarlight, cinemaStarlightBranch);

        // 5. Ticket Staff
        seedUser("stafflotte@dev.local", "Ticket Staff Lotte", "TICKET_STAFF", brandLotte, cinemaLotteMain);
        seedUser("stafflottebranch@dev.local", "Ticket Staff Lotte Branch", "TICKET_STAFF", brandLotte, cinemaLotteBranch);
        seedUser("staffstarlight@dev.local", "Ticket Staff Starlight", "TICKET_STAFF", brandStarlight, cinemaStarlightMain);
        seedUser("staffstarlightbranch@dev.local", "Ticket Staff Starlight Branch", "TICKET_STAFF", brandStarlight, cinemaStarlightBranch);

        // 6. Members
        seedUser("member1@dev.local", "Member 1", "MEMBER", null, null);
        seedUser("member2@dev.local", "Member 2", "MEMBER", null, null);
    }

    private User createAccountOnly(String email, String fullName) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = User.builder()
                    .email(email)
                    .fullName(fullName)
                    .passwordHash(passwordEncoder.encode(DEFAULT_PASSWORD))
                    .isActive(true)
                    .build();
            return userRepository.save(user);
        });
    }

    private void assignRoleScope(User user, String roleName, Brand brand, Cinema cinema) {
        var role = roleRepository.findByRoleName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role '" + roleName + "' không tìm thấy. Hãy chắc chắn Flyway V1 đã chạy."));

        // Kiểm tra xem user này đã có role này với scope tương tự chưa (Tránh duplicate khi chạy lại seeder)
        boolean hasScope = userRoleScopeRepository.existsByUserAndRoleAndBrandAndCinema(user, role, brand, cinema);
        if (!hasScope) {
            UserRoleScope scope = new UserRoleScope();
            scope.setUser(user);
            scope.setRole(role);
            scope.setBrand(brand);
            scope.setCinema(cinema);
            userRoleScopeRepository.save(scope);

            // Tối ưu dòng log để không in ra cả Object lớn
            String brandName = brand != null ? brand.getName() : "None";
            String cinemaName = cinema != null ? cinema.getName() : "None";
            log.info("Cấp quyền [{}] cho {} (Brand: {}, Cinema: {})", roleName, user.getEmail(), brandName, cinemaName);
        }
    }

    private void seedSuperAdmin() {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.warn("SETUP_ADMIN_EMAIL hoặc SETUP_ADMIN_PASSWORD chưa được cấu hình — bỏ qua seed Super Admin.");
            return;
        }

        validateAdminCredentials();

        if (userRepository.existsByEmail(adminEmail)) {
            log.info("Super Admin '{}' đã tồn tại — bỏ qua seed.", adminEmail);
            return;
        }

        seedUser(adminEmail, "Quản trị viên hệ thống", "SUPER_ADMIN", null, null, adminPassword);
        log.info("Super Admin seeded thành công: {}", adminEmail);
    }

    private void validateAdminCredentials() {
        if (!adminEmail.matches(EMAIL_REGEX)) {
            throw new IllegalStateException("SETUP_ADMIN_EMAIL không hợp lệ: \"" + adminEmail + "\". Kiểm tra lại .env.");
        }
        int len = adminPassword.length();
        if (len < 8 || len > 128) {
            throw new IllegalStateException("SETUP_ADMIN_PASSWORD phải từ 8 đến 128 ký tự (nhận được: " + len + ").");
        }
    }

    /**
     * Dùng cho profile dev (Sử dụng mật khẩu mặc định "change-me")
     */
    private void seedUser(String email, String fullName, String roleName, Brand brand, Cinema cinema) {
        seedUser(email, fullName, roleName, brand, cinema, DEFAULT_PASSWORD);
    }

    /**
     * Hàm dùng chung để khởi tạo User + Role Scope
     */
    private void seedUser(String email, String fullName, String roleName, Brand brand, Cinema cinema, String password) {
        if (userRepository.existsByEmail(email)) {
            log.debug("Seed skipped — '{}' đã tồn tại.", email);
            return;
        }

        // Tái sử dụng logic
        User user = User.builder()
                .email(email)
                .fullName(fullName)
                .passwordHash(passwordEncoder.encode(password))
                .isActive(true)
                .build();
        user = userRepository.save(user);

        assignRoleScope(user, roleName, brand, cinema);
    }
}