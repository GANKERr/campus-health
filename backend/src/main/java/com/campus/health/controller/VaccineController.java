package com.campus.health.controller;

import com.campus.health.common.AuthUtil;
import com.campus.health.common.PageResult;
import com.campus.health.common.Result;
import com.campus.health.common.UserContext;
import com.campus.health.entity.VaccineRecord;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.VaccineRecordService;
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
import java.util.Map;

/**
 * 疫苗接种记录控制器
 */
@RestController
@RequestMapping("/vaccine")
public class VaccineController {

    @Resource
    private VaccineRecordService vaccineService;
    @Resource
    private UserMapper userMapper;

    /**
     * 我的接种记录
     * GET /api/vaccine/mine
     */
    @GetMapping("/mine")
    public Result<List<VaccineRecord>> mine() {
        return Result.success(vaccineService.listByUser(UserContext.getUserId()));
    }

    // ==================== 管理端 ====================

    /**
     * 登记接种记录（管理员）
     * POST /api/vaccine/admin/add
     */
    @PostMapping("/admin/add")
    public Result<VaccineRecord> add(@RequestBody VaccineRecord record) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success("登记成功", vaccineService.addRecord(record));
    }

    /**
     * 批量登记接种记录（管理员）
     * POST /api/vaccine/admin/batch
     */
    @PostMapping("/admin/batch")
    public Result<Integer> batch(@RequestBody List<VaccineRecord> records) {
        AuthUtil.requireAdmin(userMapper);
        int count = vaccineService.batchAdd(records);
        return Result.success("批量登记成功" + count + "条", count);
    }

    /**
     * 分页查询（管理员）
     * GET /api/vaccine/admin/page
     */
    @GetMapping("/admin/page")
    public Result<PageResult<VaccineRecord>> page(@RequestParam(required = false) String userName,
                                                  @RequestParam(required = false) String vaccineName,
                                                  @RequestParam(defaultValue = "1") int pageNum,
                                                  @RequestParam(defaultValue = "10") int pageSize) {
        AuthUtil.requireAdmin(userMapper);
        return Result.success(vaccineService.pageAdmin(userName, vaccineName, pageNum, pageSize));
    }

    /**
     * 删除记录（管理员）
     * DELETE /api/vaccine/admin/{id}
     */
    @DeleteMapping("/admin/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        AuthUtil.requireAdmin(userMapper);
        vaccineService.delete(id);
        return Result.success("删除成功", null);
    }

    /**
     * 按账号查用户ID（管理员，用于登记时选择人员）
     * GET /api/vaccine/admin/user?account=
     */
    @GetMapping("/admin/user")
    public Result<Map<String, Object>> findByAccount(@RequestParam String account) {
        AuthUtil.requireAdmin(userMapper);
        com.campus.health.entity.User user = userMapper.findByAccount(account);
        if (user == null) {
            return Result.error(404, "未找到该学号/工号对应的用户");
        }
        Map<String, Object> data = new java.util.HashMap<>(4);
        data.put("userId", user.getUserId());
        data.put("userName", user.getUserName());
        data.put("account", user.getAccount());
        return Result.success(data);
    }
}
