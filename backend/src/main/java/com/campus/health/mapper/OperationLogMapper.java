package com.campus.health.mapper;

import com.campus.health.entity.OperationLog;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 操作日志 Mapper
 */
public interface OperationLogMapper {

    /** 插入 */
    int insert(OperationLog log);

    /** 分页查询 */
    List<OperationLog> findPage(@Param("offset") int offset, @Param("limit") int limit);

    /** 计数 */
    long count();
}
