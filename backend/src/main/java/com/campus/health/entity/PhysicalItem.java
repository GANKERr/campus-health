package com.campus.health.entity;

import java.io.Serializable;

/**
 * 体检项目明细实体（对应 T_PHYSICAL_ITEM）
 */
public class PhysicalItem implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long itemId;
    private Long examId;
    /** 项目名称 */
    private String itemName;
    /** 测量值 */
    private String itemValue;
    /** 单位 */
    private String unit;
    /** 参考范围 */
    private String refRange;
    /** 是否异常 1异常 0正常 */
    private String isAbnormal;

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getExamId() {
        return examId;
    }

    public void setExamId(Long examId) {
        this.examId = examId;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getItemValue() {
        return itemValue;
    }

    public void setItemValue(String itemValue) {
        this.itemValue = itemValue;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getRefRange() {
        return refRange;
    }

    public void setRefRange(String refRange) {
        this.refRange = refRange;
    }

    public String getIsAbnormal() {
        return isAbnormal;
    }

    public void setIsAbnormal(String isAbnormal) {
        this.isAbnormal = isAbnormal;
    }
}
