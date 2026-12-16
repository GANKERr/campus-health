package com.campus.health.controller;

import com.campus.health.common.PageResult;
import com.campus.health.common.Result;
import com.campus.health.common.UserContext;
import com.campus.health.entity.Notice;
import com.campus.health.service.NoticeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

/**
 * 站内消息控制器
 */
@RestController
@RequestMapping("/notice")
public class NoticeController {

    @Resource
    private NoticeService noticeService;

    /**
     * 我的消息分页
     * GET /api/notice/page
     */
    @GetMapping("/page")
    public Result<PageResult<Notice>> page(@RequestParam(defaultValue = "1") int pageNum,
                                           @RequestParam(defaultValue = "15") int pageSize) {
        return Result.success(noticeService.pageByUser(UserContext.getUserId(), pageNum, pageSize));
    }

    /**
     * 未读消息数量
     * GET /api/notice/unread
     */
    @GetMapping("/unread")
    public Result<Map<String, Object>> unread() {
        Map<String, Object> data = new HashMap<>(2);
        data.put("count", noticeService.countUnread(UserContext.getUserId()));
        return Result.success(data);
    }

    /**
     * 标记单条已读
     * POST /api/notice/read
     */
    @PostMapping("/read")
    public Result<Void> markRead(@RequestBody Map<String, Object> params) {
        Long noticeId = Long.valueOf(params.get("noticeId").toString());
        noticeService.markRead(noticeId, UserContext.getUserId());
        return Result.success("success", null);
    }

    /**
     * 全部已读
     * POST /api/notice/read-all
     */
    @PostMapping("/read-all")
    public Result<Void> markAllRead() {
        noticeService.markAllRead(UserContext.getUserId());
        return Result.success("success", null);
    }
}
