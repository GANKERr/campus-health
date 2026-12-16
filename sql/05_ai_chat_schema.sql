-- ============================================================
-- 校园健康管理系统  AI 健康咨询（症状问答）建表脚本（增量）
-- 新增：T_AI_CHAT  AI 健康咨询记录表
-- 说明：小程序用户主动向 AI(大模型/知识库)咨询健康问题的一问一答落此表，
--       管理端可查看咨询历史（对应 UC-08 延伸，LLM 大模型对话）
-- ============================================================

-- ---------- 12. AI 健康咨询记录表 ----------
CREATE TABLE T_AI_CHAT (
    CHAT_ID       NUMBER(10)     NOT NULL,
    USER_ID       NUMBER(10)     NOT NULL,          -- 关联用户
    QUESTION      VARCHAR2(1000) NOT NULL,          -- 用户提问（症状描述）
    ANSWER        VARCHAR2(2000) NOT NULL,          -- AI 答复内容
    SOURCE        VARCHAR2(20)   DEFAULT 'LLM' NOT NULL,  -- LLM 大模型 / KB 知识库
    MODEL         VARCHAR2(50),                     -- 大模型名称（LLM 时有值）
    CREATE_TIME   TIMESTAMP      DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT PK_T_AI_CHAT PRIMARY KEY (CHAT_ID),
    CONSTRAINT FK_AI_CHAT_USER FOREIGN KEY (USER_ID) REFERENCES T_USER (USER_ID)
);
COMMENT ON TABLE T_AI_CHAT IS 'AI 健康咨询记录表（用户主动问症状，AI 大模型/知识库答复）';
COMMENT ON COLUMN T_AI_CHAT.QUESTION IS '用户提问内容（症状描述）';
COMMENT ON COLUMN T_AI_CHAT.ANSWER IS 'AI 答复内容';
COMMENT ON COLUMN T_AI_CHAT.SOURCE IS '答复来源 LLM-大模型/KB-内置知识库';
COMMENT ON COLUMN T_AI_CHAT.MODEL IS '大模型名称（如 deepseek-chat）';

-- 按用户按时间倒序查询
CREATE INDEX IDX_AI_CHAT_USER_TIME ON T_AI_CHAT (USER_ID, CREATE_TIME DESC);

CREATE SEQUENCE SEQ_AI_CHAT_ID START WITH 1 INCREMENT BY 1 NOCACHE;

-- ============================================================
-- 结束
-- ============================================================
