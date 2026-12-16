package com.campus.health.controller;

import com.campus.health.common.Result;
import com.campus.health.common.TokenBlacklist;
import com.campus.health.common.UserContext;
import com.campus.health.entity.User;
import com.campus.health.service.UserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 认证控制器（注册/登录，免鉴权）
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Resource
    private UserService userService;

    /**
     * 用户注册
     * POST /api/auth/register
     */
    @PostMapping("/register")
    public Result<User> register(@RequestBody User user) {
        return Result.success("注册成功", userService.register(user));
    }

    /**
     * 账号密码登录
     * POST /api/auth/login
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> params) {
        String account = params.get("account");
        String password = params.get("password");
        return Result.success("登录成功", userService.login(account, password));
    }

    /**
     * 微信授权登录（模拟）
     * POST /api/auth/wechat-login
     */
    @PostMapping("/wechat-login")
    public Result<Map<String, Object>> wechatLogin(@RequestParam(required = false) String code,
                                                   @RequestParam(required = false) String nickName) {
        return Result.success(userService.wechatLogin(code, nickName));
    }

    /**
     * 退出登录（修复 BUG-005）
     * POST /api/auth/logout
     *
     * 将当前令牌加入服务端黑名单，使其在有效期内也立即失效，
     * 从而避免「客户端清除了本地令牌，但旧令牌仍能访问接口」的问题。
     */
    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        String token = UserContext.resolveToken(request);
        if (token == null) {
            return Result.success("已退出登录", null);
        }
        TokenBlacklist.revoke(token, TokenBlacklist.remainingMillis(token));
        return Result.success("已退出登录", null);
    }
}
