package com.campus.health.mapper;

import com.campus.health.entity.AiChat;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * AI 健康咨询记录 Mapper
 */
public interface AiChatMapper {

    /** 插入一条咨询记录 */
    int insert(AiChat chat);

    /** 某用户最近 N 条咨询历史（时间升序返回，供聊天页回显） */
    List<AiChat> findUserHistory(@Param("userId") Long userId, @Param("limit") int limit);

    /** 管理端咨询记录分页（联表用户，可按学号/姓名模糊查询） */
    List<AiChat> findAdminPage(@Param("keyword") String keyword, @Param("offset") int offset,
                               @Param("limit") int limit);

    /** 咨询记录计数 */
    long countAdmin(@Param("keyword") String keyword);
}
