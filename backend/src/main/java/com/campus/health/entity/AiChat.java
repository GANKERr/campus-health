package com.campus.health.entity;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * AI 健康咨询记录实体（对应 T_AI_CHAT）
 * 用户主动提问症状 → AI(大模型/知识库) 答复，一问一答一行
 */
public class AiChat implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long chatId;
    private Long userId;
    /** 用户提问内容（症状描述） */
    private String question;
    /** AI 答复内容 */
    private String answer;
    /** 答复来源 LLM-大模型 / KB-内置知识库 */
    private String source;
    /** 大模型名称（LLM 时有值，如 deepseek-chat） */
    private String model;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 联表展示字段（非表字段） */
    private String userName;
    private String account;

    public Long getChatId() {
        return chatId;
    }

    public void setChatId(Long chatId) {
        this.chatId = chatId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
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
