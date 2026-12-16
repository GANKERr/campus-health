package com.campus.health.controller;

import com.campus.health.common.AuthUtil;
import com.campus.health.common.PageResult;
import com.campus.health.common.Result;
import com.campus.health.common.UserContext;
import com.campus.health.entity.User;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户控制器（个人信息 + 管理端用户管理）
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;
    @Resource
    private UserMapper userMapper;

    /**
     * 当前登录用户信息
     * GET /api/user/info
     */
    @GetMapping("/info")
    public Result<User> info() {
        User user = userMapper.findById(UserContext.getUserId());
        return Result.success(user);
    }

    /**
     * 修改个人信息
     * PUT /api/user/profile
     */
    @PutMapping("/profile")
    public Result<User> updateProfile(@RequestBody User user) {
        user.setUserId(UserContext.getUserId());
        return Result.success("修改成功", userService.updateProfile(user));
    }

    /**
     * 修改密码
     * POST /api/user/password
     */
    @PostMapping("/password")
    public Result<Void> changePassword(@RequestBody Map<String, String> params) {
        userService.changePassword(UserContext.getUserId(),
                params.get("oldPassword"), params.get("newPassword"));
        return Result.success("修改成功", null);
    }

    // ==================== 管理端 ====================

    /**
     * 用户分页查询（管理员）
     * GET /api/user/admin/page
     */
    @GetMapping("/admin/page")
    public Result<PageResult<User>> pageUsers(@RequestParam(defaultValue = "") String account,
                                              @RequestParam(defaultValue = "") String userName,
                                              @RequestParam(defaultValue = "") String role,
                                              @RequestParam(defaultValue = "") String status,
                                              @RequestParam(defaultValue = "1") int pageNum,
                                              @RequestParam(defaultValue = "10") int pageSize) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(userService.pageUsers(account, userName, role, status, pageNum, pageSize));
    }

    /**
     * 启用/禁用用户（管理员）
     * POST /api/user/admin/status
     */
    @PostMapping("/admin/status")
    public Result<Void> changeStatus(@RequestBody Map<String, Object> params) {
        AuthUtil.requireAdmin(userMapper);
        Long userId = Long.valueOf(params.get("userId").toString());
        String status = String.valueOf(params.get("status"));
        userService.changeStatus(userId, status);
        return Result.success(status.equals("1") ? "已启用" : "已禁用", null);
    }

    /**
     * 用户角色统计（管理员）
     * GET /api/user/admin/role-stat
     */
    @GetMapping("/admin/role-stat")
    public Result<Map<String, Object>> roleStat() {
        AuthUtil.requireAdmin(userMapper);
        Map<String, Object> result = new HashMap<>(4);
        long student = 0, staff = 0, admin = 0;
        for (Map<String, Object> row : userMapper.countByRole()) {
            String role = String.valueOf(row.get("role"));
            long cnt = ((Number) row.get("cnt")).longValue();
            switch (role) {
                case "STUDENT":
                    student = cnt;
                    break;
                case "STAFF":
                    staff = cnt;
                    break;
                default:
                    admin = cnt;
            }
        }
        result.put("student", student);
        result.put("staff", staff);
        result.put("admin", admin);
        return Result.success(result);
    }
}
