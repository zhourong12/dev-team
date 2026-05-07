/**
 * 使用 wx.login 的 code 换后端 JWT；已绑定则写入 storage。
 * @returns {Promise<boolean>} 是否已自动登录
 */
function tryWechatLogin() {
  return new Promise((resolve) => {
    wx.login({
      success: (loginRes) => {
        if (!loginRes.code) {
          resolve(false);
          return;
        }
        const baseUrl = getApp().globalData.baseUrl;
        wx.request({
          url: baseUrl + '/api/auth/wechat-login',
          method: 'POST',
          data: { code: loginRes.code },
          header: { 'Content-Type': 'application/json' },
          success: (r) => {
            if (r.statusCode === 200 && r.data && r.data.bound === true && r.data.token) {
              wx.setStorageSync('token', r.data.token);
              wx.setStorageSync('familyId', r.data.familyId);
              resolve(true);
              return;
            }
            resolve(false);
          },
          fail: () => resolve(false)
        });
      },
      fail: () => resolve(false)
    });
  });
}

function fetchJsCode() {
  return new Promise((resolve, reject) => {
    wx.login({
      success: (res) => {
        if (res.code) {
          resolve(res.code);
        } else {
          reject(new Error('未获取到 code'));
        }
      },
      fail: reject
    });
  });
}

module.exports = { tryWechatLogin, fetchJsCode };
