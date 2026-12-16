package com.campus.health.service.impl;

import com.campus.health.common.BusinessException;
import com.campus.health.common.ResultCode;
import com.campus.health.entity.HealthProfile;
import com.campus.health.mapper.HealthProfileMapper;
import com.campus.health.service.HealthProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 健康档案服务实现
 */
@Service
public class HealthProfileServiceImpl implements HealthProfileService {

    @Resource
    private HealthProfileMapper profileMapper;

    @Override
    public HealthProfile getProfile(Long userId) {
        return profileMapper.findByUserId(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HealthProfile saveProfile(Long userId, HealthProfile profile) {
        if (profile.getHeight() == null || profile.getHeight() < 50 || profile.getHeight() > 250) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "身高需在50~250cm之间");
        }
        if (profile.getWeight() == null || profile.getWeight() < 20 || profile.getWeight() > 300) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "体重需在20~300kg之间");
        }
        // 自动计算 BMI（保留1位小数）
        double bmi = calcBmi(profile.getHeight(), profile.getWeight());
        profile.setBmi(new BigDecimal(bmi).setScale(1, RoundingMode.HALF_UP).doubleValue());
        profile.setUserId(userId);

        HealthProfile exist = profileMapper.findByUserId(userId);
        if (exist == null) {
            profileMapper.insert(profile);
        } else {
            profile.setProfileId(exist.getProfileId());
            profileMapper.update(profile);
        }
        return profileMapper.findByUserId(userId);
    }

    @Override
    public double calcBmi(double heightCm, double weightKg) {
        double heightM = heightCm / 100.0;
        return weightKg / (heightM * heightM);
    }
}
