package com.campus.health.service.impl;

import com.campus.health.mapper.AnnouncementMapper;
import com.campus.health.mapper.HealthRecordMapper;
import com.campus.health.mapper.PhysicalExamMapper;
import com.campus.health.mapper.UserMapper;
import com.campus.health.mapper.VaccineRecordMapper;
import com.campus.health.service.StatService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 健康大屏统计服务实现
 */
@Service
public class StatServiceImpl implements StatService {

    @Resource
    private UserMapper userMapper;
    @Resource
    private HealthRecordMapper recordMapper;
    @Resource
    private VaccineRecordMapper vaccineMapper;
    @Resource
    private PhysicalExamMapper examMapper;
    @Resource
    private AnnouncementMapper announcementMapper;

    @Override
    public Map<String, Object> dashboard() {
        Map<String, Object> result = new HashMap<>(16);
        Date today = new Date();

        // 用户统计
        long studentCount = 0;
        long staffCount = 0;
        long adminCount = 0;
        List<Map<String, Object>> roleStat = userMapper.countByRole();
        for (Map<String, Object> row : roleStat) {
            String role = String.valueOf(row.get("role"));
            long cnt = ((Number) row.get("cnt")).longValue();
            if ("STUDENT".equals(role)) {
                studentCount = cnt;
            } else if ("STAFF".equals(role)) {
                staffCount = cnt;
            } else if ("ADMIN".equals(role)) {
                adminCount = cnt;
            }
        }
        result.put("studentCount", studentCount);
        result.put("staffCount", staffCount);
        result.put("adminCount", adminCount);
        result.put("userCount", studentCount + staffCount + adminCount);

        // 打卡统计
        long todayCheckin = recordMapper.countToday(today);
        long totalRecords = recordMapper.countAll();
        long abnormalRecords = recordMapper.countAbnormal();
        result.put("todayCheckin", todayCheckin);
        result.put("totalRecords", totalRecords);
        result.put("abnormalRecords", abnormalRecords);

        // 疫苗、体检、公告数
        result.put("vaccineCount", vaccineMapper.countAll());
        result.put("examCount", examMapper.countAll());
        result.put("announcementCount", announcementMapper.countAdmin(null));

        // 7天打卡趋势
        result.put("trend", recordMapper.countByDay(7));

        // 异常指标分布（近30天）
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, -30);
        result.put("abnormalType", recordMapper.abnormalTypeStat(c.getTime(), today));

        // 今日打卡率
        double rate = (studentCount + staffCount) > 0
                ? Math.round(todayCheckin * 10000.0 / (studentCount + staffCount)) / 100.0 : 0;
        result.put("todayRate", rate);
        return result;
    }
}
