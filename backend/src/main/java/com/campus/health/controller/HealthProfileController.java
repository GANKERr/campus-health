package com.campus.health.controller;

import com.campus.health.common.Result;
import com.campus.health.common.UserContext;
import com.campus.health.entity.HealthProfile;
import com.campus.health.service.HealthProfileService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 健康档案控制器
 */
@RestController
@RequestMapping("/profile")
public class HealthProfileController {

    @Resource
    private HealthProfileService profileService;

    /**
     * 查询我的健康档案
     * GET /api/profile
     */
    @GetMapping
    public Result<HealthProfile> getProfile() {
        return Result.success(profileService.getProfile(UserContext.getUserId()));
    }

    /**
     * 保存健康档案（新增或更新，自动计算BMI）
     * POST /api/profile/save
     */
    @PostMapping("/save")
    public Result<HealthProfile> saveProfile(@RequestBody HealthProfile profile) {
        HealthProfile saved = profileService.saveProfile(UserContext.getUserId(), profile);
        return Result.success("保存成功", saved);
    }
}
