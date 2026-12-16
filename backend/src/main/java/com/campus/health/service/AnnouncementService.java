package com.campus.health.service;

import com.campus.health.common.PageResult;
import com.campus.health.entity.Announcement;

import java.util.List;

/**
 * 系统公告服务接口
 */
public interface AnnouncementService {

    /** 用户端：已发布公告 */
    List<Announcement> listPublished(int limit);

    /** 管理端分页 */
    PageResult<Announcement> pageAdmin(String title, int pageNum, int pageSize);

    /** 发布公告 */
    Announcement publish(Announcement announcement);

    /** 修改公告 */
    void update(Announcement announcement);

    /** 上架/下架 */
    void changeStatus(Long announcementId, String status);

    /** 删除 */
    void delete(Long announcementId);
}
