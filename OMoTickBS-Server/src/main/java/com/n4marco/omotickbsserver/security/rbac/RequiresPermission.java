package com.n4marco.omotickbsserver.security.rbac;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Đánh dấu method cần quyền (permission action) tương ứng để thực thi.
 * Được kiểm tra bởi {@link PermissionCheckAspect}.
 *
 * <pre>{@code
 * @RequiresPermission(action = "APPROVE")
 * public void approveKyb(UUID documentId) { ... }
 * }</pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresPermission {

    /** Hành động quyền (action) yêu cầu, phải khớp enum permission_action_enum. */
    String action();
}
