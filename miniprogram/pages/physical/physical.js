// pages/physical/physical.js 体检报告页
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    util,
    list: [],
    currentIndex: 0,
    current: null
  },

  onLoad() {
    if (!app.checkLogin()) return;
    this.loadData();
  },

  loadData() {
    request.get('/physical/mine', {}, true)
      .then((list) => {
        const items = (list || []).map((exam) => ({
          ...exam,
          examDateStr: util.formatDate(exam.examDate)
        }));
        this.setData({
          list: items,
          currentIndex: 0,
          current: items.length ? items[0] : null
        });
      })
      .catch(() => {});
  },

  selectYear(e) {
    const index = Number(e.currentTarget.dataset.index);
    this.setData({ currentIndex: index, current: this.data.list[index] });
  }
});
