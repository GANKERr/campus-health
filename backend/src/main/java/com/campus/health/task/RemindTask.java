package com.campus.health.task;

import com.campus.health.mapper.NoticeMapper;
import com.campus.health.mapper.HealthRecordMapper;
import com.campus.health.mapper.UserMapper;
import com.campus.health.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * 定时提醒任务
 * 对应需求 UC-15 定时提醒服务
 */
@Component
public class RemindTask {

    private static final Logger log = LoggerFactory.getLogger(RemindTask.class);

    @Resource
    private UserMapper userMapper;
    @Resource
    private HealthRecordMapper recordMapper;
    @Resource
    private NoticeMapper noticeMapper;

    /**
     * 每日早上 8:00 向未打卡用户推送健康数据录入提醒（站内消息）
     * 注：微信模板消息推送需微信平台权限，本系统以站内消息替代实现
     */
    @Scheduled(cron = "0 0 8 * * ?")
    public void checkinRemind() {
        log.info("定时任务开始：未打卡用户健康打卡提醒");
        Date today = new Date();
        // 查询所有非管理员用户
        List<User> users = userMapper.findPage(null, null, null, "1", 0, 10000);
        int count = 0;
        for (User user : users) {
            if ("ADMIN".equals(user.getRole())) {
                continue;
            }
            if (recordMapper.findByUserAndDate(user.getUserId(), today) == null) {
                noticeMapper.batchInsert(user.getUserId(), "SYSTEM",
                        "健康打卡提醒",
                        "您好，您今天还未完成健康打卡，请于今日20:00前进入小程序完成健康数据录入，感谢配合！");
                count++;
            }
        }
        log.info("定时任务结束：共推送 {} 条打卡提醒", count);
    }

    /**
     * 每日凌晨 2:00 清理过期登录锁定（超出锁定时间自动解锁）
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void clearExpiredLock() {
        log.info("定时任务开始：清理过期登录锁定");
        Calendar c = Calendar.getInstance();
        c.add(Calendar.MINUTE, -30);
        // 锁定时间早于30分钟前的账号自动解除锁定
        userMapper.clearExpiredLock(c.getTime());
        log.info("定时任务结束：过期锁定已清理");
    }
}
