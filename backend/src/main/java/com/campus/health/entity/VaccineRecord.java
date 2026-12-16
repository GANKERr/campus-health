package com.campus.health.entity;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 疫苗接种记录实体（对应 T_VACCINE_RECORD）
 */
public class VaccineRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long vaccineId;
    private Long userId;
    /** 疫苗名称 */
    private String vaccineName;
    /** 批次号 */
    private String batchNo;
    /** 接种日期 */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date doseDate;
    /** 接种机构 */
    private String institution;
    /** 接种剂次 1/2/3/加强针 */
    private Integer doseNum;
    /** 不良反应 */
    private String adverseReaction;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 非表字段：用户姓名（联查） */
    private String userName;
    /** 非表字段：学号/工号（联查） */
    private String account;

    public Long getVaccineId() {
        return vaccineId;
    }

    public void setVaccineId(Long vaccineId) {
        this.vaccineId = vaccineId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getVaccineName() {
        return vaccineName;
    }

    public void setVaccineName(String vaccineName) {
        this.vaccineName = vaccineName;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public Date getDoseDate() {
        return doseDate;
    }

    public void setDoseDate(Date doseDate) {
        this.doseDate = doseDate;
    }

    public String getInstitution() {
        return institution;
    }

    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public Integer getDoseNum() {
        return doseNum;
    }

    public void setDoseNum(Integer doseNum) {
        this.doseNum = doseNum;
    }

    public String getAdverseReaction() {
        return adverseReaction;
    }

    public void setAdverseReaction(String adverseReaction) {
        this.adverseReaction = adverseReaction;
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
