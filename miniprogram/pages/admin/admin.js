// pages/admin/admin.js 管理员主页
const app = getApp();
const request = require('../../utils/request');

Page({
  data: {
    util: null,
    userInfo: null,
    stat: null,
    trend: [],
    loading: true,
    adminUrl: 'http://localhost:8080/admin-web/index.html' // 管理后台地址（真机部署时改为服务器IP）
  },

  onLoad() {
    const util = require('../../utils/util');
    this.setData({ util });
  },

  onShow() {
    // 仅管理员可访问，其他角色回普通首页
    if (!app.checkLogin()) return;
    if (!app.isAdmin()) {
      wx.switchTab({ url: '/pages/index/index' });
      return;
    }
    this.setData({ userInfo: app.globalData.userInfo });
    this.loadStat();
  },

  // 加载全校统计数据（健康大屏接口）
  loadStat() {
    request.get('/stat/dashboard', {}, true)
      .then((stat) => {
        this.setData({ stat, trend: stat.trend || [], loading: false });
      })
      .catch(() => {
        this.setData({ loading: false });
      });
  },

  // 打开管理后台对应页面（webview）
  openWeb(e) {
    const url = e.currentTarget.dataset.url;
    wx.navigateTo({
      url: '/pages/admin/webview?url=' + encodeURIComponent(url)
    });
  },

  // 打开管理后台首页
  openAdmin() {
    this.openWeb({ currentTarget: { dataset: { url: this.data.adminUrl } } });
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
