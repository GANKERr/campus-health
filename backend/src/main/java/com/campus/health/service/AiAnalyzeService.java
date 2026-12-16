package com.campus.health.service;

import com.campus.health.common.PageResult;
import com.campus.health.entity.AiAnalysis;

import java.util.List;
import java.util.Map;

/**
 * AI 健康分析服务接口（对接 Python AI 微服务）
 */
public interface AiAnalyzeService {

    /** AI 服务是否启用 */
    boolean isAiEnabled();

    /** 单用户即时分析（打卡后异步触发/管理员指定用户），返回是否成功产出分析 */
    boolean analyzeUser(Long userId);

    /** 全校批量分析（每日定时/管理端手动触发），返回统计汇总 */
    Map<String, Object> batchAnalyzeAll();

    /** 某用户最近一次分析结果 */
    AiAnalysis latestAnalysis(Long userId);

    /** 某用户最近 N 次分析历史 */
    List<AiAnalysis> userHistory(Long userId, int limit);

    /** 管理端预警日志分页（非 NORMAL 及全部，带筛选） */
    PageResult<AiAnalysis> adminPage(String status, int pageNum, int pageSize);

    /** 近 N 天全校分析状态汇总（校园趋势用） */
    Map<String, Object> summaryByDays(int days);

    /** Python 模型运行状态（AI 模型管理页） */
    Map<String, Object> modelInfo();
}
