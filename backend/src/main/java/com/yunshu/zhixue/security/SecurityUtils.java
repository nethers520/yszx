package com.yunshu.zhixue.security;

import com.yunshu.zhixue.common.exception.BizException;
import com.yunshu.zhixue.common.exception.ErrorCode;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 当前登录主体获取工具。业务层获取当前学员 / 系统用户 ID 统一经由本类，
 * 不信任前端传入的身份参数。
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static LoginUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser loginUser)) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser;
    }

    public static Long currentStudentId() {
        return currentUserId(Realm.STUDENT);
    }

    public static Long currentAdminId() {
        return currentUserId(Realm.ADMIN);
    }

    private static Long currentUserId(Realm expected) {
        LoginUser user = currentUser();
        if (user.realm() != expected) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        return user.userId();
    }
}
