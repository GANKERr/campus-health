package com.campus.health.service;

import com.campus.health.common.PageResult;
import com.campus.health.entity.AiChat;

import java.util.List;
import java.util.Map;

/**
 * AI 健康咨询服务接口（小程序症状问答，DeepSeek 大模型 + 知识库兜底）
 */
public interface AiChatService {

    /**
     * 健康咨询：携带本人健康摘要调 Python /api/ai/chat，落库 T_AI_CHAT 后返回
     * @return {source: llm|kb|off, reply, model, chatId}
     */
    Map<String, Object> chat(Long userId, String question, List<Map<String, Object>> history);

    /** 某用户最近 N 条咨询历史（时间升序，聊天页回显） */
    List<AiChat> userHistory(Long userId, int limit);

    /** 管理端咨询记录分页 */
    PageResult<AiChat> adminPage(String keyword, int pageNum, int pageSize);
}
