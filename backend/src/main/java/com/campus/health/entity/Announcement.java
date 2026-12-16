package com.campus.health.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 系统公告实体（对应 T_ANNOUNCEMENT）
 */
public class Announcement implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long announcementId;
    /** 标题 */
    private String title;
    /** 内容 */
    private String content;
    /** 类型 NOTICE/VACCINE/EXAM/HEALTH */
    private String type;
    /** 发布人 */
    private String publisher;
    /** 状态 1发布 0下架 */
    private String status;
    private Date createTime;

    public Long getAnnouncementId() {
        return announcementId;
    }

    public void setAnnouncementId(Long announcementId) {
        this.announcementId = announcementId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }
}
