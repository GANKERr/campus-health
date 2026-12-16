package com.campus.health.service;

import com.campus.health.common.PageResult;
import com.campus.health.entity.HealthRecord;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 健康打卡记录服务接口
 */
public interface HealthRecordService {

    /** 健康打卡（校验合理性 + 异常规则判定） */
    HealthRecord checkIn(Long userId, HealthRecord record);

    /** 用户分页查询 */
    PageResult<HealthRecord> pageUserRecords(Long userId, Date startDate, Date endDate,
                                             String type, String isAbnormal, int pageNum, int pageSize);

    /** 用户近N天趋势数据（折线图） */
    List<HealthRecord> recentRecords(Long userId, int days);

    /** 用户今日是否已打卡 */
    boolean checkedToday(Long userId);

    /** 管理端分页查询全校记录 */
    PageResult<HealthRecord> pageAdminRecords(String userName, Date startDate, Date endDate,
                                              String isAbnormal, int pageNum, int pageSize);

    /** 健康大屏统计 */
    Map<String, Object> dashboardStat();
}
