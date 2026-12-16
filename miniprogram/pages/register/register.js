// pages/register/register.js 注册页
const request = require('../../utils/request');
const app = getApp();

Page({
  data: {
    userName: '',
    account: '',
    phone: '',
    role: 'STUDENT',
    password: '',
    confirmPassword: ''
  },

  onUserName(e) { this.setData({ userName: e.detail.value }); },
  onAccount(e) { this.setData({ account: e.detail.value }); },
  onPhone(e) { this.setData({ phone: e.detail.value }); },
  onPassword(e) { this.setData({ password: e.detail.value }); },
  onConfirm(e) { this.setData({ confirmPassword: e.detail.value }); },

  selectRole(e) {
    this.setData({ role: e.currentTarget.dataset.role });
  },

  handleRegister() {
    const { userName, account, phone, role, password, confirmPassword } = this.data;
    if (!userName.trim()) { wx.showToast({ title: '请输入姓名', icon: 'none' }); return; }
    if (!account.trim()) { wx.showToast({ title: '请输入学号/工号', icon: 'none' }); return; }
    if (!/^1[3-9]\d{9}$/.test(phone)) { wx.showToast({ title: '手机号格式不正确', icon: 'none' }); return; }
    if (password !== confirmPassword) { wx.showToast({ title: '两次密码不一致', icon: 'none' }); return; }
    if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[\S]{8,20}$/.test(password)) {
      wx.showToast({ title: '密码需8-20位且含大小写字母和数字', icon: 'none' });
      return;
    }
    request.post('/auth/register', {
      userName: userName.trim(),
      account: account.trim(),
      phone,
      role,
      password
    }, true)
      .then((data) => {
        wx.showToast({ title: '注册成功', icon: 'success' });
        setTimeout(() => {
          // 自动登录
          request.post('/auth/login', { account: account.trim(), password }, false)
            .then((loginData) => {
              app.setLogin(loginData.token, loginData.user);
              wx.redirectTo({ url: '/pages/profile/profile' });
            })
            .catch(() => {
              wx.redirectTo({ url: '/pages/login/login' });
            });
        }, 800);
      })
      .catch(() => {});
  }
});
