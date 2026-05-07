const { request } = require('../../../utils/request.js');

Page({
  data: { joinCode: '', nickname: '' },

  async onShow() {
    try {
      const me = await request({ url: '/api/me' });
      wx.setStorageSync('familyId', me.familyId);
      this.setData({
        joinCode: me.joinCode || '',
        nickname: me.nickname || ''
      });
    } catch (e) {
      wx.showToast({ title: '请先创建家庭', icon: 'none' });
      wx.redirectTo({ url: '/pages/parent/create/create' });
    }
  },

  goSettings() {
    wx.navigateTo({ url: '/pages/parent/settings/settings' });
  },

  goSummary() {
    wx.navigateTo({ url: '/pages/summary/summary' });
  },

  goHistory() {
    wx.navigateTo({ url: '/pages/history/history' });
  },

  logout() {
    wx.removeStorageSync('token');
    wx.removeStorageSync('familyId');
    wx.reLaunch({ url: '/pages/index/index' });
  }
});
