package com.n4marco.omotickbsserver.user.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "phone", unique = true, length = 15)
    private String phone;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<UserRoleScope> userRoleScopes;

    // ─── UserDetails ─────────────────────────────────────────────────────────

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (userRoleScopes == null) return List.of();

        // ROLE_* authorities
        Stream<GrantedAuthority> roleAuthorities = userRoleScopes.stream()
                .map(userRoleScope ->
                        new SimpleGrantedAuthority("ROLE_" + userRoleScope.getRole().getRoleName())
                );

        // Scope authorities
        Stream<GrantedAuthority> scopeAuthorities = userRoleScopes.stream()
                .flatMap(scope -> {
                    List<GrantedAuthority> authorities = new ArrayList<>();
                    if (scope.getBrand() != null) {
                        authorities.add(new SimpleGrantedAuthority("SCOPE_BRAND_" + scope.getBrand().getId()));
                    }
                    if (scope.getCinema() != null) {
                        authorities.add(new SimpleGrantedAuthority("SCOPE_CINEMA_" + scope.getCinema().getId()));
                    }
                    return authorities.stream();
                });

        // Permission code authorities
        Stream<GrantedAuthority> permissionAuthorities = userRoleScopes.stream()
                .flatMap(userRoleScope -> userRoleScope.getRole().getPermissions().stream())
                .map(p -> new SimpleGrantedAuthority(p.getCode()));

        return Stream.concat(Stream.concat(roleAuthorities, scopeAuthorities), permissionAuthorities)
                .distinct()
                .toList();
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return isActive;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * Trả về role đầu tiên (hoặc primary) của user, hoặc null.
     * Ưu tiên các role có quyền cao hơn (SUPER_ADMIN > BRAND_ADMIN > CINEMA_MANAGER > TICKET_STAFF > MEMBER).
     */
    public String getPrimaryRole() {
        if (userRoleScopes == null || userRoleScopes.isEmpty()) return null;
        
        List<String> rolePriority = List.of("SUPER_ADMIN", "BRAND_ADMIN", "CINEMA_MANAGER", "TICKET_STAFF", "MEMBER");
        
        return userRoleScopes.stream()
                .map(userRoleScope -> userRoleScope.getRole().getRoleName())
                .min(java.util.Comparator.comparingInt(roleName -> {
                    int index = rolePriority.indexOf(roleName);
                    return index == -1 ? Integer.MAX_VALUE : index;
                }))
                .orElse(null);
    }
}
