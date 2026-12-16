package com.campus.health.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 站内消息实体（对应 T_NOTICE）
 */
public class Notice implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long noticeId;
    private Long userId;
    /** 类型 SYSTEM/HEALTH_WARNING/VACCINE_REMIND/EXAM_NOTICE */
    private String type;
    /** 标题 */
    private String title;
    /** 内容 */
    private String content;
    /** 是否已读 1已读 0未读 */
    private String isRead;
    private Date createTime;

    public Long getNoticeId() {
        return noticeId;
    }

    public void setNoticeId(Long noticeId) {
        this.noticeId = noticeId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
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

    public String getIsRead() {
        return isRead;
    }

    public void setIsRead(String isRead) {
        this.isRead = isRead;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }
}
