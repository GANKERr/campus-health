package com.campus.health.service.impl;

import com.campus.health.common.PageResult;
import com.campus.health.entity.Notice;
import com.campus.health.mapper.NoticeMapper;
import com.campus.health.service.NoticeService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 站内消息服务实现
 */
@Service
public class NoticeServiceImpl implements NoticeService {

    @Resource
    private NoticeMapper noticeMapper;

    @Override
    public PageResult<Notice> pageByUser(Long userId, int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<Notice> list = noticeMapper.findByUserId(userId, offset, pageSize);
        long total = noticeMapper.countByUserId(userId);
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    @Override
    public long countUnread(Long userId) {
        return noticeMapper.countUnread(userId);
    }

    @Override
    public void markRead(Long noticeId, Long userId) {
        noticeMapper.markRead(noticeId, userId);
    }

    @Override
    public void markAllRead(Long userId) {
        noticeMapper.markAllRead(userId);
    }

    @Override
    public void send(Long userId, String type, String title, String content) {
        Notice notice = new Notice();
        notice.setUserId(userId);
        notice.setType(type);
        notice.setTitle(title);
        notice.setContent(content);
        notice.setIsRead("0");
        noticeMapper.insert(notice);
    }
}
