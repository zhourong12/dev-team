const app = getApp();

function request({ url, method = 'GET', data }) {
  const token = wx.getStorageSync('token') || '';
  let finalUrl = app.globalData.baseUrl + url;
  if (method === 'GET' && data && typeof data === 'object' && Object.keys(data).length) {
    const q = Object.entries(data)
      .map(([k, v]) => encodeURIComponent(k) + '=' + encodeURIComponent(String(v)))
      .join('&');
    finalUrl += (url.includes('?') ? '&' : '?') + q;
  }
  return new Promise((resolve, reject) => {
    wx.request({
      url: finalUrl,
      method,
      data: method === 'GET' ? undefined : data,
      header: {
        'Content-Type': 'application/json',
        ...(token ? { Authorization: 'Bearer ' + token } : {})
      },
      success(res) {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve(res.data);
        } else {
          const msg = (res.data && res.data.error) || res.errMsg || '请求失败';
          reject(new Error(msg));
        }
      },
      fail(err) {
        reject(err);
      }
    });
  });
}

module.exports = { request };
