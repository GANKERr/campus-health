// pages/mine/mine.js 我的页
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    util,
    userInfo: null,
    unreadCount: 0,
    isAdmin: false
  },

  onShow() {
    if (!app.checkLogin()) return;
    this.setData({
      userInfo: app.globalData.userInfo,
      isAdmin: app.isAdmin()
    });
    request.get('/notice/unread', {}, false)
      .then((data) => this.setData({ unreadCount: data.count || 0 }))
      .catch(() => {});
  },

  // 管理员控制台（仅 admin 显示）
  goAdmin() {
    wx.reLaunch({ url: '/pages/admin/admin' });
  },

  // 编辑档案
  goProfile() {
    wx.navigateTo({ url: '/pages/profile/profile' });
  },

  goVaccine() {
    wx.navigateTo({ url: '/pages/vaccine/vaccine' });
  },

  goPhysical() {
    wx.navigateTo({ url: '/pages/physical/physical' });
  },

  goNotice() {
    wx.switchTab({ url: '/pages/notice/notice' });
  },

  // 修改密码
  changePassword() {
    wx.showModal({
      title: '修改密码',
      editable: true,
      placeholderText: '请输入新密码（8-20位含大小写和数字）',
      success: (res) => {
        if (!res.confirm) return;
        const newPassword = res.content;
        if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[\S]{8,20}$/.test(newPassword || '')) {
          wx.showToast({ title: '密码需8-20位且含大小写字母和数字', icon: 'none' });
          return;
        }
        // 获取原密码（简化：二次弹窗输入原密码）
        wx.showModal({
          title: '验证原密码',
          editable: true,
          placeholderText: '请输入原密码',
          success: (res2) => {
            if (!res2.confirm) return;
            request.post('/user/password', {
              oldPassword: res2.content,
              newPassword
            }, true)
              .then(() => {
                wx.showToast({ title: '密码修改成功', icon: 'success' });
              })
              .catch(() => {});
          }
        });
      }
    });
  },

  // 退出登录
  logout() {
    wx.showModal({
      title: '提示',
      content: '确定退出登录吗？',
      success: (res) => {
        if (res.confirm) {
          app.logout();
          wx.reLaunch({ url: '/pages/login/login' });
        }
      }
    });
  }
});
