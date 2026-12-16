package com.campus.health.controller;

import com.campus.health.common.AuthUtil;
import com.campus.health.common.PageResult;
import com.campus.health.common.Result;
import com.campus.health.common.UserContext;
import com.campus.health.entity.HealthRecord;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.HealthRecordService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 健康打卡记录控制器
 */
@RestController
@RequestMapping("/record")
public class HealthRecordController {

    @Resource
    private HealthRecordService recordService;
    @Resource
    private UserMapper userMapper;

    /**
     * 健康打卡（今日或补录前7天）
     * POST /api/record/checkin
     */
    @PostMapping("/checkin")
    public Result<HealthRecord> checkIn(@RequestBody HealthRecord record) {
        HealthRecord saved = recordService.checkIn(UserContext.getUserId(), record);
        return Result.success("打卡成功", saved);
    }

    /**
     * 我的健康记录分页查询
     * GET /api/record/page?startDate=&endDate=&type=&isAbnormal=&pageNum=&pageSize=
     */
    @GetMapping("/page")
    public Result<PageResult<HealthRecord>> page(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String isAbnormal,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "15") int pageSize) {
        return Result.success(recordService.pageUserRecords(UserContext.getUserId(),
                startDate, endDate, type, isAbnormal, pageNum, pageSize));
    }

    /**
     * 近N天趋势数据（折线图）
     * GET /api/record/recent?days=7
     */
    @GetMapping("/recent")
    public Result<List<HealthRecord>> recent(@RequestParam(defaultValue = "7") int days) {
        if (days < 1 || days > 30) {
            days = 7;
        }
        return Result.success(recordService.recentRecords(UserContext.getUserId(), days));
    }

    /**
     * 今日打卡状态与最近一条记录
     * GET /api/record/today
     */
    @GetMapping("/today")
    public Result<Map<String, Object>> today() {
        boolean checked = recordService.checkedToday(UserContext.getUserId());
        List<HealthRecord> recent = recordService.recentRecords(UserContext.getUserId(), 7);
        HealthRecord last = recent.isEmpty() ? null : recent.get(recent.size() - 1);
        Map<String, Object> data = new HashMap<>(4);
        data.put("checked", checked);
        data.put("lastRecord", last);
        data.put("recent7", recent);
        return Result.success(data);
    }

    // ==================== 管理端 ====================

    /**
     * 全校健康记录分页（管理员）
     * GET /api/record/admin/page
     */
    @GetMapping("/admin/page")
    public Result<PageResult<HealthRecord>> adminPage(
            @RequestParam(required = false) String userName,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") Date endDate,
            @RequestParam(required = false) String isAbnormal,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "15") int pageSize) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(recordService.pageAdminRecords(userName, startDate, endDate,
                isAbnormal, pageNum, pageSize));
    }
}
