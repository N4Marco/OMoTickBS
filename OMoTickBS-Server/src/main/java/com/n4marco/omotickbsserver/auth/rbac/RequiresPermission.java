package com.n4marco.omotickbsserver.auth.rbac;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Đánh dấu method cần quyền (permission code) tương ứng để thực thi.
 * Được kiểm tra bởi {@link PermissionCheckAspect}.
 *
 * <p>Format code theo {@code resource:action} (viết thường):
 * <pre>{@code
 * @RequiresPermission(code = "brand:approve")
 * public BrandApproveResponse approveBrand(UUID brandId) { ... }
 * }</pre>
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresPermission {

    /**
     * Permission code theo format {@code resource:action}.
     * Ví dụ: {@code "brand:approve"}, {@code "cinema:create"}, {@code "kyb:reject"}.
     */
    String code();
}
