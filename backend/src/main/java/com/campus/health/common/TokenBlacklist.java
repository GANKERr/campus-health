package com.campus.health.common;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 已登出令牌黑名单（修复 BUG-005）
 *
 * JWT 本身是无状态的：服务端不保存任何会话，客户端清除本地令牌后，
 * 旧令牌在有效期内（24 小时）仍能通过签名校验并访问受保护接口。
 * 本类在服务端记录已被登出的令牌，鉴权时先比对黑名单，
 * 从而实现「退出登录后旧令牌立即失效」。
 *
 * 关键设计：黑名单按令牌的唯一标识（jti）记录，而不是整串令牌。
 * 原因是 JWT 的 payload 只精确到秒，同一秒内重复登录会签发出
 * 完全相同的令牌字符串；若按整串记录，重新登录拿到的新令牌会被
 * 自己的旧条目误伤，导致「刚登录就提示登录失效」。
 *
 * 说明：为保持单机部署的简洁性，黑名单保存在内存中，
 * 应用重启后自动清空（重启后需重新登录才能换取新令牌）。
 */
public class TokenBlacklist {

    /** 已登出令牌的 jti 集合 */
    private static final Set<String> REVOKED = Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());

    /** jti -> 过期时刻（毫秒时间戳），用于惰性清理 */
    private static final Map<String, Long> EXPIRE_AT = new ConcurrentHashMap<String, Long>();

    private TokenBlacklist() {
    }

    /**
     * 将令牌加入黑名单
     *
     * @param token        令牌字符串（内部解析出 jti）
     * @param expireMillis 令牌剩余有效期（毫秒）
     */
    public static void revoke(String token, long expireMillis) {
        String jti = JwtUtil.getTokenId(token);
        if (jti == null || jti.isEmpty()) {
            return;
        }
        REVOKED.add(jti);
        EXPIRE_AT.put(jti, System.currentTimeMillis() + Math.max(expireMillis, 0L));
    }

    /**
     * 判断令牌是否已被登出（按 jti 匹配，不会误伤同秒新签发的令牌）
     */
    public static boolean isRevoked(String token) {
        String jti = JwtUtil.getTokenId(token);
        if (jti == null || jti.isEmpty()) {
            return false;
        }
        if (!REVOKED.contains(jti)) {
            return false;
        }
        Long expire = EXPIRE_AT.get(jti);
        // 过期条目惰性清理：令牌本身已超过有效期，黑名单记录可移除
        if (expire != null && System.currentTimeMillis() > expire) {
            REVOKED.remove(jti);
            EXPIRE_AT.remove(jti);
            return false;
        }
        return true;
    }

    /**
     * 获取令牌剩余有效期（毫秒）；令牌无效或已过期返回 0
     */
    public static long remainingMillis(String token) {
        if (!JwtUtil.validate(token)) {
            return 0L;
        }
        try {
            long expire = JwtUtil.parseToken(token).getExpiration().getTime();
            return Math.max(expire - System.currentTimeMillis(), 0L);
        } catch (Exception e) {
            return 0L;
        }
    }

    /** 当前黑名单中的令牌数量（供测试与监控使用） */
    public static int size() {
        return REVOKED.size();
    }
}
