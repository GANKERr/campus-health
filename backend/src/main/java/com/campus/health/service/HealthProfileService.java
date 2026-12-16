package com.campus.health.service;

import com.campus.health.entity.HealthProfile;

/**
 * 健康档案服务接口
 */
public interface HealthProfileService {

    /** 查询当前用户健康档案 */
    HealthProfile getProfile(Long userId);

    /** 保存（新增或更新），自动计算 BMI */
    HealthProfile saveProfile(Long userId, HealthProfile profile);

    /** 计算 BMI */
    double calcBmi(double heightCm, double weightKg);
}
