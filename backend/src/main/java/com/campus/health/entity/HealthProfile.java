package com.campus.health.entity;

import java.io.Serializable;
import java.util.Date;

/**
 * 健康档案实体（对应 T_HEALTH_PROFILE）
 */
public class HealthProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long profileId;
    private Long userId;
    /** 身高 cm */
    private Double height;
    /** 体重 kg */
    private Double weight;
    /** BMI（自动计算） */
    private Double bmi;
    /** 血型 A/B/AB/O/UNKNOWN */
    private String bloodType;
    /** 过敏史 */
    private String allergy;
    /** 既往病史 */
    private String medicalHistory;
    /** 紧急联系人 */
    private String emergencyContact;
    /** 紧急联系人电话 */
    private String emergencyPhone;
    private Date createTime;
    private Date updateTime;

    public Long getProfileId() {
        return profileId;
    }

    public void setProfileId(Long profileId) {
        this.profileId = profileId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Double getHeight() {
        return height;
    }

    public void setHeight(Double height) {
        this.height = height;
    }

    public Double getWeight() {
        return weight;
    }

    public void setWeight(Double weight) {
        this.weight = weight;
    }

    public Double getBmi() {
        return bmi;
    }

    public void setBmi(Double bmi) {
        this.bmi = bmi;
    }

    public String getBloodType() {
        return bloodType;
    }

    public void setBloodType(String bloodType) {
        this.bloodType = bloodType;
    }

    public String getAllergy() {
        return allergy;
    }

    public void setAllergy(String allergy) {
        this.allergy = allergy;
    }

    public String getMedicalHistory() {
        return medicalHistory;
    }

    public void setMedicalHistory(String medicalHistory) {
        this.medicalHistory = medicalHistory;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public String getEmergencyPhone() {
        return emergencyPhone;
    }

    public void setEmergencyPhone(String emergencyPhone) {
        this.emergencyPhone = emergencyPhone;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Date getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime) {
        this.updateTime = updateTime;
    }
}
