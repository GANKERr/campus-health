package com.campus.health.mapper;

import com.campus.health.entity.VaccineRecord;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 疫苗接种记录 Mapper
 */
public interface VaccineRecordMapper {

    /** 插入 */
    int insert(VaccineRecord record);

    /** 按用户+疫苗+剂次查询（校验重复） */
    VaccineRecord findByUnique(@Param("userId") Long userId,
                               @Param("vaccineName") String vaccineName,
                               @Param("doseNum") Integer doseNum);

    /** 用户接种记录（倒序） */
    List<VaccineRecord> findByUserId(@Param("userId") Long userId);

    /** 管理端分页查询 */
    List<VaccineRecord> findAdminPage(@Param("userName") String userName,
                                      @Param("vaccineName") String vaccineName,
                                      @Param("offset") int offset, @Param("limit") int limit);

    /** 管理端计数 */
    long countAdmin(@Param("userName") String userName, @Param("vaccineName") String vaccineName);

    /** 删除记录（管理员） */
    int deleteById(@Param("vaccineId") Long vaccineId);

    /** 全部记录数 */
    long countAll();
}
