package com.campus.health.task;

import com.campus.health.service.AiAnalyzeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/**
 * AI 健康分析定时任务（UC-06）
 * 每日凌晨 2:00 对全校有足够数据(近7天+)的用户批量分析。
 * AI 服务不可用时自动记日志跳过，次日定时器会再次执行（对应规格 4a 次日重试）。
 */
@Component
public class AiAnalysisTask {

    private static final Logger log = LoggerFactory.getLogger(AiAnalysisTask.class);

    @Resource
    private AiAnalyzeService aiAnalyzeService;

    @Scheduled(cron = "0 0 2 * * ?")
    public void nightlyAnalyze() {
        log.info("AI 定时任务开始：全校健康数据批量分析");
        try {
            if (!aiAnalyzeService.isAiEnabled()) {
                log.info("AI 定时任务跳过：ai.service.enabled=false（AI 服务未启用）");
                return;
            }
            Map<String, Object> r = aiAnalyzeService.batchAnalyzeAll();
            log.info("AI 定时任务结束：{}", r);
        } catch (Exception e) {
            log.warn("AI 定时任务执行失败：{}", e.getMessage(), e);
        }
    }
}
