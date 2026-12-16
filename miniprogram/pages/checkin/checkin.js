// pages/checkin/checkin.js 健康打卡页
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    recordDate: '',
    temperature: '',
    steps: '',
    sleepHours: '',
    heartRate: '',
    sbp: '',
    dbp: '',
    remark: '',
    isAbnormal: false,
    abnormalDesc: '',
    submitting: false
  },

  onLoad() {
    this.setData({ recordDate: util.today() });
  },

  onDateChange(e) {
    this.setData({ recordDate: e.detail.value });
  },

  onInput(e) {
    const field = e.currentTarget.dataset.field;
    this.setData({ [field]: e.detail.value });
  },

  handleSubmit() {
    // 防止重复点击：提交过程中直接忽略后续点击。
    // 修复 BUG-006：快速连点会让多个请求并发提交，后到的请求撞数据库唯一约束，
    // 服务端无法给出正确提示，只能让用户反复点击直到某一次成功。
    if (this.data.submitting) {
      return;
    }
    const data = {
      recordDate: this.data.recordDate,
      temperature: this.data.temperature ? parseFloat(this.data.temperature) : null,
      steps: this.data.steps ? parseInt(this.data.steps) : null,
      sleepHours: this.data.sleepHours ? parseFloat(this.data.sleepHours) : null,
      heartRate: this.data.heartRate ? parseInt(this.data.heartRate) : null,
      sbp: this.data.sbp ? parseInt(this.data.sbp) : null,
      dbp: this.data.dbp ? parseInt(this.data.dbp) : null,
      remark: this.data.remark
    };

    if (data.temperature === null) {
      wx.showToast({ title: '请填写体温', icon: 'none' });
      return;
    }
    if (data.temperature < 35 || data.temperature > 42) {
      wx.showToast({ title: '体温需在35.0~42.0℃', icon: 'none' });
      return;
    }

    this.setData({ submitting: true });
    request.post('/record/checkin', data, true)
      .then((saved) => {
        this.setData({
          isAbnormal: saved.isAbnormal === '1',
          abnormalDesc: saved.abnormalDesc || '',
          submitting: false
        });
        if (saved.isAbnormal === '1') {
          wx.showModal({
            title: '健康提醒',
            content: '检测到异常指标：' + (saved.abnormalDesc || '') + '。建议关注身体状况，必要时联系校医院。',
            showCancel: false,
            confirmText: '我知道了'
          });
        } else {
          wx.showToast({ title: '打卡成功', icon: 'success' });
        }
        setTimeout(() => {
          wx.navigateBack();
        }, 1200);
      })
      .catch(() => {
        // 失败后恢复按钮，允许用户修正后重新提交
        this.setData({ submitting: false });
      });
  }
});
