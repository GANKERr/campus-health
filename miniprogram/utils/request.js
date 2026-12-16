// utils/request.js 网络请求封装
const app = getApp();

/**
 * 发起请求
 * @param {Object} options {url, method, data, showLoading}
 */
function request(options) {
  const { url, method = 'GET', data = {}, showLoading = false } = options;
  return new Promise((resolve, reject) => {
    if (showLoading) {
      wx.showLoading({ title: '加载中...', mask: true });
    }
    wx.request({
      url: app.globalData.baseUrl + url,
      method,
      data,
      header: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + app.globalData.token
      },
      success(res) {
        if (res.statusCode === 200 && res.data) {
          const result = res.data;
          if (result.code === 200) {
            resolve(result.data);
          } else if (result.code === 401) {
            // 登录过期或已登出，本地清理即可（令牌已被服务端作废，无需再调登出接口）
            wx.showToast({ title: result.message || '请重新登录', icon: 'none' });
            app.logout(null, true);
            setTimeout(() => {
              wx.navigateTo({ url: '/pages/login/login' });
            }, 800);
            reject(result);
          } else {
            wx.showToast({ title: result.message || '请求失败', icon: 'none' });
            reject(result);
          }
        } else {
          wx.showToast({ title: '网络异常', icon: 'none' });
          reject(res);
        }
      },
      fail(err) {
        wx.showToast({ title: '网络请求失败', icon: 'none' });
        reject(err);
      },
      complete() {
        if (showLoading) {
          wx.hideLoading();
        }
      }
    });
  });
}

module.exports = {
  get: (url, data, showLoading) => request({ url, method: 'GET', data, showLoading }),
  post: (url, data, showLoading) => request({ url, method: 'POST', data, showLoading }),
  put: (url, data, showLoading) => request({ url, method: 'PUT', data, showLoading }),
  del: (url, data, showLoading) => request({ url, method: 'DELETE', data, showLoading })
};
