// pages/index/index.js 首页
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    userInfo: null,
    checked: false,
    lastRecord: null,
    recent7: [],
    announcements: [],
    todayStr: ''
  },

  onShow() {
    if (!app.checkLogin()) return;
    this.setData({
      userInfo: app.globalData.userInfo,
      todayStr: util.today()
    });
    this.loadData();
  },

  loadData() {
    // 今日打卡状态
    request.get('/record/today', {}, false)
      .then((data) => {
        const recent7 = (data.recent7 || []).map((item) => ({
          ...item,
          recordDateStr: util.formatDate(item.recordDate)
        }));
        this.setData({
          checked: data.checked,
          lastRecord: data.lastRecord,
          recent7
        });
      })
      .catch(() => {});

    // 公告列表
    request.get('/announcement/list?limit=5', {}, false)
      .then((list) => {
        this.setData({ announcements: list || [] });
      })
      .catch(() => {});
  },

  // 去打卡
  goCheckin() {
    wx.navigateTo({ url: '/pages/checkin/checkin' });
  },

  // 查看健康档案
  goProfile() {
    wx.navigateTo({ url: '/pages/profile/profile' });
  },

  // 查看记录
  goRecords() {
    wx.switchTab({ url: '/pages/records/records' });
  },

  // 查看疫苗
  goVaccine() {
    wx.navigateTo({ url: '/pages/vaccine/vaccine' });
  },

  // 查看体检
  goPhysical() {
    wx.navigateTo({ url: '/pages/physical/physical' });
  },

  // 趋势分析（独立页面）
  goTrend() {
    wx.navigateTo({ url: '/pages/trend/trend' });
  },

  // AI 健康助手
  goAiHealth() {
    wx.navigateTo({ url: '/pages/aihealth/aihealth' });
  }
});
