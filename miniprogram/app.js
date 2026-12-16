// app.js 小程序入口
App({
  globalData: {
    baseUrl: 'http://localhost:8080', // 后端接口地址（部署为 Tomcat 根应用 ROOT.war，无 contextPath）
    userInfo: null,
    token: ''
  },

  onLaunch() {
    // 恢复登录态
    const token = wx.getStorageSync('token');
    const userInfo = wx.getStorageSync('userInfo');
    if (token) {
      this.globalData.token = token;
      this.globalData.userInfo = userInfo;
    }
  },

  /**
   * 检查登录态，未登录跳转登录页
   */
  checkLogin() {
    if (!this.globalData.token) {
      wx.navigateTo({ url: '/pages/login/login' });
      return false;
    }
    return true;
  },

  /**
   * 当前用户是否为管理员
   */
  isAdmin() {
    return !!(this.globalData.userInfo && this.globalData.userInfo.role === 'ADMIN');
  },

  /**
   * 设置登录态
   */
  setLogin(token, userInfo) {
    this.globalData.token = token;
    this.globalData.userInfo = userInfo;
    wx.setStorageSync('token', token);
    wx.setStorageSync('userInfo', userInfo);
  },

  /**
   * 退出登录
   * 先通知后端把该令牌加入黑名单（使旧令牌在有效期内也立即失效），
   * 再清除本地登录态。网络失败时也要保证本地退出，避免令牌残留。
   */
  logout(callback, skipServer) {
    const token = this.globalData.token;
    const clearLocal = () => {
      this.globalData.token = '';
      this.globalData.userInfo = null;
      wx.removeStorageSync('token');
      wx.removeStorageSync('userInfo');
      if (typeof callback === 'function') callback();
    };
    // skipServer 为 true 时表示服务端已判定令牌失效（如收到 401），无需再通知后端
    if (!token || skipServer) {
      clearLocal();
      return;
    }
    wx.request({
      url: this.globalData.baseUrl + '/auth/logout',
      method: 'POST',
      header: { 'Content-Type': 'application/json', Authorization: 'Bearer ' + token },
      complete: clearLocal
    });
  }
});
