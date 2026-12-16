package com.campus.health.mapper;

import com.campus.health.entity.Notice;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 站内消息 Mapper
 */
public interface NoticeMapper {

    /** 插入 */
    int insert(Notice notice);

    /** 批量插入（定时提醒） */
    int batchInsert(@Param("userId") Long userId, @Param("type") String type,
                    @Param("title") String title, @Param("content") String content);

    /** 用户消息列表 */
    List<Notice> findByUserId(@Param("userId") Long userId, @Param("offset") int offset,
                              @Param("limit") int limit);

    /** 用户消息总数 */
    long countByUserId(@Param("userId") Long userId);

    /** 未读数量 */
    long countUnread(@Param("userId") Long userId);

    /** 标记已读 */
    int markRead(@Param("noticeId") Long noticeId, @Param("userId") Long userId);

    /** 全部标记已读 */
    int markAllRead(@Param("userId") Long userId);
}
