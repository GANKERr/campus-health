// pages/admin/webview.js 管理后台 WebView 容器
Page({
  data: {
    url: ''
  },

  onLoad(options) {
    const url = options.url ? decodeURIComponent(options.url) : '';
    this.setData({ url });
  }
});
