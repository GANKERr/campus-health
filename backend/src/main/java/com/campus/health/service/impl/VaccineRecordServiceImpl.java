package com.campus.health.service.impl;

import com.campus.health.common.BusinessException;
import com.campus.health.common.PageResult;
import com.campus.health.common.ResultCode;
import com.campus.health.entity.VaccineRecord;
import com.campus.health.mapper.UserMapper;
import com.campus.health.mapper.VaccineRecordMapper;
import com.campus.health.service.VaccineRecordService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * 疫苗接种记录服务实现
 */
@Service
public class VaccineRecordServiceImpl implements VaccineRecordService {

    @Resource
    private VaccineRecordMapper vaccineMapper;
    @Resource
    private UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VaccineRecord addRecord(VaccineRecord record) {
        validate(record);
        checkDuplicate(record);
        vaccineMapper.insert(record);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int batchAdd(List<VaccineRecord> records) {
        if (records == null || records.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (VaccineRecord record : records) {
            validate(record);
            if (vaccineMapper.findByUnique(record.getUserId(), record.getVaccineName(), record.getDoseNum()) != null) {
                throw new BusinessException(ResultCode.RECORD_EXISTS,
                        "用户" + record.getUserId() + "的" + record.getVaccineName() + "第"
                                + record.getDoseNum() + "剂次已存在");
            }
            vaccineMapper.insert(record);
            count++;
        }
        return count;
    }

    @Override
    public List<VaccineRecord> listByUser(Long userId) {
        return vaccineMapper.findByUserId(userId);
    }

    @Override
    public PageResult<VaccineRecord> pageAdmin(String userName, String vaccineName, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<VaccineRecord> list = vaccineMapper.findAdminPage(
                StringUtils.defaultIfBlank(userName, null),
                StringUtils.defaultIfBlank(vaccineName, null), offset, pageSize);
        long total = vaccineMapper.countAdmin(
                StringUtils.defaultIfBlank(userName, null),
                StringUtils.defaultIfBlank(vaccineName, null));
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    @Override
    public void delete(Long vaccineId) {
        vaccineMapper.deleteById(vaccineId);
    }

    // ==================== 私有方法 ====================

    private void validate(VaccineRecord record) {
        if (record.getUserId() == null || userMapper.findById(record.getUserId()) == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "接种人员不存在");
        }
        if (StringUtils.isBlank(record.getVaccineName()) || record.getVaccineName().length() > 100) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "疫苗名称不合法");
        }
        if (StringUtils.isBlank(record.getBatchNo()) || record.getBatchNo().length() > 50) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "批次号不合法");
        }
        if (record.getDoseDate() == null || record.getDoseDate().after(new Date())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "接种日期不能晚于当前日期");
        }
        if (StringUtils.isBlank(record.getInstitution()) || record.getInstitution().length() > 100) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "接种机构不合法");
        }
        if (record.getDoseNum() == null || record.getDoseNum() < 1) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "接种剂次不合法");
        }
    }

    private void checkDuplicate(VaccineRecord record) {
        if (vaccineMapper.findByUnique(record.getUserId(), record.getVaccineName(), record.getDoseNum()) != null) {
            throw new BusinessException(ResultCode.RECORD_EXISTS, "该接种记录已存在");
        }
    }
}
