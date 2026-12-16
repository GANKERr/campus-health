package com.campus.health.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 操作日志实体（对应 T_OPERATION_LOG）
 */
public class OperationLog implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long logId;
    private Long userId;
    /** 操作人姓名 */
    private String operator;
    /** 操作动作 */
    private String action;
    /** 详情 */
    private String detail;
    private Date createTime;

    public Long getLogId() {
        return logId;
    }

    public void setLogId(Long logId) {
        this.logId = logId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }
}
