package com.campus.health.common;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * JWT 工具类
 */
public class JwtUtil {

    /** 签名密钥（生产环境应从配置读取） */
    private static final String SECRET = "WuYuXuanCampusHealth2026SecretKey1234567890";
    /** 有效期（小时） */
    private static final long EXPIRE_HOURS = 24;

    private JwtUtil() {
    }

    /**
     * 生成 Token
     *
     * @param userId 用户ID
     * @param role   角色
     * @return token
     */
    public static String generateToken(Long userId, String role) {
        Map<String, Object> claims = new HashMap<>(4);
        claims.put("userId", userId);
        claims.put("role", role);
        Date now = new Date();
        Date expire = new Date(now.getTime() + EXPIRE_HOURS * 3600 * 1000);
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(String.valueOf(userId))
                // 唯一标识：保证同一秒内多次登录签发的令牌字符串也不相同，
                // 这样「登出作废旧令牌」不会误伤随后重新登录得到的新令牌（修复 BUG-005 的连带问题）
                .setId(UUID.randomUUID().toString())
                .setIssuedAt(now)
                .setExpiration(expire)
                .signWith(SignatureAlgorithm.HS256, SECRET)
                .compact();
    }

    /**
     * 取令牌的唯一标识（jti）
     *
     * @return jti；解析失败返回 null
     */
    public static String getTokenId(String token) {
        Claims claims = parseToken(token);
        return claims == null ? null : claims.getId();
    }

    /**
     * 解析 Token
     *
     * @param token token
     * @return Claims，解析失败返回 null
     */
    public static Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .setSigningKey(SECRET)
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 校验 Token 是否有效
     */
    public static boolean validate(String token) {
        Claims claims = parseToken(token);
        return claims != null && claims.getExpiration().after(new Date());
    }

    /**
     * 从 Token 中取用户ID
     */
    public static Long getUserId(String token) {
        Claims claims = parseToken(token);
        if (claims == null) {
            return null;
        }
        Object userId = claims.get("userId");
        return userId == null ? null : Long.valueOf(userId.toString());
    }

    /**
     * 从 Token 中取角色
     */
    public static String getRole(String token) {
        Claims claims = parseToken(token);
        if (claims == null) {
            return null;
        }
        Object role = claims.get("role");
        return role == null ? null : role.toString();
    }
}
