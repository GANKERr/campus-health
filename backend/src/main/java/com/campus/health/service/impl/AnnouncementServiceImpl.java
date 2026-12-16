package com.campus.health.service.impl;

import com.campus.health.common.BusinessException;
import com.campus.health.common.PageResult;
import com.campus.health.common.ResultCode;
import com.campus.health.entity.Announcement;
import com.campus.health.mapper.AnnouncementMapper;
import com.campus.health.service.AnnouncementService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 系统公告服务实现
 */
@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    @Resource
    private AnnouncementMapper announcementMapper;

    @Override
    public List<Announcement> listPublished(int limit) {
        return announcementMapper.findPublished(limit);
    }

    @Override
    public PageResult<Announcement> pageAdmin(String title, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<Announcement> list = announcementMapper.findAdminPage(
                StringUtils.defaultIfBlank(title, null), offset, pageSize);
        long total = announcementMapper.countAdmin(StringUtils.defaultIfBlank(title, null));
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    @Override
    public Announcement publish(Announcement announcement) {
        validate(announcement);
        announcement.setStatus(StringUtils.defaultIfBlank(announcement.getStatus(), "1"));
        announcement.setType(StringUtils.defaultIfBlank(announcement.getType(), "NOTICE"));
        announcementMapper.insert(announcement);
        return announcement;
    }

    @Override
    public void update(Announcement announcement) {
        if (announcement.getAnnouncementId() == null
                || announcementMapper.findById(announcement.getAnnouncementId()) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        validate(announcement);
        announcementMapper.update(announcement);
    }

    @Override
    public void changeStatus(Long announcementId, String status) {
        if (!"0".equals(status) && !"1".equals(status)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "状态值不合法");
        }
        announcementMapper.updateStatus(announcementId, status);
    }

    @Override
    public void delete(Long announcementId) {
        announcementMapper.deleteById(announcementId);
    }

    private void validate(Announcement announcement) {
        if (StringUtils.isBlank(announcement.getTitle()) || announcement.getTitle().length() > 100) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "公告标题不合法");
        }
        if (StringUtils.isBlank(announcement.getContent()) || announcement.getContent().length() > 2000) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "公告内容不合法");
        }
    }
}
