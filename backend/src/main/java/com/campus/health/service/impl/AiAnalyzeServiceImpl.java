package com.campus.health.service.impl;

import com.campus.health.common.PageResult;
import com.campus.health.entity.AiAnalysis;
import com.campus.health.entity.HealthProfile;
import com.campus.health.entity.HealthRecord;
import com.campus.health.entity.User;
import com.campus.health.mapper.AiAnalysisMapper;
import com.campus.health.mapper.HealthProfileMapper;
import com.campus.health.mapper.HealthRecordMapper;
import com.campus.health.mapper.NoticeMapper;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.AiAnalyzeService;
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
 * AI 健康分析服务实现
 * 流程：组装特征 → 调 Python /api/ai/analyze 或 /batch-analyze → 结果落 T_AI_ANALYSIS →
 *      状态非正常 → 写 HEALTH_WARNING 站内消息（异常级同步管理员）
 */
@Service
public class AiAnalyzeServiceImpl implements AiAnalyzeService {

    private static final Logger log = LoggerFactory.getLogger(AiAnalyzeServiceImpl.class);

    /** 最近 N 天特征回看窗口 */
    private static final int WINDOW_DAYS = 30;
    /** 最少有效数据天数 */
    private static final int MIN_DAYS = 7;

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
    private NoticeMapper noticeMapper;
    @Resource
    private AiAnalysisMapper aiAnalysisMapper;

    @Override
    public boolean isAiEnabled() {
        return aiEnabled;
    }

    // ==================== 对外操作 ====================

    @Override
    public boolean analyzeUser(Long userId) {
        if (!aiEnabled) {
            return false;
        }
        User user = userMapper.findById(userId);
        if (user == null || "ADMIN".equals(user.getRole())) {
            return false;
        }
        Map<String, Object> payload = buildPayload(user);
        if (payload == null) {
            return false;
        }
        try {
            Map<String, Object> body = post("/api/ai/analyze", payload);
            Object dataObj = body == null ? null : body.get("data");
            if (!(dataObj instanceof Map)) {
                log.warn("AI 单用户分析响应异常 userId={}", userId);
                return false;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> data = (Map<String, Object>) dataObj;
            if (Boolean.TRUE.equals(data.get("insufficient"))) {
                return false;
            }
            persistAndNotify(user, data, false);
            return true;
        } catch (Exception e) {
            log.warn("AI 单用户分析失败 userId={}: {}", userId, e.getMessage());
            return false;
        }
    }

    @Override
    public Map<String, Object> batchAnalyzeAll() {
        Map<String, Object> result = new HashMap<>(8);
        if (!aiEnabled) {
            result.put("ok", false);
            result.put("message", "AI 服务未启用（ai.service.enabled=false）");
            return result;
        }
        // 全校在用的非管理员用户
        List<User> users = userMapper.findPage(null, null, null, "1", 0, 10000);
        List<Map<String, Object>> payloads = new ArrayList<>();
        Map<Long, User> userMap = new HashMap<>();
        for (User u : users) {
            if ("ADMIN".equals(u.getRole())) {
                continue;
            }
            Map<String, Object> p = buildPayload(u);
            if (p != null) {
                payloads.add(p);
                userMap.put(u.getUserId(), u);
            }
        }
        if (payloads.isEmpty()) {
            result.put("ok", true);
            result.put("message", "无可分析用户（需近7天以上打卡记录）");
            result.put("total", 0);
            return result;
        }
        try {
            Map<String, Object> body = post("/api/ai/batch-analyze", Map.of("users", payloads));
            Object dataObj = body == null ? null : body.get("data");
            List<Map<String, Object>> items = new ArrayList<>();
            if (dataObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> data = (Map<String, Object>) dataObj;
                Object results = data.get("results");
                if (results instanceof List) {
                    for (Object o : (List<?>) results) {
                        if (o instanceof Map) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> m = (Map<String, Object>) o;
                            items.add(m);
                        }
                    }
                }
            }
            int normal = 0, warning = 0, abnormal = 0, insufficient = 0, failed = 0;
            List<String> abnormalUsers = new ArrayList<>();
            for (Map<String, Object> data : items) {
                Object uidObj = data.get("userId");
                if (uidObj == null) {
                    failed++;
                    continue;
                }
                Long uid = Long.valueOf(String.valueOf(uidObj));
                User user = userMap.get(uid);
                if (user == null) {
                    failed++;
                    continue;
                }
                if (Boolean.TRUE.equals(data.get("insufficient"))) {
                    insufficient++;
                    continue;
                }
                if (persistAndNotify(user, data, true)) {
                    String status = String.valueOf(data.get("status"));
                    if ("ABNORMAL".equals(status)) {
                        abnormal++;
                        abnormalUsers.add(user.getUserName() + "(" + user.getAccount() + ")");
                    } else if ("WARNING".equals(status)) {
                        warning++;
                    } else {
                        normal++;
                    }
                } else {
                    failed++;
                }
            }
            // 存在异常时给管理员发汇总
            if (!abnormalUsers.isEmpty()) {
                notifyAdmins("AI 健康异常通知（管理员）",
                        "本次 AI 全校健康分析发现 " + abnormalUsers.size() + " 位用户健康状态异常，请及时关注："
                                + String.join("、", abnormalUsers) + "。详情请登录管理后台查看「AI 模型管理-预警日志」。");
            }
            int total = normal + warning + abnormal + insufficient + failed;
            result.put("ok", true);
            result.put("message", "批量分析完成");
            result.put("total", total);
            result.put("normal", normal);
            result.put("warning", warning);
            result.put("abnormal", abnormal);
            result.put("insufficient", insufficient);
            result.put("failed", failed);
            return result;
        } catch (Exception e) {
            log.warn("AI 全校批量分析失败: {}", e.getMessage());
            result.put("ok", false);
            result.put("message", "AI 服务调用失败：" + e.getMessage());
            return result;
        }
    }

    @Override
    public AiAnalysis latestAnalysis(Long userId) {
        return aiAnalysisMapper.findLatestByUser(userId);
    }

    @Override
    public List<AiAnalysis> userHistory(Long userId, int limit) {
        return aiAnalysisMapper.findUserHistory(userId, limit);
    }

    @Override
    public PageResult<AiAnalysis> adminPage(String status, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<AiAnalysis> list = aiAnalysisMapper.findAdminPage(status, offset, pageSize);
        long total = aiAnalysisMapper.countAdmin(status);
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    @Override
    public Map<String, Object> summaryByDays(int days) {
        List<Map<String, Object>> rows = aiAnalysisMapper.countByStatusSince(days);
        long normal = 0, warning = 0, abnormal = 0;
        for (Map<String, Object> row : rows) {
            String status = String.valueOf(row.get("status"));
            long cnt = ((Number) row.get("cnt")).longValue();
            if ("NORMAL".equals(status)) {
                normal = cnt;
            } else if ("WARNING".equals(status)) {
                warning = cnt;
            } else if ("ABNORMAL".equals(status)) {
                abnormal = cnt;
            }
        }
        long total = normal + warning + abnormal;
        Map<String, Object> result = new HashMap<>(6);
        result.put("days", days);
        result.put("total", total);
        result.put("normal", normal);
        result.put("warning", warning);
        result.put("abnormal", abnormal);
        result.put("abnormalRate", total > 0 ? Math.round(abnormal * 10000.0 / total) / 100.0 : 0);
        return result;
    }

    @Override
    public Map<String, Object> modelInfo() {
        Map<String, Object> result = new HashMap<>(6);
        result.put("enabled", aiEnabled);
        result.put("serviceUrl", aiServiceUrl);
        if (!aiEnabled) {
            result.put("status", "DISABLED");
            result.put("message", "AI 服务未启用（jdbc.properties 中 ai.service.enabled=false）");
            return result;
        }
        try {
            Map<String, Object> body = get("/api/ai/model");
            Object data = body == null ? null : body.get("data");
            if (data instanceof Map) {
                result.put("status", "UP");
                @SuppressWarnings("unchecked")
                Map<String, Object> d = (Map<String, Object>) data;
                result.putAll(d);
            } else {
                result.put("status", "DOWN");
                result.put("message", "AI 服务无法访问：" + aiServiceUrl);
            }
        } catch (Exception e) {
            result.put("status", "DOWN");
            result.put("message", "AI 服务无法访问：" + e.getMessage());
        }
        return result;
    }

    // ==================== 私有方法 ====================

    /**
     * 组装单用户分析请求体。有效打卡天数不足 MIN_DAYS 返回 null（跳过）。
     */
    private Map<String, Object> buildPayload(User user) {
        List<HealthRecord> records = recordMapper.findRecent(user.getUserId(), WINDOW_DAYS);
        if (records == null || records.size() < MIN_DAYS) {
            return null;
        }
        // 按天去重计数，确保是 MIN_DAYS 个不同日期
        Set<String> dates = new HashSet<>();
        for (HealthRecord r : records) {
            dates.add(new SimpleDateFormat("yyyy-MM-dd").format(r.getRecordDate()));
        }
        if (dates.size() < MIN_DAYS) {
            return null;
        }
        HealthProfile profile = profileMapper.findByUserId(user.getUserId());

        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd");
        List<Map<String, Object>> recList = new ArrayList<>();
        for (HealthRecord r : records) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("recordDate", r.getRecordDate() == null ? null : fmt.format(r.getRecordDate()));
            m.put("temperature", r.getTemperature());
            m.put("steps", r.getSteps());
            m.put("sleepHours", r.getSleepHours());
            m.put("heartRate", r.getHeartRate());
            m.put("sbp", r.getSbp());
            m.put("dbp", r.getDbp());
            recList.add(m);
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("userId", user.getUserId());
        payload.put("userName", user.getUserName());
        if (profile != null) {
            Map<String, Object> pf = new LinkedHashMap<>();
            pf.put("height", profile.getHeight());
            pf.put("weight", profile.getWeight());
            pf.put("bmi", profile.getBmi());
            payload.put("profile", pf);
        } else {
            payload.put("profile", new LinkedHashMap<>());
        }
        payload.put("records", recList);
        return payload;
    }

    /**
     * 落库 + 站内预警。返回 true 表示成功生成/更新一条分析。
     * 注：先删后插覆盖当日结果（表上有唯一索引 UK_AI_USER_DATE），单用户场景并发量低可接受。
     */
    public boolean persistAndNotify(User user, Map<String, Object> data, boolean batch) {
        try {
            Date analyzeDate = parseDate(String.valueOf(data.get("analysisDate")));
            String status = String.valueOf(data.get("status"));
            Double score = data.get("score") instanceof Number
                    ? ((Number) data.get("score")).doubleValue() : null;
            String warnItems = str(data.get("warnItems"));
            String suggestion = str(data.get("suggestion"));
            String modelVersion = str(data.get("modelVersion"));

            AiAnalysis prev = aiAnalysisMapper.findByUserAndDate(user.getUserId(), analyzeDate);
            aiAnalysisMapper.deleteByUserDate(user.getUserId(), analyzeDate);

            AiAnalysis entity = new AiAnalysis();
            entity.setUserId(user.getUserId());
            entity.setAnalyzeDate(analyzeDate);
            entity.setStatus(status);
            entity.setScore(score);
            entity.setWarnItems(warnItems);
            entity.setSuggestion(suggestion);
            entity.setModelVersion(modelVersion);
            aiAnalysisMapper.insert(entity);

            // 预警消息：同一天已有同状态记录不再重复打扰；状态升级或新的一天则推送
            boolean isAbnormal = "ABNORMAL".equals(status);
            boolean isWarning = "WARNING".equals(status);
            if ((isAbnormal || isWarning)
                    && (prev == null || !status.equals(prev.getStatus()))) {
                pushUserNotice(user, status, score, warnItems, suggestion);
                if (isAbnormal && !batch) {
                    notifyAdmins("AI 健康异常通知（管理员）",
                            "用户 " + user.getUserName() + "(" + user.getAccount() + ") AI 健康分析为【异常】，"
                                    + "健康评分 " + score + " 分。预警项：" + warnItems);
                }
            }
            return true;
        } catch (Exception e) {
            log.warn("AI 结果落库失败 userId={}: {}", user.getUserId(), e.getMessage());
            return false;
        }
    }

    private void pushUserNotice(User user, String status, Double score, String warnItems, String suggestion) {
        String statusCn = "ABNORMAL".equals(status) ? "异常" : "预警";
        String title = "ABNORMAL".equals(status) ? "健康异常预警" : "健康预警提醒";
        StringBuilder content = new StringBuilder("AI 健康分析：您的健康状态为【")
                .append(statusCn).append("】，健康评分 ").append(score).append(" 分。");
        if (warnItems != null && !warnItems.isEmpty()) {
            content.append("需关注：").append(warnItems).append("。");
        }
        if (suggestion != null && !suggestion.isEmpty()) {
            content.append("建议：").append(suggestion);
        }
        if (content.length() > 900) {
            content.setLength(900);
        }
        try {
            noticeMapper.batchInsert(user.getUserId(), "HEALTH_WARNING", title, content.toString());
        } catch (Exception e) {
            log.warn("AI 预警消息写入失败 userId={}: {}", user.getUserId(), e.getMessage());
        }
    }

    private void notifyAdmins(String title, String content) {
        List<User> admins = userMapper.findPage(null, null, "ADMIN", "1", 0, 100);
        for (User admin : admins) {
            try {
                noticeMapper.batchInsert(admin.getUserId(), "HEALTH_WARNING", title, content);
            } catch (Exception e) {
                log.warn("管理员预警通知写入失败 adminId={}: {}", admin.getUserId(), e.getMessage());
            }
        }
    }

    private Date parseDate(String s) {
        try {
            return new SimpleDateFormat("yyyy-MM-dd").parse(s);
        } catch (Exception e) {
            return new Date();
        }
    }

    private String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    // ==================== HTTP 调用 ====================

    private RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(20000);
        return new RestTemplate(factory);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> post(String path, Object payload) {
        String url = aiServiceUrl + path;
        Map<String, Object> resp = restTemplate().postForObject(url, payload, Map.class);
        return resp;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> get(String path) {
        String url = aiServiceUrl + path;
        Map<String, Object> resp = restTemplate().getForObject(url, Map.class);
        return resp;
    }
}
