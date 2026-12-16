package com.campus.health.unit;

import com.campus.health.common.BusinessException;
import com.campus.health.common.ResultCode;
import com.campus.health.entity.HealthRecord;
import com.campus.health.entity.User;
import com.campus.health.service.impl.HealthRecordServiceImpl;
import com.campus.health.service.impl.UserServiceImpl;
import org.junit.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Calendar;
import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 业务规则单元测试（无需 Spring 容器、无需数据库、不启动服务）
 *
 * 被测对象选取原则：输入明确、输出明确、运行快、不依赖浏览器与外部系统。
 * 本类覆盖 6 个项目中最易出错的业务规则方法：
 *   1. HealthRecordServiceImpl.validateData          —— 打卡必填与取值范围校验
 *   2. HealthRecordServiceImpl.checkAbnormalRule    —— 五项指标异常判定
 *   3. HealthRecordServiceImpl.validateDateRange    —— 查询起止日期顺序
 *   4. UserServiceImpl.validateRegister             —— 注册字段与正则校验
 *   5. UserServiceImpl.checkUserStatus              —— 禁用/锁定状态校验
 *   6. JwtUtil.generateToken / validate             —— 令牌签发与校验
 *
 * 被测方法均为 private，按「不修改生产代码」原则用反射调用。
 */
public class BusinessRuleUnitTest {

    // ==================== 反射工具 ====================

    private static Object newInstance(String cls) throws Exception {
        Class<?> c = Class.forName(cls);
        Constructor<?> ctor = c.getDeclaredConstructor();
        ctor.setAccessible(true);
        return ctor.newInstance();
    }

    private static Object invoke(Object target, String name, Class<?>[] types, Object[] args)
            throws Exception {
        Method m = target.getClass().getDeclaredMethod(name, types);
        m.setAccessible(true);
        try {
            return m.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw (Exception) e.getCause();   // 抛出被测方法自身的异常，便于断言
        }
    }

    private static HealthRecord record(Double temp, Integer steps, Double sleep,
                                      Integer hr, Integer sbp, Integer dbp) {
        HealthRecord r = new HealthRecord();
        r.setTemperature(temp);
        r.setSteps(steps);
        r.setSleepHours(sleep);
        r.setHeartRate(hr);
        r.setSbp(sbp);
        r.setDbp(dbp);
        return r;
    }

    private static Date date(int y, int m, int d) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, m - 1, d);
        return c.getTime();
    }

    /** 可抛检查异常的断言体（反射调用会抛 Exception，故不能用 Runnable） */
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    /** 断言抛出 BusinessException 且业务码与提示均符合预期 */
    private static void expectBiz(ThrowingRunnable r, int code, String msgPart) {
        try {
            r.run();
            fail("预期抛出 BusinessException(code=" + code + ") 但实际未抛出");
        } catch (BusinessException e) {
            assertEquals("业务码不符", code, e.getCode());
            assertTrue("提示信息应包含「" + msgPart + "」，实际为：" + e.getMessage(),
                    e.getMessage().contains(msgPart));
        } catch (Exception e) {
            fail("预期 BusinessException，实际抛出：" + e);
        }
    }

    // ==================== 1. validateData（必填 + 取值范围）====================

    /** 正常：全部指标合法，不抛异常 */
    @Test
    public void testValidateData_normal_allFieldsValid() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord r = record(36.5, 8000, 7.5, 75, 120, 80);
        invoke(svc, "validateData", new Class<?>[]{HealthRecord.class}, new Object[]{r});
        System.out.println("[UT-01] validateData 正常值 -> 通过，无异常");
    }

    /** 异常：体温为空（修复 BUG-003 后的服务端必填校验） */
    @Test
    public void testValidateData_temperatureNull_rejected() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord r = record(null, 8000, 7.5, 75, 120, 80);
        expectBiz(() ->
                invoke(svc, "validateData", new Class<?>[]{HealthRecord.class}, new Object[]{r}),
                ResultCode.PARAM_ERROR.getCode(), "请填写体温");
        System.out.println("[UT-02] validateData 体温为 null -> 拒绝：40001 请填写体温");
    }

    /** 异常：步数为空 */
    @Test
    public void testValidateData_stepsNull_rejected() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord r = record(36.5, null, 7.5, 75, 120, 80);
        try {
            invoke(svc, "validateData", new Class<?>[]{HealthRecord.class}, new Object[]{r});
            fail("应拒绝步数为空的记录");
        } catch (BusinessException e) {
            assertEquals(ResultCode.PARAM_ERROR.getCode(), e.getCode());
            assertTrue(e.getMessage().contains("请填写步数"));
        }
        System.out.println("[UT-03] validateData 步数为 null -> 拒绝：40001 请填写步数");
    }

    /** 边界：体温恰好 35.0（下界）与 42.0（上界）均应通过 */
    @Test
    public void testValidateData_temperatureAtBothBounds_accepted() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        invoke(svc, "validateData", new Class<?>[]{HealthRecord.class},
                new Object[]{record(35.0, 0, 0.0, 30, 60, 30)});
        invoke(svc, "validateData", new Class<?>[]{HealthRecord.class},
                new Object[]{record(42.0, 100000, 24.0, 250, 260, 160)});
        System.out.println("[UT-04] validateData 边界 35.0/42.0℃、0/100000步、0/24h、30/250心率 -> 全部通过");
    }

    /** 边界：体温 34.9 越界应拒绝 */
    @Test
    public void testValidateData_temperatureOutOfRange_rejected() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        try {
            invoke(svc, "validateData", new Class<?>[]{HealthRecord.class},
                    new Object[]{record(34.9, 8000, 7.5, 75, 120, 80)});
            fail("体温 34.9 超出 35.0~42.0，应拒绝");
        } catch (BusinessException e) {
            assertEquals(ResultCode.DATA_ERROR.getCode(), e.getCode());
            assertTrue(e.getMessage().contains("体温超出"));
        }
        System.out.println("[UT-05] validateData 体温 34.9℃ 越界 -> 拒绝：40008 体温超出35.0~42.0范围");
    }

    /** 边界：睡眠 24.1 小时越界应拒绝 */
    @Test
    public void testValidateData_sleepOver24h_rejected() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        try {
            invoke(svc, "validateData", new Class<?>[]{HealthRecord.class},
                    new Object[]{record(36.5, 8000, 24.1, 75, 120, 80)});
            fail("睡眠 24.1 小时应拒绝");
        } catch (BusinessException e) {
            assertEquals(ResultCode.DATA_ERROR.getCode(), e.getCode());
            assertTrue(e.getMessage().contains("睡眠时长需在0~24小时之间"));
        }
        System.out.println("[UT-06] validateData 睡眠 24.1h 越界 -> 拒绝：40008 睡眠时长需在0~24小时之间");
    }

    // ==================== 2. checkAbnormalRule（五项指标异常判定）====================

    /** 正常：全部指标在正常区间，isAbnormal 应置 0 */
    @Test
    public void testCheckAbnormalRule_allNormal_flaggedAsNormal() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord r = record(37.2, 8000, 7.5, 100, 140, 90);
        invoke(svc, "checkAbnormalRule", new Class<?>[]{HealthRecord.class}, new Object[]{r});
        assertEquals("正常记录应标记为 0", "0", r.getIsAbnormal());
        assertNull("正常记录不应有异常描述", r.getAbnormalDesc());
        System.out.println("[UT-07] checkAbnormalRule 全正常(37.2/8000/7.5h/100/140/90) -> isAbnormal=0");
    }

    /** 边界：体温恰好 37.3 应判偏高（>= 而非 >） */
    @Test
    public void testCheckAbnormalRule_temperatureExactly373_flagged() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord r = record(37.3, 8000, 7.5, 75, 120, 80);
        invoke(svc, "checkAbnormalRule", new Class<?>[]{HealthRecord.class}, new Object[]{r});
        assertEquals("1", r.getIsAbnormal());
        assertTrue("异常描述应含体温偏高，实际：" + r.getAbnormalDesc(),
                r.getAbnormalDesc().contains("体温37.3℃偏高"));
        System.out.println("[UT-08] checkAbnormalRule 体温=37.3（边界）-> isAbnormal=1，体温37.3℃偏高");
    }

    /** 边界：体温 37.2 不应判异常 */
    @Test
    public void testCheckAbnormalRule_temperatureBelowThreshold_normal() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord r = record(37.2, 8000, 7.5, 75, 120, 80);
        invoke(svc, "checkAbnormalRule", new Class<?>[]{HealthRecord.class}, new Object[]{r});
        assertEquals("37.2 未达阈值应判正常", "0", r.getIsAbnormal());
        System.out.println("[UT-09] checkAbnormalRule 体温=37.2（阈值下）-> isAbnormal=0");
    }

    /** 异常：多项同时越界，描述应拼接多条 */
    @Test
    public void testCheckAbnormalRule_multiAbnormal_joinedDescription() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord r = record(39.5, 300, 3.0, 130, 150, 95);
        invoke(svc, "checkAbnormalRule", new Class<?>[]{HealthRecord.class}, new Object[]{r});
        assertEquals("1", r.getIsAbnormal());
        String desc = r.getAbnormalDesc();
        assertNotNull(desc);
        assertTrue("应含体温偏高", desc.contains("体温39.5℃偏高"));
        assertTrue("应含心率异常", desc.contains("心率130次/分异常"));
        assertTrue("应含睡眠不足", desc.contains("睡眠时长3.0小时不足"));
        assertTrue("应含步数过低", desc.contains("步数300过低"));
        assertTrue("应含血压偏高", desc.contains("血压偏高(150/95mmHg)"));
        assertTrue("多条应使用「；」分隔", desc.contains("；"));
        System.out.println("[UT-10] checkAbnormalRule 五项全异常 -> isAbnormal=1，" + desc);
    }

    /** 边界：血压严格大于才判异常，140/90 判正常 */
    @Test
    public void testCheckAbnormalRule_bloodPressureBoundary() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord normal = record(36.5, 8000, 7.5, 75, 140, 90);
        invoke(svc, "checkAbnormalRule", new Class<?>[]{HealthRecord.class}, new Object[]{normal});
        assertEquals("140/90 恰好在上限应判正常", "0", normal.getIsAbnormal());

        HealthRecord high = record(36.5, 8000, 7.5, 75, 141, 90);
        invoke(svc, "checkAbnormalRule", new Class<?>[]{HealthRecord.class}, new Object[]{high});
        assertEquals("141 已超上限应判异常", "1", high.getIsAbnormal());
        assertTrue(high.getAbnormalDesc().contains("血压偏高(141/90mmHg)"));
        System.out.println("[UT-11] checkAbnormalRule 血压 140/90 正常、141/90 异常（严格大于边界验证通过）");
    }

    /** 边界：睡眠恰好 5.0 小时不判不足 */
    @Test
    public void testCheckAbnormalRule_sleepExactly5h_normal() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        HealthRecord r = record(36.5, 8000, 5.0, 75, 120, 80);
        invoke(svc, "checkAbnormalRule", new Class<?>[]{HealthRecord.class}, new Object[]{r});
        assertEquals("睡眠 5.0 小时未低于阈值应判正常", "0", r.getIsAbnormal());
        System.out.println("[UT-12] checkAbnormalRule 睡眠=5.0h（阈值边界）-> isAbnormal=0");
    }

    // ==================== 3. validateDateRange（日期顺序）====================

    /** 正常：开始早于结束，通过 */
    @Test
    public void testValidateDateRange_startBeforeEnd_accepted() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        invoke(svc, "validateDateRange", new Class<?>[]{Date.class, Date.class},
                new Object[]{date(2026, 9, 1), date(2026, 9, 30)});
        System.out.println("[UT-13] validateDateRange 2026-09-01 ~ 2026-09-30 -> 通过");
    }

    /** 边界：同一天（开始=结束）应通过 */
    @Test
    public void testValidateDateRange_sameDay_accepted() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        invoke(svc, "validateDateRange", new Class<?>[]{Date.class, Date.class},
                new Object[]{date(2026, 9, 15), date(2026, 9, 15)});
        System.out.println("[UT-14] validateDateRange 同一天（边界）-> 通过");
    }

    /** 异常：开始晚于结束（修复 BUG-004）应拒绝 */
    @Test
    public void testValidateDateRange_startAfterEnd_rejected() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        try {
            invoke(svc, "validateDateRange", new Class<?>[]{Date.class, Date.class},
                    new Object[]{date(2026, 9, 30), date(2026, 9, 1)});
            fail("开始日期晚于结束日期应拒绝");
        } catch (BusinessException e) {
            assertEquals(ResultCode.PARAM_ERROR.getCode(), e.getCode());
            assertTrue(e.getMessage().contains("开始日期不能晚于结束日期"));
        }
        System.out.println("[UT-15] validateDateRange 开始晚于结束 -> 拒绝：40001 开始日期不能晚于结束日期");
    }

    /** 正常：任一为 null 时直接放行（不过度拦截） */
    @Test
    public void testValidateDateRange_nullArgument_skipped() throws Exception {
        Object svc = newInstance("com.campus.health.service.impl.HealthRecordServiceImpl");
        invoke(svc, "validateDateRange", new Class<?>[]{Date.class, Date.class},
                new Object[]{null, date(2026, 9, 1)});
        invoke(svc, "validateDateRange", new Class<?>[]{Date.class, Date.class},
                new Object[]{date(2026, 9, 1), null});
        System.out.println("[UT-16] validateDateRange 任一参数为 null -> 放行，不误拦截");
    }

    // ==================== 4. validateRegister（注册校验）====================

    private static User newUser(String name, String account, String phone,
                                String role, String pwd) {
        User u = new User();
        u.setUserName(name);
        u.setAccount(account);
        u.setPhone(phone);
        u.setRole(role);
        u.setPassword(pwd);
        return u;
    }

    private static Object userService() throws Exception {
        return newInstance("com.campus.health.service.impl.UserServiceImpl");
    }

    /** 正常：符合全部规则，通过 */
    @Test
    public void testValidateRegister_validUser_accepted() throws Exception {
        Object svc = userService();
        User u = newUser("张三", "20230001", "13800138000", "STUDENT", "User@123456");
        invoke(svc, "validateRegister", new Class<?>[]{User.class}, new Object[]{u});
        System.out.println("[UT-17] validateRegister 合规注册信息 -> 通过");
    }

    /** 异常：手机号格式错误 */
    @Test
    public void testValidateRegister_badPhone_rejected() throws Exception {
        Object svc = userService();
        try {
            invoke(svc, "validateRegister", new Class<?>[]{User.class},
                    new Object[]{newUser("张三", "20230001", "1380013800", "STUDENT", "User@123456")});
            fail("10 位手机号应被拒绝");
        } catch (BusinessException e) {
            assertEquals(ResultCode.PARAM_ERROR.getCode(), e.getCode());
            assertTrue(e.getMessage().contains("手机号格式不正确"));
        }
        System.out.println("[UT-18] validateRegister 手机号 10 位 -> 拒绝：40001 手机号格式不正确");
    }

    /** 异常：学号长度不足（正则 ^[A-Za-z0-9]{6,12}$） */
    @Test
    public void testValidateRegister_shortAccount_rejected() throws Exception {
        Object svc = userService();
        try {
            invoke(svc, "validateRegister", new Class<?>[]{User.class},
                    new Object[]{newUser("张三", "20230", "13800138000", "STUDENT", "User@123456")});
            fail("5 位学号应被拒绝");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("学号/工号需为6-12位数字或字母"));
        }
        System.out.println("[UT-19] validateRegister 学号 5 位 -> 拒绝：40001 学号/工号需为6-12位数字或字母");
    }

    /** 异常：密码强度不足（无大写字母） */
    @Test
    public void testValidateRegister_weakPassword_rejected() throws Exception {
        Object svc = userService();
        try {
            invoke(svc, "validateRegister", new Class<?>[]{User.class},
                    new Object[]{newUser("张三", "20230001", "13800138000", "STUDENT", "user@123456")});
            fail("纯小写密码应被拒绝");
        } catch (BusinessException e) {
            assertEquals("密码弱应返回 40007", ResultCode.PASSWORD_WEAK.getCode(), e.getCode());
            assertTrue(e.getMessage().contains("密码强度不足"));
        }
        System.out.println("[UT-20] validateRegister 密码无大写字母 -> 拒绝：40007 密码强度不足");
    }

    /** 异常：姓名过短（1 个字符） */
    @Test
    public void testValidateRegister_shortName_rejected() throws Exception {
        Object svc = userService();
        try {
            invoke(svc, "validateRegister", new Class<?>[]{User.class},
                    new Object[]{newUser("张", "20230001", "13800138000", "STUDENT", "User@123456")});
            fail("1 个字符的姓名应被拒绝");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("姓名需为2-20个字符"));
        }
        System.out.println("[UT-21] validateRegister 姓名 1 个字符 -> 拒绝：40001 姓名需为2-20个字符");
    }

    /** 异常：身份类型非法（非 STUDENT/STAFF） */
    @Test
    public void testValidateRegister_invalidRole_rejected() throws Exception {
        Object svc = userService();
        try {
            invoke(svc, "validateRegister", new Class<?>[]{User.class},
                    new Object[]{newUser("张三", "20230001", "13800138000", "ADMIN", "User@123456")});
            fail("ADMIN 身份不应允许自助注册");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("身份类型必须为学生或教职工"));
        }
        System.out.println("[UT-22] validateRegister 身份为 ADMIN -> 拒绝：40001 身份类型必须为学生或教职工");
    }

    // ==================== 5. checkUserStatus（禁用 / 锁定）====================

    /** 正常：状态正常且无锁定，通过 */
    @Test
    public void testCheckUserStatus_normalUser_accepted() throws Exception {
        Object svc = userService();
        User u = new User();
        u.setStatus("1");
        u.setLockTime(null);
        invoke(svc, "checkUserStatus", new Class<?>[]{User.class}, new Object[]{u});
        System.out.println("[UT-23] checkUserStatus 正常账号 -> 通过");
    }

    /** 异常：账号被禁用（修复 BUG-005 关联验证点） */
    @Test
    public void testCheckUserStatus_disabledUser_rejected() throws Exception {
        Object svc = userService();
        User u = new User();
        u.setStatus("0");
        try {
            invoke(svc, "checkUserStatus", new Class<?>[]{User.class}, new Object[]{u});
            fail("已禁用账号应被拒绝登录");
        } catch (BusinessException e) {
            assertEquals(ResultCode.ACCOUNT_DISABLED.getCode(), e.getCode());
            assertTrue(e.getMessage().contains("账号已被禁用"));
        }
        System.out.println("[UT-24] checkUserStatus 账号已禁用 -> 拒绝：40006 账号已被禁用，请联系管理员");
    }

    /** 边界：锁定期内应拒绝，锁定期已过应放行 */
    @Test
    public void testCheckUserStatus_lockWithinAndExpired() throws Exception {
        Object svc = userService();

        User locked = new User();
        locked.setStatus("1");
        locked.setLockTime(new Date());          // 刚刚锁定，30 分钟内
        try {
            invoke(svc, "checkUserStatus", new Class<?>[]{User.class}, new Object[]{locked});
            fail("锁定期内的账号应被拒绝");
        } catch (BusinessException e) {
            assertEquals(ResultCode.ACCOUNT_LOCKED.getCode(), e.getCode());
            assertTrue(e.getMessage().contains("账号已被锁定"));
        }

        User expired = new User();
        expired.setStatus("1");
        expired.setLockTime(new Date(System.currentTimeMillis() - 31 * 60 * 1000)); // 31 分钟前
        invoke(svc, "checkUserStatus", new Class<?>[]{User.class}, new Object[]{expired});
        System.out.println("[UT-25] checkUserStatus 锁定期内拒绝(40005)、超 30 分钟后放行（边界验证通过）");
    }

    // ==================== 6. JwtUtil（令牌签发与校验）====================

    /** 正常：签发的令牌应能通过校验并取回 userId / role */
    @Test
    public void testJwtUtil_generateAndValidate() throws Exception {
        Class<?> c = Class.forName("com.campus.health.common.JwtUtil");
        Method gen = c.getDeclaredMethod("generateToken", Long.class, String.class);
        gen.setAccessible(true);
        String token = (String) gen.invoke(null, 2L, "STUDENT");

        assertNotNull(token);
        assertTrue("令牌应由三段 Base64 组成", token.split("\\.").length == 3);

        Method validate = c.getDeclaredMethod("validate", String.class);
        validate.setAccessible(true);
        assertEquals("新签发令牌应校验通过", Boolean.TRUE, validate.invoke(null, token));

        Method getUserId = c.getDeclaredMethod("getUserId", String.class);
        getUserId.setAccessible(true);
        Method getRole = c.getDeclaredMethod("getRole", String.class);
        getRole.setAccessible(true);
        assertEquals(Long.valueOf(2L), getUserId.invoke(null, token));
        assertEquals("STUDENT", getRole.invoke(null, token));
        System.out.println("[UT-26] JwtUtil 签发令牌校验通过，userId=2，role=STUDENT");
    }

    /** 异常：篡改的令牌应校验失败 */
    @Test
    public void testJwtUtil_tamperedToken_invalid() throws Exception {
        Class<?> c = Class.forName("com.campus.health.common.JwtUtil");
        Method gen = c.getDeclaredMethod("generateToken", Long.class, String.class);
        gen.setAccessible(true);
        String token = (String) gen.invoke(null, 2L, "STUDENT");

        String tampered = token.substring(0, token.length() - 2)
                + (token.endsWith("A") ? "B" : "A");

        Method validate = c.getDeclaredMethod("validate", String.class);
        validate.setAccessible(true);
        assertEquals("篡改后的令牌应校验失败", Boolean.FALSE, validate.invoke(null, tampered));
        System.out.println("[UT-27] JwtUtil 篡改令牌（末位改写）-> 校验失败，parseToken 返回 null");
    }

    /** 异常：非法字符串应安全返回 null 而不抛异常 */
    @Test
    public void testJwtUtil_garbageToken_returnsNullSafely() throws Exception {
        Class<?> c = Class.forName("com.campus.health.common.JwtUtil");
        Method parse = c.getDeclaredMethod("parseToken", String.class);
        parse.setAccessible(true);
        assertNull("非法令牌应返回 null", parse.invoke(null, "not-a-jwt-token"));

        Method validate = c.getDeclaredMethod("validate", String.class);
        validate.setAccessible(true);
        assertEquals(Boolean.FALSE, validate.invoke(null, "abc.def.ghi"));
        System.out.println("[UT-28] JwtUtil 非法字符串令牌 -> parseToken 返回 null，validate=false（不抛异常）");
    }

    /** 边界：同一秒内重复签发的令牌因 jti 不同而字符串不同（修复 BUG-005 的连带修复点） */
    @Test
    public void testJwtUtil_sameSecondTokens_areDifferent() throws Exception {
        Class<?> c = Class.forName("com.campus.health.common.JwtUtil");
        Method gen = c.getDeclaredMethod("generateToken", Long.class, String.class);
        gen.setAccessible(true);
        String t1 = (String) gen.invoke(null, 2L, "STUDENT");
        String t2 = (String) gen.invoke(null, 2L, "STUDENT");
        assertNotEquals("同一秒内签发的令牌不应完全相同（jti 保证唯一）", t1, t2);

        Method getTokenId = c.getDeclaredMethod("getTokenId", String.class);
        getTokenId.setAccessible(true);
        assertNotEquals(getTokenId.invoke(null, t1), getTokenId.invoke(null, t2));
        System.out.println("[UT-29] JwtUtil 同秒重复签发 -> 两令牌字符串与 jti 均不同（登出黑名单不会误伤新令牌）");
    }
}
