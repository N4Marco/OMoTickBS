package com.n4marco.omotickbsserver.security.rbac;

import com.n4marco.omotickbsserver.user.entity.Permission;
import com.n4marco.omotickbsserver.user.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Chặn các method được đánh dấu {@link RequiresPermission} và kiểm tra
 * vai trò của user hiện tại có quyền (permission action) yêu cầu hay không.
 */
@Aspect
@Component
@Slf4j
public class PermissionCheckAspect {

    @Before("@annotation(com.n4marco.omotickbsserver.security.rbac.RequiresPermission)")
    public void checkPermission(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        RequiresPermission annotation = signature.getMethod().getAnnotation(RequiresPermission.class);
        String requiredAction = annotation.action();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof User user)) {
            throw new AccessDeniedException("Authentication required.");
        }

        boolean hasPermission = user.getRoleScopes().stream()
                .flatMap(scope -> scope.getRole().getPermissions().stream())
                .map(Permission::getPermissionAction)
                .map(Enum::name)
                .anyMatch(requiredAction::equalsIgnoreCase);

        if (!hasPermission) {
            log.warn("Access denied for user {} — missing permission: {}", user.getEmail(), requiredAction);
            throw new AccessDeniedException(
                    "Bạn không có quyền thực hiện thao tác này (required: " + requiredAction + ").");
        }
    }
}
