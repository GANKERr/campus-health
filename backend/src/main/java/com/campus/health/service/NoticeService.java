package com.campus.health.service;

import com.campus.health.common.PageResult;
import com.campus.health.entity.Notice;

/**
 * 站内消息服务接口
 */
public interface NoticeService {

    /** 用户消息分页 */
    PageResult<Notice> pageByUser(Long userId, int pageNum, int pageSize);

    /** 未读数量 */
    long countUnread(Long userId);

    /** 标记单条已读 */
    void markRead(Long noticeId, Long userId);

    /** 全部已读 */
    void markAllRead(Long userId);

    /** 发送站内消息 */
    void send(Long userId, String type, String title, String content);
}
