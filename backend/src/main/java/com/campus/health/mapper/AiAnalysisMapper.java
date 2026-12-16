package com.campus.health.mapper;

import com.campus.health.entity.AiAnalysis;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * AI 健康分析结果 Mapper
 */
public interface AiAnalysisMapper {

    /** 插入分析结果 */
    int insert(AiAnalysis analysis);

    /** 删除某用户某天的分析结果（当天重复分析时覆盖） */
    int deleteByUserDate(@Param("userId") Long userId, @Param("analyzeDate") Date analyzeDate);

    /** 查询某用户某天的分析结果 */
    AiAnalysis findByUserAndDate(@Param("userId") Long userId, @Param("analyzeDate") Date analyzeDate);

    /** 查询某用户最近一次分析结果 */
    AiAnalysis findLatestByUser(@Param("userId") Long userId);

    /** 查询某用户最近 N 条分析历史（时间升序返回） */
    List<AiAnalysis> findUserHistory(@Param("userId") Long userId, @Param("limit") int limit);

    /** 管理端预警日志分页（联表用户） */
    List<AiAnalysis> findAdminPage(@Param("status") String status, @Param("offset") int offset,
                                   @Param("limit") int limit);

    /** 预警日志计数 */
    long countAdmin(@Param("status") String status);

    /** 近 N 天各状态计数（校园趋势） */
    List<Map<String, Object>> countByStatusSince(@Param("days") int days);
}
