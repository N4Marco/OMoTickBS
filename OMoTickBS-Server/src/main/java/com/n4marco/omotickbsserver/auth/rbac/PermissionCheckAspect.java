package com.n4marco.omotickbsserver.auth.rbac;

import com.n4marco.omotickbsserver.shared.exception.AppException;
import com.n4marco.omotickbsserver.shared.exception.ErrorCode;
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
 * xem user hiện tại có code quyền yêu cầu hay không.
 *
 * <p>Code quyền theo format {@code resource:action}
 * (ví dụ: {@code "brand:approve"}, {@code "cinema:create"}).
 */
@Aspect
@Component
@Slf4j
public class PermissionCheckAspect {

    @Before("@annotation(com.n4marco.omotickbsserver.auth.rbac.RequiresPermission)")
    public void checkPermission(JoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        RequiresPermission annotation = signature.getMethod().getAnnotation(RequiresPermission.class);
        String requiredCode = annotation.code();

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || !(auth.getPrincipal() instanceof User user)) {
            throw new AccessDeniedException("Authentication required.");
        }

        boolean hasPermission = user.getRoleScopes().stream()
                .flatMap(scope -> scope.getRole().getPermissions().stream())
                .map(Permission::getCode)
                .anyMatch(requiredCode::equalsIgnoreCase);

        if (!hasPermission) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
    }
}
