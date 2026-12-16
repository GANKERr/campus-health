package com.campus.health.service.impl;

import com.campus.health.common.BusinessException;
import com.campus.health.common.JwtUtil;
import com.campus.health.common.PageResult;
import com.campus.health.common.PasswordUtil;
import com.campus.health.common.ResultCode;
import com.campus.health.entity.User;
import com.campus.health.mapper.UserMapper;
import com.campus.health.service.UserService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * 用户服务实现
 */
@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    /** 密码规则：8-20位，含大小写字母和数字 */
    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)[\\S]{8,20}$");
    /** 手机号规则 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    /** 学号/工号规则：6-12位数字或字母 */
    private static final Pattern ACCOUNT_PATTERN = Pattern.compile("^[A-Za-z0-9]{6,12}$");

    private static final int MAX_FAIL_COUNT = 5;
    private static final long LOCK_MINUTES = 30;

    @Resource
    private UserMapper userMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User register(User user) {
        validateRegister(user);
        // 检查账号唯一
        if (userMapper.findByAccount(user.getAccount()) != null) {
            throw new BusinessException(ResultCode.ACCOUNT_EXISTS);
        }
        // 检查手机号唯一
        if (userMapper.findByPhone(user.getPhone()) != null) {
            throw new BusinessException(ResultCode.PHONE_EXISTS);
        }
        user.setPassword(PasswordUtil.encode(user.getPassword()));
        if (StringUtils.isBlank(user.getRole())) {
            user.setRole("STUDENT");
        }
        user.setStatus("1");
        user.setLoginFailCount(0);
        userMapper.insert(user);
        log.info("新用户注册成功: account={}, role={}", user.getAccount(), user.getRole());
        return user;
    }

    @Override
    public Map<String, Object> login(String account, String password) {
        if (StringUtils.isBlank(account) || StringUtils.isBlank(password)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "账号和密码不能为空");
        }
        User user = userMapper.findByAccount(account);
        if (user == null || !PasswordUtil.matches(password, user.getPassword())) {
            // 账号存在时累计失败次数
            if (user != null) {
                handleLoginFail(user);
            }
            throw new BusinessException(ResultCode.LOGIN_ERROR);
        }
        // 账号状态校验
        checkUserStatus(user);
        // 登录成功，重置失败计数
        userMapper.resetLoginFail(user.getUserId());
        userMapper.updateLastLogin(user.getUserId(), new Date());
        return buildLoginResult(user);
    }

    @Override
    public Map<String, Object> wechatLogin(String code, String nickName) {
        // 模拟微信登录：生产环境应调用微信 code2session 接口换取 openid
        String openid = "mock_openid_" + StringUtils.defaultString(code, "default");
        User user = null;
        // 简化处理：直接用 mock 账号查找绑定用户，未绑定时返回需要绑定的标记
        User found = userMapper.findByAccount("wx_" + StringUtils.defaultString(nickName, "user"));
        if (found != null) {
            user = found;
        }
        if (user == null) {
            Map<String, Object> result = new HashMap<>(4);
            result.put("needBind", true);
            result.put("openid", openid);
            return result;
        }
        checkUserStatus(user);
        userMapper.updateOpenid(user.getUserId(), openid);
        userMapper.updateLastLogin(user.getUserId(), new Date());
        return buildLoginResult(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User updateProfile(User user) {
        User current = getCurrentUser(user.getUserId());
        if (StringUtils.isNotBlank(user.getPhone())) {
            if (!PHONE_PATTERN.matcher(user.getPhone()).matches()) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "手机号格式不正确");
            }
            User byPhone = userMapper.findByPhone(user.getPhone());
            if (byPhone != null && !byPhone.getUserId().equals(user.getUserId())) {
                throw new BusinessException(ResultCode.PHONE_EXISTS);
            }
            current.setPhone(user.getPhone());
        }
        if (StringUtils.isNotBlank(user.getUserName())) {
            current.setUserName(user.getUserName());
        }
        userMapper.update(current);
        return userMapper.findById(current.getUserId());
    }

    @Override
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if (!PasswordUtil.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ResultCode.LOGIN_ERROR, "原密码不正确");
        }
        if (!PASSWORD_PATTERN.matcher(newPassword).matches()) {
            throw new BusinessException(ResultCode.PASSWORD_WEAK);
        }
        userMapper.updatePassword(userId, PasswordUtil.encode(newPassword));
        log.info("用户修改密码: userId={}", userId);
    }

    @Override
    public PageResult<User> pageUsers(String account, String userName, String role, String status,
                                      int pageNum, int pageSize) {
        int offset = (pageNum - 1) * pageSize;
        List<User> list = userMapper.findPage(
                StringUtils.defaultIfBlank(account, null),
                StringUtils.defaultIfBlank(userName, null),
                StringUtils.defaultIfBlank(role, null),
                StringUtils.defaultIfBlank(status, null),
                offset, pageSize);
        long total = userMapper.count(
                StringUtils.defaultIfBlank(account, null),
                StringUtils.defaultIfBlank(userName, null),
                StringUtils.defaultIfBlank(role, null),
                StringUtils.defaultIfBlank(status, null));
        return new PageResult<>(pageNum, pageSize, total, list);
    }

    @Override
    public void changeStatus(Long userId, String status) {
        if (!"0".equals(status) && !"1".equals(status)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "状态值不合法");
        }
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        if ("ADMIN".equals(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "不能禁用管理员账号");
        }
        userMapper.updateStatus(userId, status);
    }

    // ==================== 私有方法 ====================

    private void validateRegister(User user) {
        if (StringUtils.isBlank(user.getUserName()) || user.getUserName().length() < 2 || user.getUserName().length() > 20) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "姓名需为2-20个字符");
        }
        if (StringUtils.isBlank(user.getAccount()) || !ACCOUNT_PATTERN.matcher(user.getAccount()).matches()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "学号/工号需为6-12位数字或字母");
        }
        if (StringUtils.isBlank(user.getPhone()) || !PHONE_PATTERN.matcher(user.getPhone()).matches()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "手机号格式不正确");
        }
        if (user.getRole() == null || (!"STUDENT".equals(user.getRole()) && !"STAFF".equals(user.getRole()))) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "身份类型必须为学生或教职工");
        }
        if (StringUtils.isBlank(user.getPassword()) || !PASSWORD_PATTERN.matcher(user.getPassword()).matches()) {
            throw new BusinessException(ResultCode.PASSWORD_WEAK);
        }
    }

    private void handleLoginFail(User user) {
        int failCount = user.getLoginFailCount() == null ? 0 : user.getLoginFailCount();
        Date lockTime = user.getLockTime();
        // 若已锁定且在锁定期内，直接拒绝
        if (lockTime != null) {
            Date unlockTime = new Date(lockTime.getTime() + LOCK_MINUTES * 60 * 1000);
            if (new Date().before(unlockTime)) {
                throw new BusinessException(ResultCode.ACCOUNT_LOCKED);
            }
            failCount = 0;
        }
        failCount++;
        if (failCount >= MAX_FAIL_COUNT) {
            userMapper.updateLoginFail(user.getUserId(), 0, new Date());
            log.warn("账号连续登录失败5次，锁定30分钟: account={}", user.getAccount());
            throw new BusinessException(ResultCode.ACCOUNT_LOCKED);
        }
        userMapper.updateLoginFail(user.getUserId(), failCount, null);
    }

    private void checkUserStatus(User user) {
        if ("0".equals(user.getStatus())) {
            throw new BusinessException(ResultCode.ACCOUNT_DISABLED);
        }
        Date lockTime = user.getLockTime();
        if (lockTime != null) {
            Date unlockTime = new Date(lockTime.getTime() + LOCK_MINUTES * 60 * 1000);
            if (new Date().before(unlockTime)) {
                throw new BusinessException(ResultCode.ACCOUNT_LOCKED);
            }
        }
    }

    private Map<String, Object> buildLoginResult(User user) {
        String token = JwtUtil.generateToken(user.getUserId(), user.getRole());
        Map<String, Object> data = new HashMap<>(4);
        data.put("token", token);
        data.put("user", user);
        return data;
    }

    private User getCurrentUser(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND);
        }
        return user;
    }
}
