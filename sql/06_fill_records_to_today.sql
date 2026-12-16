-- ============================================================
-- 06_fill_records_to_today.sql
-- 作用：把健康打卡记录补齐至「当天」（幂等，可反复执行）
-- 逻辑：对每个在用学生/教职工账号，取其最早一条记录的日期为起点，
--       逐日扫描到 TRUNC(SYSDATE)，凡是缺失的日期自动补录一条记录；
--       已有记录的日期会被 NOT EXISTS 跳过，因此不会产生重复数据。
-- 用法：sqlplus health/health123@//localhost:1521/XEPDB1 @06_fill_records_to_today.sql
-- ============================================================
set serveroutput on
set pagesize 200
set linesize 200

DECLARE
    v_today  DATE := TRUNC(SYSDATE);
    v_start  DATE;
    v_d      DATE;
    v_seq    NUMBER;
    v_abn    CHAR(1);
    v_desc   VARCHAR2(500);
    v_temp   NUMBER(3,1);
    v_steps  NUMBER(8);
    v_sleep  NUMBER(3,1);
    v_hr     NUMBER(3);
    v_sbp    NUMBER(3);
    v_dbp    NUMBER(3);
    v_remark VARCHAR2(200);
    v_cnt    NUMBER := 0;
    v_j      NUMBER;
BEGIN
    FOR u IN (SELECT USER_ID FROM T_USER
               WHERE STATUS = '1' AND ROLE IN ('STUDENT','STAFF')
               ORDER BY USER_ID) LOOP

        -- 从该用户最早一条记录的日期开始扫描，补齐区间内所有缺失日期
        SELECT MIN(TRUNC(RECORD_DATE)) INTO v_start
          FROM T_HEALTH_RECORD WHERE USER_ID = u.USER_ID;

        v_d   := NVL(v_start, v_today - 30);
        v_seq := 0;

        WHILE v_d <= v_today LOOP
            v_seq := v_seq + 1;
            v_j   := MOD(TO_NUMBER(TO_CHAR(v_d, 'J')), 100);

            v_temp   := 36.2 + MOD(v_j, 4) * 0.2;    -- 36.2 ~ 36.8
            v_steps  := 6000 + MOD(v_j, 7) * 1100;   -- 6000 ~ 12600
            v_sleep  := 6.5 + MOD(v_j, 4) * 0.5;     -- 6.5 ~ 8.0
            v_hr     := 70 + MOD(v_j, 5) * 3;        -- 70 ~ 82
            v_sbp    := 112 + MOD(v_j, 4) * 2;       -- 112 ~ 118
            v_dbp    := 72 + MOD(v_j, 3) * 2;        -- 72 ~ 76
            v_abn    := '0';
            v_desc   := NULL;
            v_remark := '日常打卡';

            -- 每隔数日安排一条异常记录，便于演示预警与分析
            IF MOD(v_seq, 8) = 4 THEN
                v_abn    := '1';
                v_sleep  := 5.0;
                v_hr     := 103;
                v_remark := '熬夜复习';
                v_desc   := '睡眠不足，建议保证6-9小时睡眠';
            ELSIF MOD(v_seq, 8) = 0 THEN
                v_abn    := '1';
                v_temp   := 37.6;
                v_remark := '感觉有些发热';
                v_desc   := '体温偏高，建议多饮水并观察';
            END IF;

            INSERT INTO T_HEALTH_RECORD
                (RECORD_ID, USER_ID, RECORD_DATE, TEMPERATURE, STEPS, SLEEP_HOURS,
                 HEART_RATE, SBP, DBP, REMARK, IS_ABNORMAL, ABNORMAL_DESC, CREATE_TIME)
            SELECT SEQ_RECORD_ID.NEXTVAL, u.USER_ID, v_d, v_temp, v_steps, v_sleep,
                   v_hr, v_sbp, v_dbp, v_remark, v_abn, v_desc, SYSTIMESTAMP
              FROM DUAL
             WHERE NOT EXISTS (SELECT 1 FROM T_HEALTH_RECORD h
                                WHERE h.USER_ID = u.USER_ID
                                  AND TRUNC(h.RECORD_DATE) = v_d);

            v_cnt := v_cnt + SQL%ROWCOUNT;
            v_d := v_d + 1;
        END LOOP;
    END LOOP;

    COMMIT;
    DBMS_OUTPUT.PUT_LINE('==> 本次补录记录数: ' || v_cnt);
END;
/

select count(*) as total_cnt,
       to_char(min(record_date),'YYYY-MM-DD') as min_date,
       to_char(max(record_date),'YYYY-MM-DD') as max_date
  from t_health_record;

select user_id, count(*) as cnt,
       to_char(min(record_date),'YYYY-MM-DD') as min_date,
       to_char(max(record_date),'YYYY-MM-DD') as max_date
  from t_health_record group by user_id order by user_id;

exit
