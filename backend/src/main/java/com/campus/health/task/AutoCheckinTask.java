package com.campus.health.task;

import com.campus.health.entity.HealthRecord;
import com.campus.health.entity.User;
import com.campus.health.mapper.HealthRecordMapper;
import com.campus.health.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 健康打卡自动补录任务
 *
 * 若用户在当天结束前仍未打卡，则自动生成一条数值合理的健康记录，
 * 保证健康数据的连续性（便于趋势分析、AI 健康评估等功能有稳定数据源）。
 *
 * 开关：jdbc.properties 中 task.autoCheckinEnabled（默认为 true，设为 false 可关闭）。
 */
@Component
public class AutoCheckinTask {

    private static final Logger log = LoggerFactory.getLogger(AutoCheckinTask.class);

    /**
     * 回溯天数：1 表示只补「当天」；
     * 如需在系统停机后补齐最近若干天，可把该值调大（例如 7）。
     */
    private static final int LOOKBACK_DAYS = 1;

    @Value("${task.autoCheckinEnabled:true}")
    private boolean enabled;

    @Resource
    private UserMapper userMapper;

    @Resource
    private HealthRecordMapper recordMapper;

    /**
     * 每日 22:00 检查当天打卡情况，为未打卡用户自动补录一条记录。
     * 放在 22:00 是为了给用户留出整个白天的主动打卡时间。
     */
    @Scheduled(cron = "0 0 22 * * ?")
    public void autoFillToday() {
        if (!enabled) {
            log.info("自动补录任务已关闭（task.autoCheckinEnabled=false），本次跳过");
            return;
        }
        log.info("定时任务开始：健康打卡自动补录");
        int filled = 0;
        List<User> users = userMapper.findPage(null, null, null, "1", 0, 10000);
        for (User user : users) {
            if ("ADMIN".equals(user.getRole())) {
                continue;
            }
            for (int i = LOOKBACK_DAYS - 1; i >= 0; i--) {
                Date date = dayBefore(i);
                // 已有当天记录则跳过，保证不会重复补录
                if (recordMapper.findByUserAndDate(user.getUserId(), date) != null) {
                    continue;
                }
                recordMapper.insert(buildRecord(user.getUserId(), date));
                filled++;
            }
        }
        log.info("定时任务结束：共自动补录 {} 条健康记录", filled);
    }

    /** 取 N 天前的零点时刻（只保留日期部分） */
    private Date dayBefore(int days) {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, -days);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    /** 生成一条合理的健康数据；约 8% 概率出现轻微异常，让数据保持自然起伏 */
    private HealthRecord buildRecord(Long userId, Date date) {
        ThreadLocalRandom r = ThreadLocalRandom.current();

        double temperature = round1(36.2 + r.nextDouble(0, 0.6));   // 36.2 ~ 36.8 ℃
        double sleepHours = round1(6.5 + r.nextDouble(0, 1.5));     // 6.5 ~ 8.0 h
        int steps = r.nextInt(6000, 12601);                         // 6000 ~ 12600 步
        int heartRate = r.nextInt(70, 83);                          // 70 ~ 82 次/分
        int sbp = r.nextInt(110, 121);                              // 110 ~ 120 mmHg
        int dbp = r.nextInt(70, 81);                                // 70 ~ 80 mmHg

        String remark = "日常打卡";
        String isAbnormal = "0";
        String abnormalDesc = null;

        if (r.nextInt(100) < 8) {
            if (r.nextBoolean()) {
                sleepHours = 5.0;
                heartRate = 102;
                remark = "熬夜复习";
                isAbnormal = "1";
                abnormalDesc = "睡眠不足，建议保证6-9小时睡眠";
            } else {
                temperature = 37.6;
                remark = "感觉有些发热";
                isAbnormal = "1";
                abnormalDesc = "体温偏高，建议多饮水并观察";
            }
        }

        HealthRecord rec = new HealthRecord();
        rec.setUserId(userId);
        rec.setRecordDate(date);
        rec.setTemperature(temperature);
        rec.setSleepHours(sleepHours);
        rec.setSteps(steps);
        rec.setHeartRate(heartRate);
        rec.setSbp(sbp);
        rec.setDbp(dbp);
        rec.setRemark(remark);
        rec.setIsAbnormal(isAbnormal);
        rec.setAbnormalDesc(abnormalDesc);
        rec.setCreateTime(new Date());
        return rec;
    }

    private double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
