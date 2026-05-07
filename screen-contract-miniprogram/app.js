const { tryWechatLogin } = require('./utils/auth.js');
const { request } = require('./utils/request.js');

App({
  globalData: {
    baseUrl: 'http://192.168.1.8:8080'
  },

  onLaunch() {
    tryWechatLogin().then((bound) => {
      if (!bound) {
        return;
      }
      request({ url: '/api/me' })
        .then((me) => {
          if (me.role === 'PARENT') {
            wx.redirectTo({ url: '/pages/parent/home/home' });
          } else if (me.role === 'CHILD') {
            wx.redirectTo({ url: '/pages/child/timer/timer' });
          }
        })
        .catch(() => {});
    });
  }
});
