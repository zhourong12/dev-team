const { request } = require('../../utils/request.js');

function fmtSec(sec) {
  const s = Math.max(0, Math.floor(sec));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${m} 分 ${r} 秒`;
}

Page({
  data: {
    usedText: '',
    limitText: '',
    underLimit: true,
    sealEligible: false,
    sessions: []
  },

  async onShow() {
    const fid = wx.getStorageSync('familyId');
    if (!fid) {
      wx.redirectTo({ url: '/pages/index/index' });
      return;
    }
    try {
      await request({ url: '/api/me' });
    } catch (e) {
      wx.redirectTo({ url: '/pages/index/index' });
      return;
    }
    await this.load(Number(fid));
  },

  async load(familyId) {
    try {
      const s = await request({ url: '/api/families/' + familyId + '/summary/today' });
      const sessions = (s.sessions || []).map((it) => ({
        ...it,
        durationText: fmtSec(it.durationSeconds || 0)
      }));
      this.setData({
        usedText: fmtSec(s.usedSeconds || 0),
        limitText: (s.dailyLimitMinutes || 0) + ' 分钟',
        underLimit: !!s.underLimit,
        sealEligible: !!s.sealEligible,
        sessions
      });
    } catch (e) {
      wx.showToast({ title: e.message || '加载失败', icon: 'none' });
    }
  },

  goHistory() {
    wx.navigateTo({ url: '/pages/history/history' });
  }
});
