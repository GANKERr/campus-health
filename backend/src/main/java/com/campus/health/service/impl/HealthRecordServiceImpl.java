package com.campus.health.service.impl;

import com.campus.health.common.BusinessException;
import com.campus.health.common.PageResult;
import com.campus.health.common.ResultCode;
import com.campus.health.entity.HealthRecord;
import com.campus.health.mapper.HealthRecordMapper;
import com.campus.health.mapper.HealthProfileMapper;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.AiAnalyzeService;
import com.campus.health.service.HealthRecordService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 健康打卡记录服务实现
 */
@Service
public class HealthRecordServiceImpl implements HealthRecordService {

    private static final Logger log = LoggerFactory.getLogger(HealthRecordServiceImpl.class);

    /** 允许补录的天数 */
    private static final int BACKFILL_DAYS = 7;

    /** 打卡后异步 AI 分析线程池（守护线程，不阻塞打卡响应） */
    private static final ExecutorService AI_EXECUTOR = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "ai-async-analyze");
        t.setDaemon(true);
        return t;
    });

    @Resource
    private HealthRecordMapper recordMapper;
    @Resource
    private HealthProfileMapper profileMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private AiAnalyzeService aiAnalyzeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public HealthRecord checkIn(Long userId, HealthRecord record) {
        // 校验健康档案是否完善
        if (profileMapper.findByUserId(userId) == null) {
            throw new BusinessException(ResultCode.PROFILE_REQUIRED);
        }
        Date recordDate = record.getRecordDate() == null ? new Date() : record.getRecordDate();
        // 只允许当天或补录前7天
        Calendar maxDate = Calendar.getInstance();
        maxDate.add(Calendar.DAY_OF_MONTH, 1);
        Calendar minDate = Calendar.getInstance();
        minDate.add(Calendar.DAY_OF_MONTH, -(BACKFILL_DAYS - 1));
        if (recordDate.after(maxDate.getTime()) || recordDate.before(minDate.getTime())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "记录日期不合法，仅支持当天或补录前" + BACKFILL_DAYS + "天");
        }
        // 先做参数校验（含必填项，修复 BUG-003）：必须早于唯一性校验，
        // 否则「当天已打卡」会先命中，导致用户看不到真正的「体温未填」提示
        validateData(record);
        // 当天唯一性
        if (recordMapper.findByUserAndDate(userId, recordDate) != null) {
            throw new BusinessException(ResultCode.RECORD_EXISTS, "该日期已打卡，请勿重复提交");
        }
        record.setUserId(userId);
        record.setRecordDate(recordDate);
        // 规则判定异常
        checkAbnormalRule(record);
        // 插入记录
        // 修复 BUG-006：上面的「当天唯一性校验」是「先查后插」，并发提交时存在竞态窗口
        // —— 多个请求可能同时查不到记录而同时执行 INSERT，后到的撞唯一约束
        // UK_RECORD_USER_DATE(USER_ID, RECORD_DATE) 抛出 ORA-00001，
        // 该异常会冒泡到全局兜底处理器并被误报为 code=500「服务器内部错误」。
        // 这里就地捕获并转换为与串行重复提交完全一致的业务提示（40009）。
        try {
            recordMapper.insert(record);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            // 注：DuplicateKeyException 是 DataIntegrityViolationException 的子类，此处只捕获父类即可
            String detail = e.getMostSpecificCause() == null ? "" : e.getMostSpecificCause().getMessage();
            if (detail != null && detail.contains("UK_RECORD_USER_DATE")) {
                // 真正的「同一天重复打卡」，与串行重复提交返回完全一致的提示
                log.warn("打卡并发冲突，已存在同期记录 userId={}, date={}", userId, recordDate);
                throw new BusinessException(ResultCode.RECORD_EXISTS, "该日期已打卡，请勿重复提交");
            }
            // 其它约束冲突（例如主键冲突）不应被误报为「重复打卡」，交由全局处理器按约束分类
            log.warn("打卡写入约束冲突 userId={}: {}", userId, detail);
            throw e;
        }
        // 事务提交后异步触发 AI 单用户分析（对应规格 UC-04 扩展：异常触发 AI 预警流程）
        triggerAiAnalyzeAfterCommit(userId);
        return record;
    }

    @Override
    public PageResult<HealthRecord> pageUserRecords(Long userId, Date startDate, Date endDate,
                                                    String type, String isAbnormal, int pageNum, int pageSize) {
        validateDateRange(startDate, endDate);
        int offset = (pageNum - 1) * pageSize;
        List<HealthRecord> list = recordMapper.findUserPage(
                userId, startDate, endDate,
                StringUtils.defaultIfBlank(type, null),
                StringUtils.defaultIfBlank(isAbnormal, null), offset, pageSize);
        long total = recordMapper.countUser(userId, startDate, endDate,
                StringUtils.defaultIfBlank(type, null),
                StringUtils.defaultIfBlank(isAbnormal, null));
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    @Override
    public List<HealthRecord> recentRecords(Long userId, int days) {
        return recordMapper.findRecent(userId, days);
    }

    @Override
    public boolean checkedToday(Long userId) {
        return recordMapper.findByUserAndDate(userId, new Date()) != null;
    }

    @Override
    public PageResult<HealthRecord> pageAdminRecords(String userName, Date startDate, Date endDate,
                                                     String isAbnormal, int pageNum, int pageSize) {
        validateDateRange(startDate, endDate);
        int offset = (pageNum - 1) * pageSize;
        List<HealthRecord> list = recordMapper.findAdminPage(
                StringUtils.defaultIfBlank(userName, null), startDate, endDate,
                StringUtils.defaultIfBlank(isAbnormal, null), offset, pageSize);
        long total = recordMapper.countAdmin(
                StringUtils.defaultIfBlank(userName, null), startDate, endDate,
                StringUtils.defaultIfBlank(isAbnormal, null));
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    @Override
    public Map<String, Object> dashboardStat() {
        Map<String, Object> result = new HashMap<>(8);
        Date today = new Date();
        long todayCount = recordMapper.countToday(today);
        long totalCount = recordMapper.countAll();
        long abnormalCount = recordMapper.countAbnormal();
        long userCount = userMapper.count(null, null, null, null);
        // 7天打卡趋势
        List<Map<String, Object>> trend = recordMapper.countByDay(7);
        // 异常指标分布（近30天）
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, -30);
        List<Map<String, Object>> abnormalType = recordMapper.abnormalTypeStat(c.getTime(), today);

        result.put("todayCheckin", todayCount);
        result.put("totalRecords", totalCount);
        result.put("abnormalRecords", abnormalCount);
        result.put("userCount", userCount);
        result.put("trend", trend);
        result.put("abnormalType", abnormalType);

        // 今日打卡率（用户数>0时）
        double rate = userCount > 0 ? Math.round(todayCount * 10000.0 / userCount) / 100.0 : 0;
        result.put("todayRate", rate);
        return result;
    }

    // ==================== AI 异步触发 ====================

    /**
     * 事务提交后触发单用户 AI 分析，避免在打卡事务内发起外部 HTTP 调用
     */
    private void triggerAiAnalyzeAfterCommit(Long userId) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            aiAnalyzeAsync(userId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                aiAnalyzeAsync(userId);
            }
        });
    }

    private void aiAnalyzeAsync(Long userId) {
        AI_EXECUTOR.submit(() -> {
            try {
                aiAnalyzeService.analyzeUser(userId);
            } catch (Exception e) {
                log.warn("打卡后 AI 分析失败 userId={}: {}", userId, e.getMessage());
            }
        });
    }

    // ==================== 私有方法 ====================

    /**
     * 数据合理性校验（需求规格 UC-04）
     */
    /**
     * 校验查询起止日期顺序（修复 BUG-004）
     * 此前未校验日期先后顺序，开始日期晚于结束日期时会静默返回 0 条且无任何提示，
     * 用户无法判断是查询条件有误还是真的没有数据。现明确返回参数错误提示。
     */
    private void validateDateRange(Date startDate, Date endDate) {
        if (startDate == null || endDate == null) {
            return;
        }
        Calendar s = Calendar.getInstance();
        s.setTime(startDate);
        Calendar e = Calendar.getInstance();
        e.setTime(endDate);
        // 只比较年月日，避免时分秒误差导致误判
        if (s.get(Calendar.YEAR) == e.get(Calendar.YEAR)
                && s.get(Calendar.DAY_OF_YEAR) == e.get(Calendar.DAY_OF_YEAR)) {
            return;
        }
        if (s.after(e)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "开始日期不能晚于结束日期");
        }
    }

    private void validateData(HealthRecord record) {
        // 必填指标校验（修复 BUG-003）
        // 此前仅小程序前端拦截，绕过前端直接调接口时体温可为空并以 NULL 落库，
        // 导致趋势图缺值、大屏统计失真。现服务端同步校验，保证数据完整性。
        if (record.getTemperature() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请填写体温");
        }
        if (record.getSteps() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请填写步数");
        }
        if (record.getSleepHours() == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请填写睡眠时长");
        }
        if (record.getTemperature() != null
                && (record.getTemperature() < 35.0 || record.getTemperature() > 42.0)) {
            throw new BusinessException(ResultCode.DATA_ERROR, "体温超出35.0~42.0范围，请核实");
        }
        if (record.getSteps() != null && (record.getSteps() < 0 || record.getSteps() > 100000)) {
            throw new BusinessException(ResultCode.DATA_ERROR, "步数需在0~100000之间");
        }
        if (record.getSleepHours() != null && (record.getSleepHours() < 0 || record.getSleepHours() > 24)) {
            throw new BusinessException(ResultCode.DATA_ERROR, "睡眠时长需在0~24小时之间");
        }
        if (record.getHeartRate() != null && (record.getHeartRate() < 30 || record.getHeartRate() > 250)) {
            throw new BusinessException(ResultCode.DATA_ERROR, "心率需在30~250次/分之间");
        }
        if (record.getSbp() != null && (record.getSbp() < 60 || record.getSbp() > 260)) {
            throw new BusinessException(ResultCode.DATA_ERROR, "收缩压需在60~260mmHg之间");
        }
        if (record.getDbp() != null && (record.getDbp() < 30 || record.getDbp() > 160)) {
            throw new BusinessException(ResultCode.DATA_ERROR, "舒张压需在30~160mmHg之间");
        }
        if (record.getSbp() != null && record.getDbp() != null && record.getSbp() <= record.getDbp()) {
            throw new BusinessException(ResultCode.DATA_ERROR, "收缩压应大于舒张压");
        }
        if (StringUtils.length(record.getRemark()) > 200) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "备注最大200字符");
        }
    }

    /**
     * 健康异常规则判定（对应需求 AI分析规则，此处以规则引擎实现，AI部分搁置）
     */
    private void checkAbnormalRule(HealthRecord record) {
        List<String> descs = new ArrayList<>();
        // 体温：≥37.3 预警
        if (record.getTemperature() != null && record.getTemperature() >= 37.3) {
            descs.add("体温" + formatDouble(record.getTemperature()) + "℃偏高");
        }
        // 心率：<50 或 >120 异常
        if (record.getHeartRate() != null && (record.getHeartRate() < 50 || record.getHeartRate() > 120)) {
            descs.add("心率" + record.getHeartRate() + "次/分异常");
        }
        // 睡眠：<5小时 不足
        if (record.getSleepHours() != null && record.getSleepHours() < 5) {
            descs.add("睡眠时长" + formatDouble(record.getSleepHours()) + "小时不足");
        }
        // 步数：<500 过低
        if (record.getSteps() != null && record.getSteps() < 500) {
            descs.add("步数" + record.getSteps() + "过低");
        }
        // 血压：收缩压>140 或 舒张压>90
        if ((record.getSbp() != null && record.getSbp() > 140)
                || (record.getDbp() != null && record.getDbp() > 90)) {
            descs.add("血压偏高(" + record.getSbp() + "/" + record.getDbp() + "mmHg)");
        }
        if (!descs.isEmpty()) {
            record.setIsAbnormal("1");
            record.setAbnormalDesc(StringUtils.join(descs, "；"));
        } else {
            record.setIsAbnormal("0");
        }
    }

    private String formatDouble(Double d) {
        return new java.text.DecimalFormat("0.0").format(d);
    }
}
