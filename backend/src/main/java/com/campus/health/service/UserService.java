package com.campus.health.service;

import com.campus.health.common.PageResult;
import com.campus.health.entity.User;

import java.util.Map;

/**
 * 用户服务接口
 */
public interface UserService {

    /** 注册 */
    User register(User user);

    /** 账号密码登录，返回 token 及用户信息 */
    Map<String, Object> login(String account, String password);

    /** 微信授权登录（模拟，使用 openid 绑定或创建用户） */
    Map<String, Object> wechatLogin(String code, String nickName);

    /** 修改个人信息 */
    User updateProfile(User user);

    /** 修改密码 */
    void changePassword(Long userId, String oldPassword, String newPassword);

    /** 管理端分页查询用户 */
    PageResult<User> pageUsers(String account, String userName, String role, String status,
                               int pageNum, int pageSize);

    /** 启用/禁用账号 */
    void changeStatus(Long userId, String status);
}
