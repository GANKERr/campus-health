package com.campus.health.mapper;

import com.campus.health.entity.PhysicalExam;
import com.campus.health.entity.PhysicalItem;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 体检记录 Mapper
 */
public interface PhysicalExamMapper {

    /** 插入主表 */
    int insertExam(PhysicalExam exam);

    /** 插入明细 */
    int insertItem(PhysicalItem item);

    /** 按ID查询主表 */
    PhysicalExam findExamById(@Param("examId") Long examId);

    /** 按ID查询明细 */
    List<PhysicalItem> findItemsByExamId(@Param("examId") Long examId);

    /** 用户体检记录（按年度倒序） */
    List<PhysicalExam> findByUserId(@Param("userId") Long userId);

    /** 按用户+年度查询 */
    PhysicalExam findByUserAndYear(@Param("userId") Long userId, @Param("examYear") Integer examYear);

    /** 管理端分页查询 */
    List<PhysicalExam> findAdminPage(@Param("userName") String userName,
                                     @Param("examYear") Integer examYear,
                                     @Param("offset") int offset, @Param("limit") int limit);

    /** 管理端计数 */
    long countAdmin(@Param("userName") String userName, @Param("examYear") Integer examYear);

    /** 删除主表 */
    int deleteExamById(@Param("examId") Long examId);

    /** 删除明细 */
    int deleteItemsByExamId(@Param("examId") Long examId);

    /** 记录总数 */
    long countAll();
}
