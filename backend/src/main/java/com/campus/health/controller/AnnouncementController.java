package com.campus.health.controller;

import com.campus.health.common.AuthUtil;
import com.campus.health.common.PageResult;
import com.campus.health.common.Result;
import com.campus.health.common.UserContext;
import com.campus.health.entity.Announcement;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.AnnouncementService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 系统公告控制器
 */
@RestController
@RequestMapping("/announcement")
public class AnnouncementController {

    @Resource
    private AnnouncementService announcementService;
    @Resource
    private UserMapper userMapper;

    /**
     * 已发布公告列表（用户端）
     * GET /api/announcement/list?limit=10
     */
    @GetMapping("/list")
    public Result<List<Announcement>> list(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(announcementService.listPublished(limit));
    }

    // ==================== 管理端 ====================

    /**
     * 分页查询（管理员）
     * GET /api/announcement/admin/page
     */
    @GetMapping("/admin/page")
    public Result<PageResult<Announcement>> page(@RequestParam(required = false) String title,
                                                 @RequestParam(defaultValue = "1") int pageNum,
                                                 @RequestParam(defaultValue = "10") int pageSize) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(announcementService.pageAdmin(title, pageNum, pageSize));
    }

    /**
     * 发布公告（管理员）
     * POST /api/announcement/admin/add
     */
    @PostMapping("/admin/add")
    public Result<Announcement> publish(@RequestBody Announcement announcement) {
        AuthUtil.requireAdmin(userMapper);
        com.campus.health.entity.User publisher = userMapper.findById(UserContext.getUserId());
        announcement.setPublisher(publisher == null ? "管理员" : publisher.getUserName());
        return Result.success("发布成功", announcementService.publish(announcement));
    }

    /**
     * 修改公告（管理员）
     * PUT /api/announcement/admin/update
     */
    @PutMapping("/admin/update")
    public Result<Void> update(@RequestBody Announcement announcement) {
        AuthUtil.requireAdmin(userMapper);
        announcementService.update(announcement);
        return Result.success("修改成功", null);
    }

    /**
     * 上架/下架（管理员）
     * POST /api/announcement/admin/status
     */
    @PostMapping("/admin/status")
    public Result<Void> changeStatus(@RequestBody Map<String, Object> params) {
        AuthUtil.requireAdmin(userMapper);
        Long id = Long.valueOf(params.get("announcementId").toString());
        String status = String.valueOf(params.get("status"));
        announcementService.changeStatus(id, status);
        return Result.success(status.equals("1") ? "已上架" : "已下架", null);
    }

    /**
     * 删除公告（管理员）
     * DELETE /api/announcement/admin/{id}
     */
    @DeleteMapping("/admin/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        AuthUtil.requireAdmin(userMapper);
        announcementService.delete(id);
        return Result.success("删除成功", null);
    }
}
