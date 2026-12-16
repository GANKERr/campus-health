package com.campus.health.mapper;

import com.campus.health.entity.HealthProfile;
import org.apache.ibatis.annotations.Param;

/**
 * 健康档案 Mapper
 */
public interface HealthProfileMapper {

    /** 按用户查询 */
    HealthProfile findByUserId(@Param("userId") Long userId);

    /** 插入 */
    int insert(HealthProfile profile);

    /** 更新 */
    int update(HealthProfile profile);
}
