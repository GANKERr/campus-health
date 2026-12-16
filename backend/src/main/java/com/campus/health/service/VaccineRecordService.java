package com.campus.health.service;

import com.campus.health.common.PageResult;
import com.campus.health.entity.VaccineRecord;

import java.util.List;

/**
 * 疫苗接种记录服务接口
 */
public interface VaccineRecordService {

    /** 管理员登记接种记录 */
    VaccineRecord addRecord(VaccineRecord record);

    /** 批量登记 */
    int batchAdd(List<VaccineRecord> records);

    /** 用户查询个人接种记录 */
    List<VaccineRecord> listByUser(Long userId);

    /** 管理端分页查询 */
    PageResult<VaccineRecord> pageAdmin(String userName, String vaccineName, int pageNum, int pageSize);

    /** 管理员删除记录 */
    void delete(Long vaccineId);
}
