// pages/aihealth/aihealth.js AI健康助手
const app = getApp();
const request = require('../../utils/request');

const STATUS_META = {
  NORMAL: { text: '状态良好', color: '#2E8B57', bg: '#E1F5EE' },
  WARNING: { text: '需关注', color: '#B26A00', bg: '#FAEEDA' },
  ABNORMAL: { text: '状态异常', color: '#C0392B', bg: '#FCEBEB' }
};

Page({
  data: {
    loading: true,
    aiEnabled: true,
    hasAnalysis: false,
    latest: null,
    history: [],
    warnList: [],
    statusText: '',
    statusColor: '#2E8B57',
    scoreColor: '#2E8B57',
    analysisDate: ''
  },

  onShow() {
    if (!app.checkLogin()) return;
    this.loadData();
  },

  loadData() {
    request.get('/ai/assistant', {}, true)
      .then((data) => {
        const latest = data.latest || null;
        let warnList = [];
        let statusText = '';
        let statusColor = '#2E8B57';
        let scoreColor = '#2E8B57';
        let analysisDate = '';
        if (latest) {
          const meta = STATUS_META[latest.status] || STATUS_META.NORMAL;
          statusText = meta.text;
          statusColor = meta.color;
          scoreColor = latest.status === 'ABNORMAL' ? '#E24B4A' : (latest.status === 'WARNING' ? '#B26A00' : '#2E8B57');
          warnList = (latest.warnItems || '').split('；').filter((s) => s.trim());
          analysisDate = String(latest.analyzeDate || '').slice(0, 10);
        }
        const history = (data.history || []).map((item) => ({
          date: String(item.analyzeDate || '').slice(0, 10),
          score: Math.round(item.score || 0),
          status: item.status
        }));
        this.setData({
          aiEnabled: data.aiEnabled,
          hasAnalysis: data.hasAnalysis,
          latest,
          history,
          warnList,
          statusText,
          statusColor,
          scoreColor,
          analysisDate
        });
      })
      .catch(() => {})
      .then(() => this.setData({ loading: false }));
  },

  // 去打卡（数据不足引导）
  goCheckin() {
    wx.navigateTo({ url: '/pages/checkin/checkin' });
  },

  // 查看最近打卡记录
  goRecords() {
    wx.switchTab({ url: '/pages/records/records' });
  },

  // AI 症状咨询（大模型问答）
  goAiChat() {
    wx.navigateTo({ url: '/pages/aichat/aichat' });
  }
});
