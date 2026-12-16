package com.campus.health.controller;

import com.campus.health.common.AuthUtil;
import com.campus.health.common.PageResult;
import com.campus.health.common.Result;
import com.campus.health.common.UserContext;
import com.campus.health.entity.AiAnalysis;
import com.campus.health.entity.AiChat;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.AiAnalyzeService;
import com.campus.health.service.AiChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 健康模块控制器
 *  学生/教职工：/ai/assistant    AI 健康助手
 *              /ai/chat          AI 健康咨询（症状问答，大模型）
 *              /ai/chat/history  我的咨询历史
 *  管理员：     /ai/admin/run     手动触发全校分析
 *              /ai/admin/model   模型运行状态
 *              /ai/admin/alert/page 预警日志
 *              /ai/admin/summary 近7天分析状态汇总
 *              /ai/admin/chat/page 全校咨询记录
 */
@RestController
@RequestMapping("/ai")
public class AiController {

    @Resource
    private AiAnalyzeService aiAnalyzeService;
    @Resource
    private AiChatService aiChatService;
    @Resource
    private UserMapper userMapper;

    /**
     * AI 健康助手：最近一次分析 + 近期历史（小程序）
     * GET /ai/assistant
     */
    @GetMapping("/assistant")
    public Result<Map<String, Object>> assistant() {
        Long userId = UserContext.getUserId();
        Map<String, Object> data = new HashMap<>(6);
        data.put("aiEnabled", aiAnalyzeService.isAiEnabled());
        AiAnalysis latest = aiAnalyzeService.latestAnalysis(userId);
        data.put("hasAnalysis", latest != null);
        data.put("latest", latest);
        data.put("history", latest == null ? List.of() : aiAnalyzeService.userHistory(userId, 7));
        return Result.success(data);
    }

    /**
     * 管理员：手动触发全校批量 AI 分析
     * POST /ai/admin/run
     */
    @PostMapping("/admin/run")
    public Result<Map<String, Object>> runAnalyze() {
        AuthUtil.requireAdmin(userMapper);
        return Result.success("分析已触发", aiAnalyzeService.batchAnalyzeAll());
    }

    /**
     * 管理员：AI 模型运行状态
     * GET /ai/admin/model
     */
    @GetMapping("/admin/model")
    public Result<Map<String, Object>> modelInfo() {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(aiAnalyzeService.modelInfo());
    }

    /**
     * 管理员：预警日志分页（全部/仅异常/仅预警）
     * GET /ai/admin/alert/page?pageNum=1&pageSize=10&status=
     */
    @GetMapping("/admin/alert/page")
    public Result<PageResult<AiAnalysis>> alertPage(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String status) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(aiAnalyzeService.adminPage(status, pageNum, pageSize));
    }

    /**
     * 管理员：近 7 天分析状态汇总（校园趋势）
     * GET /ai/admin/summary
     */
    @GetMapping("/admin/summary")
    public Result<Map<String, Object>> summary() {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(aiAnalyzeService.summaryByDays(7));
    }

    /**
     * 学生/教职工：AI 健康咨询（症状问答，DeepSeek 大模型 + 知识库兜底）
     * POST /ai/chat  body: {question, history:[{role,content}]}
     */
    @PostMapping("/chat")
    public Result<Map<String, Object>> chat(@RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> req = body == null ? new HashMap<>(4) : body;
        String question = req.get("question") == null ? "" : String.valueOf(req.get("question"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> history =
                req.get("history") instanceof List ? (List<Map<String, Object>>) req.get("history") : List.of();
        return Result.success(aiChatService.chat(UserContext.getUserId(), question, history));
    }

    /**
     * 学生/教职工：我的健康咨询历史（时间升序，供聊天页回显）
     * GET /ai/chat/history?limit=30
     */
    @GetMapping("/chat/history")
    public Result<List<AiChat>> chatHistory(
            @RequestParam(defaultValue = "30") int limit) {
        return Result.success(aiChatService.userHistory(UserContext.getUserId(), limit));
    }

    /**
     * 管理员：全校健康咨询记录分页（可按学号/姓名搜索）
     * GET /ai/admin/chat/page?pageNum=1&pageSize=10&keyword=
     */
    @GetMapping("/admin/chat/page")
    public Result<PageResult<AiChat>> adminChatPage(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(aiChatService.adminPage(keyword, pageNum, pageSize));
    }
}
