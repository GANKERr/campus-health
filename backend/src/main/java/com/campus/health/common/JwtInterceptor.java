package com.campus.health.common;

import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * JWT 登录鉴权拦截器
 */
public class JwtInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        // 放行预检请求
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = UserContext.resolveToken(request);
        if (token == null || !JwtUtil.validate(token) || TokenBlacklist.isRevoked(token)) {
            // 已登出的令牌视为未登录（修复 BUG-005：退出登录后旧令牌立即失效）
            writeUnauthorized(response, TokenBlacklist.isRevoked(token)
                    ? "登录已失效，请重新登录"
                    : "未登录或登录已过期");
            return false;
        }
        Long userId = JwtUtil.getUserId(token);
        String role = JwtUtil.getRole(token);
        if (userId == null) {
            writeUnauthorized(response, "登录凭证无效");
            return false;
        }
        UserContext.set(userId, role);
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":401,\"message\":\"" + message + "\",\"data\":null}");
    }
}
