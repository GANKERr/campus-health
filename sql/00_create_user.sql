-- ============================================================
-- 00_create_user.sql  数据库用户创建与授权脚本
-- ------------------------------------------------------------
-- 说明：
--   1. 本脚本需使用 sys 或 system 账号连接 XEPDB1 执行，且仅需执行一次
--   2. 连接串示例：sys/你的sys密码@//localhost:1521/XEPDB1 as sysdba
--   3. 执行完成后，后续所有脚本改用 health 账号连接执行
--   4. 若提示"用户已存在"，说明数据库已初始化过，可直接跳过
--
-- 毕业设计：吴宇轩校园健康管理系统
-- 作者：吴宇轩  指导教师：杨学超
-- ============================================================

-- ---------- 1. 创建用户 ----------
-- 使用 CREATE USER 而非 CREATE USER ... IDENTIFIED BY，可避免密码复杂度校验失败
DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count FROM dba_users WHERE username = 'HEALTH';
    IF v_count = 0 THEN
        EXECUTE IMMEDIATE 'CREATE USER health IDENTIFIED BY health123';
        DBMS_OUTPUT.PUT_LINE('[OK] 用户 health 创建成功');
    ELSE
        DBMS_OUTPUT.PUT_LINE('[SKIP] 用户 health 已存在，跳过创建');
    END IF;
END;
/

-- ---------- 2. 授予权限 ----------
GRANT CONNECT, RESOURCE TO health;
GRANT CREATE TABLE, CREATE VIEW, CREATE SEQUENCE, CREATE PROCEDURE TO health;
GRANT UNLIMITED TABLESPACE TO health;

-- ---------- 3. 确认授权结果 ----------
SELECT username, account_status FROM dba_users WHERE username = 'HEALTH';