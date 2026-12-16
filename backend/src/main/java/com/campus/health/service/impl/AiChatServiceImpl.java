package com.campus.health.service.impl;

import com.campus.health.common.PageResult;
import com.campus.health.entity.AiAnalysis;
import com.campus.health.entity.AiChat;
import com.campus.health.entity.HealthProfile;
import com.campus.health.entity.HealthRecord;
import com.campus.health.entity.User;
import com.campus.health.mapper.AiAnalysisMapper;
import com.campus.health.mapper.AiChatMapper;
import com.campus.health.mapper.HealthProfileMapper;
import com.campus.health.mapper.HealthRecordMapper;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.AiChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AI 健康咨询服务实现
 * 流程：取本人健康档案/近30天打卡/最近AI分析 → 组装健康摘要 → POST Python /api/ai/chat
 *      （DeepSeek 大模型，失败自动降级 Python 内置知识库）→ 回复落 T_AI_CHAT
 */
@Service
public class AiChatServiceImpl implements AiChatService {

    private static final Logger log = LoggerFactory.getLogger(AiChatServiceImpl.class);

    private static final int HISTORY_LIMIT = 8;      // 随请求携带的最大历史轮数
    private static final int USER_HISTORY = 30;      // 聊天页回显条数
    private static final int WINDOW_DAYS = 30;       // 健康摘要统计窗口

    @Value("${ai.service.url:http://localhost:5000}")
    private String aiServiceUrl;

    @Value("${ai.service.enabled:false}")
    private boolean aiEnabled;

    @Resource
    private UserMapper userMapper;
    @Resource
    private HealthRecordMapper recordMapper;
    @Resource
    private HealthProfileMapper profileMapper;
    @Resource
    private AiAnalysisMapper aiAnalysisMapper;
    @Resource
    private AiChatMapper aiChatMapper;

    @Override
    public Map<String, Object> chat(Long userId, String question, List<Map<String, Object>> history) {
        Map<String, Object> result = new HashMap<>(6);
        result.put("source", "off");
        result.put("reply", "AI 健康咨询服务暂不可用，请稍后再试；如有不适请直接到校医院就诊。");
        result.put("model", "");
        if (userId == null || question == null || question.trim().isEmpty()) {
            result.put("reply", "请先描述你遇到的健康问题。");
            return result;
        }
        question = question.trim();
        if (question.length() > 1000) {
            question = question.substring(0, 1000);
        }
        User user = userMapper.findById(userId);
        if (user == null || "ADMIN".equals(user.getRole())) {
            result.put("reply", "该账号不支持健康咨询。");
            return result;
        }
        if (!aiEnabled) {
            result.put("reply", "AI 服务未启用，请联系管理员开启 ai.service.enabled。");
            return result;
        }
        try {
            Map<String, Object> body = post("/api/ai/chat", buildPayload(user, question, history));
            Object dataObj = body == null ? null : body.get("data");
            if (!(dataObj instanceof Map)) {
                log.warn("AI 咨询响应异常 userId={}", userId);
                return result;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) dataObj;
            String source = String.valueOf(data.get("source"));
            String reply = String.valueOf(data.get("answer") == null ? data.get("reply") : data.get("answer"));
            String model = str(data.get("model"));
            if (!"llm".equals(source) && !"kb".equals(source)) {
                source = "KB"; // 兜底标识
            }
            if (reply == null || reply.trim().isEmpty()) {
                return result;
            }
            reply = reply.trim();
            if (reply.length() > 1990) {
                reply = reply.substring(0, 1990);
            }
            // 落库
            AiChat chat = new AiChat();
            chat.setUserId(userId);
            chat.setQuestion(question);
            chat.setAnswer(reply);
            chat.setSource("llm".equals(source) ? "LLM" : "KB");
            chat.setModel("llm".equals(source) ? model : "");
            try {
                aiChatMapper.insert(chat);
            } catch (Exception e) {
                log.warn("AI 咨询落库失败 userId={}: {}", userId, e.getMessage());
            }
            result.put("source", source);
            result.put("reply", reply);
            result.put("model", model);
            result.put("chatId", chat.getChatId());
            return result;
        } catch (Exception e) {
            log.warn("AI 咨询调用失败 userId={}: {}", userId, e.getMessage());
            return result;
        }
    }

    @Override
    public List<AiChat> userHistory(Long userId, int limit) {
        return aiChatMapper.findUserHistory(userId, limit <= 0 ? USER_HISTORY : Math.min(limit, 100));
    }

    @Override
    public PageResult<AiChat> adminPage(String keyword, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<AiChat> list = aiChatMapper.findAdminPage(keyword, offset, pageSize);
        long total = aiChatMapper.countAdmin(keyword);
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    // ==================== 私有方法 ====================

    /**
     * 组装咨询请求体：question + 历史(最近8轮) + 健康摘要 healthContext
     */
    private Map<String, Object> buildPayload(User user, String question, List<Map<String, Object>> history) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userId", user.getUserId());
        payload.put("userName", user.getUserName());
        payload.put("question", question);

        // 历史对话（小程序每次携带最近若干轮）
        List<Map<String, Object>> hist = new ArrayList<>();
        if (history != null) {
            for (Map<String, Object> h : history) {
                String role = str(h.get("role"));
                String content = str(h.get("content")).trim();
                if (("user".equals(role) || "assistant".equals(role)) && !content.isEmpty()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("role", role);
                    m.put("content", content.length() > 500 ? content.substring(0, 500) : content);
                    hist.add(m);
                }
                if (hist.size() >= HISTORY_LIMIT) {
                    break;
                }
            }
        }
        payload.put("history", hist);
        payload.put("healthContext", buildHealthContext(user));
        return payload;
    }

    /**
     * 健康摘要：档案 + 近30天打卡统计 + 最近AI分析（只取摘要字段，脱敏）
     */
    private Map<String, Object> buildHealthContext(User user) {
        Map<String, Object> ctx = new LinkedHashMap<>();
        HealthProfile profile = profileMapper.findByUserId(user.getUserId());
        if (profile != null) {
            Map<String, Object> pf = new LinkedHashMap<>();
            pf.put("bmi", profile.getBmi());
            pf.put("bloodType", profile.getBloodType());
            pf.put("allergy", profile.getAllergy());
            ctx.put("profile", pf);
        } else {
            ctx.put("profile", new LinkedHashMap<>());
        }

        List<HealthRecord> records = recordMapper.findRecent(user.getUserId(), WINDOW_DAYS);
        Map<String, Object> stats = new LinkedHashMap<>();
        if (records != null && !records.isEmpty()) {
            Set<String> dates = new HashSet<>();
            double sleepSum = 0;
            int sleepCnt = 0;
            double stepSum = 0;
            int stepCnt = 0;
            double hrSum = 0;
            int hrCnt = 0;
            Double maxTemp = null;
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
            for (HealthRecord r : records) {
                dates.add(fmt.format(r.getRecordDate()));
                if (r.getSleepHours() != null) {
                    sleepSum += r.getSleepHours();
                    sleepCnt++;
                }
                if (r.getSteps() != null) {
                    stepSum += r.getSteps();
                    stepCnt++;
                }
                if (r.getHeartRate() != null) {
                    hrSum += r.getHeartRate();
                    hrCnt++;
                }
                if (r.getTemperature() != null && (maxTemp == null || r.getTemperature() > maxTemp)) {
                    maxTemp = r.getTemperature();
                }
            }
            stats.put("days", dates.size());
            stats.put("avgSleep", sleepCnt > 0 ? Math.round(sleepSum / sleepCnt * 10) / 10.0 : null);
            stats.put("avgSteps", stepCnt > 0 ? Math.round(stepSum / stepCnt) : null);
            stats.put("avgRestHr", hrCnt > 0 ? Math.round(hrSum / hrCnt) : null);
            stats.put("maxTemp", maxTemp);
        }
        ctx.put("stats", stats);

        AiAnalysis latest = aiAnalysisMapper.findLatestByUser(user.getUserId());
        if (latest != null) {
            Map<String, Object> la = new LinkedHashMap<>();
            la.put("status", latest.getStatus());
            la.put("score", latest.getScore());
            la.put("warnItems", latest.getWarnItems());
            la.put("suggestion", latest.getSuggestion());
            ctx.put("latestAnalysis", la);
        }
        return ctx;
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    // ==================== HTTP 调用 ====================

    private RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(90000); // 大模型生成需要更长时间
        return new RestTemplate(factory);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> post(String path, Object payload) {
        String url = aiServiceUrl + path;
        return restTemplate().postForObject(url, payload, Map.class);
    }
}
