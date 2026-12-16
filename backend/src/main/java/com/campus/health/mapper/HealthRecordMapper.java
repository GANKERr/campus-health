package com.campus.health.mapper;

import com.campus.health.entity.HealthRecord;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 健康打卡记录 Mapper
 */
public interface HealthRecordMapper {

    /** 插入 */
    int insert(HealthRecord record);

    /** 按用户+日期查询（校验当天是否已打卡） */
    HealthRecord findByUserAndDate(@Param("userId") Long userId, @Param("recordDate") Date recordDate);

    /** 用户分页查询 */
    List<HealthRecord> findUserPage(@Param("userId") Long userId,
                                    @Param("startDate") Date startDate, @Param("endDate") Date endDate,
                                    @Param("type") String type, @Param("isAbnormal") String isAbnormal,
                                    @Param("offset") int offset, @Param("limit") int limit);

    /** 用户记录总数 */
    long countUser(@Param("userId") Long userId,
                   @Param("startDate") Date startDate, @Param("endDate") Date endDate,
                   @Param("type") String type, @Param("isAbnormal") String isAbnormal);

    /** 用户近N天趋势数据（折线图） */
    List<HealthRecord> findRecent(@Param("userId") Long userId, @Param("days") int days);

    /** 管理端分页查询（全校） */
    List<HealthRecord> findAdminPage(@Param("userName") String userName,
                                     @Param("startDate") Date startDate, @Param("endDate") Date endDate,
                                     @Param("isAbnormal") String isAbnormal,
                                     @Param("offset") int offset, @Param("limit") int limit);

    /** 管理端记录总数 */
    long countAdmin(@Param("userName") String userName,
                    @Param("startDate") Date startDate, @Param("endDate") Date endDate,
                    @Param("isAbnormal") String isAbnormal);

    /** 今日打卡人数 */
    long countToday(@Param("date") Date date);

    /** 总打卡记录数 */
    long countAll();

    /** 统计异常打卡记录数 */
    long countAbnormal();

    /** 健康大屏：近N天每日打卡人数趋势 */
    List<Map<String, Object>> countByDay(@Param("days") int days);

    /** 健康大屏：异常指标分布 */
    List<Map<String, Object>> abnormalTypeStat(@Param("startDate") Date startDate,
                                               @Param("endDate") Date endDate);
}
