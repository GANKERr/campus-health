// pages/login/login.js 登录页
const app = getApp();
const request = require('../../utils/request');

/**
 * 登录成功后按角色分流：
 *  - ADMIN（管理员）→ 管理员主页（管理全校数据，不做打卡）
 *  - STUDENT / STAFF（学生/教职工）→ 普通用户首页
 */
function routeByRole(user) {
  if (user && user.role === 'ADMIN') {
    wx.reLaunch({ url: '/pages/admin/admin' });
  } else {
    wx.switchTab({ url: '/pages/index/index' });
  }
}

Page({
  data: {
    account: '',
    password: ''
  },

  onAccountInput(e) {
    this.setData({ account: e.detail.value });
  },

  onPasswordInput(e) {
    this.setData({ password: e.detail.value });
  },

  // 账号密码登录
  handleLogin() {
    const { account, password } = this.data;
    if (!account.trim()) {
      wx.showToast({ title: '请输入学号/工号', icon: 'none' });
      return;
    }
    if (!password) {
      wx.showToast({ title: '请输入密码', icon: 'none' });
      return;
    }
    request.post('/auth/login', { account: account.trim(), password }, true)
      .then((data) => {
        app.setLogin(data.token, data.user);
        wx.showToast({ title: '登录成功', icon: 'success' });
        setTimeout(() => {
          routeByRole(data.user);
        }, 600);
      })
      .catch(() => {});
  },

  // 微信一键登录（模拟）
  handleWechatLogin() {
    request.post('/auth/wechat-login?code=mock&nickName=', {}, true)
      .then((data) => {
        if (data.needBind) {
          wx.showModal({
            title: '提示',
            content: '该微信尚未绑定账号，请先注册或使用账号密码登录',
            showCancel: false,
            confirmText: '知道了'
          });
          return;
        }
        app.setLogin(data.token, data.user);
        wx.showToast({ title: '登录成功', icon: 'success' });
        setTimeout(() => {
          routeByRole(data.user);
        }, 600);
      })
      .catch(() => {});
  },

  goRegister() {
    wx.navigateTo({ url: '/pages/register/register' });
  }
});

