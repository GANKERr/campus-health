// pages/vaccine/vaccine.js 我的疫苗页
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    util,
    list: []
  },

  onLoad() {
    if (!app.checkLogin()) return;
    this.loadData();
  },

  loadData() {
    request.get('/vaccine/mine', {}, true)
      .then((list) => {
        const items = (list || []).map((item) => ({
          ...item,
          doseDateStr: util.formatDate(item.doseDate)
        }));
        this.setData({ list: items });
      })
      .catch(() => {});
  },

  // 下一剂提醒：同一疫苗最大剂次 + 1
  nextDose(item) {
    const next = item.doseNum + 1;
    return next > 3 ? null : '建议接种第' + next + '剂次';
  }
});
