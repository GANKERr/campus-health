package com.campus.health.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * AI 健康分析结果实体（对应 T_AI_ANALYSIS）
 */
public class AiAnalysis implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long analysisId;
    private Long userId;
    /** 分析所属日期 */
    private Date analyzeDate;
    /** 分析状态 NORMAL/WARNING/ABNORMAL */
    private String status;
    /** 健康评分 0~100 */
    private Double score;
    /** 预警指标描述（分号分隔） */
    private String warnItems;
    /** 个性化健康建议 */
    private String suggestion;
    /** 模型/规则版本 */
    private String modelVersion;
    private Date createTime;

    /** 联表展示字段（非表字段） */
    private String userName;
    private String account;

    public Long getAnalysisId() {
        return analysisId;
    }

    public void setAnalysisId(Long analysisId) {
        this.analysisId = analysisId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Date getAnalyzeDate() {
        return analyzeDate;
    }

    public void setAnalyzeDate(Date analyzeDate) {
        this.analyzeDate = analyzeDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public String getWarnItems() {
        return warnItems;
    }

    public void setWarnItems(String warnItems) {
        this.warnItems = warnItems;
    }

    public String getSuggestion() {
        return suggestion;
    }

    public void setSuggestion(String suggestion) {
        this.suggestion = suggestion;
    }

    public String getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(String modelVersion) {
        this.modelVersion = modelVersion;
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
}
