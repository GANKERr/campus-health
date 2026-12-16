package com.campus.health.controller;

import com.campus.health.common.AuthUtil;
import com.campus.health.common.Result;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.StatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 健康大屏统计控制器（管理员）
 */
@RestController
@RequestMapping("/stat")
public class StatController {

    @Resource
    private StatService statService;
    @Resource
    private UserMapper userMapper;

    /**
     * 健康大屏聚合数据
     * GET /api/stat/dashboard
     */
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard() {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(statService.dashboard());
    }
}
