package com.campus.health.mapper;

import com.campus.health.entity.Announcement;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 系统公告 Mapper
 */
public interface AnnouncementMapper {

    /** 插入 */
    int insert(Announcement announcement);

    /** 按ID查询 */
    Announcement findById(@Param("announcementId") Long announcementId);

    /** 更新 */
    int update(Announcement announcement);

    /** 上架/下架 */
    int updateStatus(@Param("announcementId") Long announcementId, @Param("status") String status);

    /** 删除 */
    int deleteById(@Param("announcementId") Long announcementId);

    /** 用户端：已发布的公告列表 */
    List<Announcement> findPublished(@Param("limit") int limit);

    /** 管理端：全部分页 */
    List<Announcement> findAdminPage(@Param("title") String title,
                                     @Param("offset") int offset, @Param("limit") int limit);

    /** 管理端计数 */
    long countAdmin(@Param("title") String title);
}
