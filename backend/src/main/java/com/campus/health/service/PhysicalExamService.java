package com.campus.health.service;

import com.campus.health.common.PageResult;
import com.campus.health.entity.PhysicalExam;

import java.util.List;

/**
 * 体检记录服务接口
 */
public interface PhysicalExamService {

    /** 用户查询体检记录（含明细） */
    List<PhysicalExam> listByUser(Long userId);

    /** 管理端分页查询 */
    PageResult<PhysicalExam> pageAdmin(String userName, Integer examYear, int pageNum, int pageSize);

    /** 管理员新增体检记录（含明细） */
    PhysicalExam addExam(PhysicalExam exam);

    /** 管理员删除 */
    void delete(Long examId);
}
