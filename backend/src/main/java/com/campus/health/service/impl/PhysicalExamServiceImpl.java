package com.campus.health.service.impl;

import com.campus.health.common.BusinessException;
import com.campus.health.common.PageResult;
import com.campus.health.common.ResultCode;
import com.campus.health.entity.PhysicalExam;
import com.campus.health.entity.PhysicalItem;
import com.campus.health.mapper.PhysicalExamMapper;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.PhysicalExamService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 体检记录服务实现
 */
@Service
public class PhysicalExamServiceImpl implements PhysicalExamService {

    @Resource
    private PhysicalExamMapper examMapper;
    @Resource
    private UserMapper userMapper;

    @Override
    public List<PhysicalExam> listByUser(Long userId) {
        List<PhysicalExam> exams = examMapper.findByUserId(userId);
        for (PhysicalExam exam : exams) {
            exam.setItems(examMapper.findItemsByExamId(exam.getExamId()));
        }
        return exams;
    }

    @Override
    public PageResult<PhysicalExam> pageAdmin(String userName, Integer examYear, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<PhysicalExam> list = examMapper.findAdminPage(
                StringUtils.defaultIfBlank(userName, null), examYear, offset, pageSize);
        for (PhysicalExam exam : list) {
            exam.setItems(examMapper.findItemsByExamId(exam.getExamId()));
        }
        long total = examMapper.countAdmin(StringUtils.defaultIfBlank(userName, null), examYear);
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PhysicalExam addExam(PhysicalExam exam) {
        if (exam.getUserId() == null || userMapper.findById(exam.getUserId()) == null) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "体检人员不存在");
        }
        if (exam.getExamYear() == null || exam.getExamYear() < 2000 || exam.getExamYear() > 2100) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "体检年度不合法");
        }
        if (examMapper.findByUserAndYear(exam.getUserId(), exam.getExamYear()) != null) {
            throw new BusinessException(ResultCode.RECORD_EXISTS, "该用户该年度体检记录已存在");
        }
        // 先判定整体状态：有异常项目则标记异常
        boolean hasAbnormal = false;
        if (exam.getItems() != null) {
            for (PhysicalItem item : exam.getItems()) {
                if (StringUtils.isBlank(item.getItemName()) || StringUtils.isBlank(item.getItemValue())) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "体检项目名称与数值不能为空");
                }
                if ("1".equals(item.getIsAbnormal())) {
                    hasAbnormal = true;
                }
            }
        }
        exam.setStatus(hasAbnormal ? "ABNORMAL" : "NORMAL");
        examMapper.insertExam(exam);
        // 插入明细
        if (exam.getItems() != null) {
            for (PhysicalItem item : exam.getItems()) {
                item.setExamId(exam.getExamId());
                examMapper.insertItem(item);
            }
        }
        return exam;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long examId) {
        examMapper.deleteItemsByExamId(examId);
        examMapper.deleteExamById(examId);
    }
}
