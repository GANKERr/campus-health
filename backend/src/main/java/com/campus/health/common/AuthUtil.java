package com.campus.health.common;

import com.campus.health.entity.User;
import com.campus.health.mapper.UserMapper;

/**
 * 权限校验工具
 */
public class AuthUtil {

    private AuthUtil() {
    }

    /**
     * 校验当前用户是否为管理员，不是则抛出异常
     */
    public static void requireAdmin(UserMapper userMapper) {
        Long userId = UserContext.getUserId();
        String role = UserContext.getRole();
        if (userId == null || !"ADMIN".equals(role)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        User user = userMapper.findById(userId);
        if (user == null || !"ADMIN".equals(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    /**
     * 校验当前用户是否为管理员，是则返回 true
     */
    public static boolean isAdmin() {
        return "ADMIN".equals(UserContext.getRole());
    }
}
