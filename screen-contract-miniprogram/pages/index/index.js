Page({
  data: { hasToken: false },

  onShow() {
    this.setData({ hasToken: !!wx.getStorageSync('token') });
  },

  goParent() {
    wx.navigateTo({ url: '/pages/parent/create/create' });
  },

  goChild() {
    wx.navigateTo({ url: '/pages/child/join/join' });
  },

  async goResume() {
    const { request } = require('../../utils/request.js');
    try {
      const me = await request({ url: '/api/me' });
      if (me.role === 'PARENT') {
        wx.redirectTo({ url: '/pages/parent/home/home' });
      } else {
        wx.redirectTo({ url: '/pages/child/timer/timer' });
      }
    } catch (e) {
      wx.removeStorageSync('token');
      wx.showToast({ title: '登录已失效', icon: 'none' });
      this.setData({ hasToken: false });
    }
  }
});
