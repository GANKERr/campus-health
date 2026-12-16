-- ============================================================
-- 校园健康管理系统  AI 健康监测模块建表脚本（增量）
-- 新增：T_AI_ANALYSIS  AI 健康分析结果表
-- 说明：每日凌晨批量分析与打卡即时分析的结果均落此表，
--       预警日志 / 小程序 AI 健康助手 / 健康评分均从此表读取
-- ============================================================

-- ---------- 11. AI 健康分析结果表 ----------
CREATE TABLE T_AI_ANALYSIS (
    ANALYSIS_ID     NUMBER(10)      NOT NULL,
    USER_ID         NUMBER(10)      NOT NULL,          -- 关联用户
    ANALYZE_DATE    DATE            NOT NULL,          -- 分析所属日期（按天去重）
    STATUS          VARCHAR2(10)    NOT NULL,          -- NORMAL/WARNING/ABNORMAL
    SCORE           NUMBER(5,1),                       -- 健康评分 0~100
    WARN_ITEMS      VARCHAR2(500),                     -- 预警指标描述（分号分隔，可为空）
    SUGGESTION      VARCHAR2(1000),                    -- 个性化健康建议
    MODEL_VERSION   VARCHAR2(50),                      -- 模型/规则版本
    CREATE_TIME     TIMESTAMP       DEFAULT SYSTIMESTAMP NOT NULL,
    CONSTRAINT PK_T_AI_ANALYSIS PRIMARY KEY (ANALYSIS_ID),
    CONSTRAINT FK_AI_ANALYSIS_USER FOREIGN KEY (USER_ID) REFERENCES T_USER (USER_ID)
);
COMMENT ON TABLE T_AI_ANALYSIS IS 'AI 健康分析结果表（正常/预警/异常 + 健康评分 + 建议）';
COMMENT ON COLUMN T_AI_ANALYSIS.STATUS IS '分析状态 NORMAL-正常/WARNING-预警/ABNORMAL-异常';
COMMENT ON COLUMN T_AI_ANALYSIS.SCORE IS '健康评分 0~100';
COMMENT ON COLUMN T_AI_ANALYSIS.WARN_ITEMS IS '预警指标描述，分号分隔';
COMMENT ON COLUMN T_AI_ANALYSIS.SUGGESTION IS '个性化健康建议';

-- 每个用户每天只保留一条最新分析结果（唯一约束）
CREATE UNIQUE INDEX UK_AI_USER_DATE ON T_AI_ANALYSIS (USER_ID, ANALYZE_DATE);
-- 预警日志按状态查询
CREATE INDEX IDX_AI_STATUS ON T_AI_ANALYSIS (STATUS, ANALYZE_DATE DESC);

CREATE SEQUENCE SEQ_AI_ANALYSIS_ID START WITH 1 INCREMENT BY 1 NOCACHE;

-- ============================================================
-- 结束
-- ============================================================
