package com.campus.health.mapper;

import com.campus.health.entity.User;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * 用户 Mapper
 */
public interface UserMapper {

    /** 根据ID查询 */
    User findById(@Param("userId") Long userId);

    /** 根据学号/工号查询 */
    User findByAccount(@Param("account") String account);

    /** 根据手机号查询 */
    User findByPhone(@Param("phone") String phone);

    /** 插入用户（返回自增ID） */
    int insert(User user);

    /** 更新用户基本信息 */
    int update(User user);

    /** 更新密码 */
    int updatePassword(@Param("userId") Long userId, @Param("password") String password);

    /** 更新登录失败信息 */
    int updateLoginFail(@Param("userId") Long userId, @Param("failCount") int failCount,
                        @Param("lockTime") Date lockTime);

    /** 登录成功重置失败计数 */
    int resetLoginFail(@Param("userId") Long userId);

    /** 更新最后登录时间 */
    int updateLastLogin(@Param("userId") Long userId, @Param("time") Date time);

    /** 更新状态（启用/禁用） */
    int updateStatus(@Param("userId") Long userId, @Param("status") String status);

    /** 更新openid */
    int updateOpenid(@Param("userId") Long userId, @Param("openid") String openid);

    /** 分页条件查询（管理端） */
    List<User> findPage(@Param("account") String account, @Param("userName") String userName,
                        @Param("role") String role, @Param("status") String status,
                        @Param("offset") int offset, @Param("limit") int limit);

    /** 条件计数（管理端） */
    long count(@Param("account") String account, @Param("userName") String userName,
               @Param("role") String role, @Param("status") String status);

    /** 统计各类角色数量（健康大屏） */
    List<Map<String, Object>> countByRole();

    /** 清理过期的登录锁定（早于该时间的锁定自动解除） */
    int clearExpiredLock(@Param("beforeTime") Date beforeTime);
}
