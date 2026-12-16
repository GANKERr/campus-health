package com.campus.health.entity;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 体检记录实体（对应 T_PHYSICAL_EXAM）
 */
public class PhysicalExam implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long examId;
    private Long userId;
    /** 体检年度 */
    private Integer examYear;
    /** 体检日期 */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date examDate;
    /** 体检机构 */
    private String institution;
    /** 体检结论 */
    private String conclusion;
    /** 状态 NORMAL/ABNORMAL */
    private String status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 非表字段：用户姓名（联查） */
    private String userName;
    /** 非表字段：学号/工号（联查） */
    private String account;
    /** 明细列表 */
    private List<PhysicalItem> items;

    public Long getExamId() {
        return examId;
    }

    public void setExamId(Long examId) {
        this.examId = examId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Integer getExamYear() {
        return examYear;
    }

    public void setExamYear(Integer examYear) {
        this.examYear = examYear;
    }

    public Date getExamDate() {
        return examDate;
    }

    public void setExamDate(Date examDate) {
        this.examDate = examDate;
    }

    public String getInstitution() {
        return institution;
    }

    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public String getConclusion() {
        return conclusion;
    }

    public void setConclusion(String conclusion) {
        this.conclusion = conclusion;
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

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getAccount() {
        return account;
    }

    public void setAccount(String account) {
        this.account = account;
    }

    public List<PhysicalItem> getItems() {
        return items;
    }

    public void setItems(List<PhysicalItem> items) {
        this.items = items;
    }
}
