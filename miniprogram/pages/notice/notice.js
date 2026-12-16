// pages/notice/notice.js 消息中心页
const app = getApp();
const request = require('../../utils/request');
const util = require('../../utils/util');

Page({
  data: {
    util,
    list: [],
    pageNum: 1,
    pageSize: 15,
    hasMore: false,
    total: 0
  },

  onShow() {
    if (!app.checkLogin()) return;
    this.loadData(true);
  },

  loadData(reset) {
    const pageNum = reset ? 1 : this.data.pageNum;
    request.get('/notice/page', { pageNum, pageSize: this.data.pageSize }, false)
      .then((data) => {
        const items = (data.list || []).map((item) => ({
          ...item,
          typeName: util.noticeTypeName(item.type),
          createTimeStr: util.formatDateTime(item.createTime)
        }));
        this.setData({
          list: reset ? items : this.data.list.concat(items),
          total: data.total,
          pageNum: data.pageNum,
          hasMore: this.data.list.length + items.length < data.total
        });
      })
      .catch(() => {});
  },

  onLoadMore() {
    if (this.data.hasMore) {
      this.setData({ pageNum: this.data.pageNum + 1 });
      this.loadData(false);
    }
  },

  markRead(e) {
    const id = e.currentTarget.dataset.id;
    request.post('/notice/read', { noticeId: id }, false)
      .then(() => {
        const list = this.data.list.map((item) =>
          item.noticeId === id ? { ...item, isRead: '1' } : item
        );
        this.setData({ list });
      })
      .catch(() => {});
  },

  markAllRead() {
    request.post('/notice/read-all', {}, false)
      .then(() => {
        const list = this.data.list.map((item) => ({ ...item, isRead: '1' }));
        this.setData({ list });
        wx.showToast({ title: '已全部标记为已读', icon: 'none' });
      })
      .catch(() => {});
  }
});
