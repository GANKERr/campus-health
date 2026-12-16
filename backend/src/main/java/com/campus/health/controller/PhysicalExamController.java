package com.campus.health.controller;

import com.campus.health.common.AuthUtil;
import com.campus.health.common.PageResult;
import com.campus.health.common.Result;
import com.campus.health.common.UserContext;
import com.campus.health.entity.PhysicalExam;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.PhysicalExamService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 体检记录控制器
 */
@RestController
@RequestMapping("/physical")
public class PhysicalExamController {

    @Resource
    private PhysicalExamService examService;
    @Resource
    private UserMapper userMapper;

    /**
     * 我的体检记录（含明细）
     * GET /api/physical/mine
     */
    @GetMapping("/mine")
    public Result<List<PhysicalExam>> mine() {
        return Result.success(examService.listByUser(UserContext.getUserId()));
    }

    // ==================== 管理端 ====================

    /**
     * 新增体检记录（管理员）
     * POST /api/physical/admin/add
     */
    @PostMapping("/admin/add")
    public Result<PhysicalExam> add(@RequestBody PhysicalExam exam) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success("新增成功", examService.addExam(exam));
    }

    /**
     * 分页查询（管理员）
     * GET /api/physical/admin/page
     */
    @GetMapping("/admin/page")
    public Result<PageResult<PhysicalExam>> page(@RequestParam(required = false) String userName,
                                                 @RequestParam(required = false) Integer examYear,
                                                 @RequestParam(defaultValue = "1") int pageNum,
                                                 @RequestParam(defaultValue = "10") int pageSize) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(examService.pageAdmin(userName, examYear, pageNum, pageSize));
    }

    /**
     * 删除体检记录（管理员）
     * DELETE /api/physical/admin/{id}
     */
    @DeleteMapping("/admin/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        AuthUtil.requireAdmin(userMapper);
        examService.delete(id);
        return Result.success("删除成功", null);
    }
}
