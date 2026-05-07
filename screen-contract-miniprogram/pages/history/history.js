const { request } = require('../../utils/request.js');

function fmtUsed(sec) {
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return m + ' 分 ' + s + ' 秒';
}

Page({
  data: {
    tab: 'daily',
    daily: [],
    contractLog: []
  },

  onShow() {
    this.load();
  },

  switchTab(e) {
    this.setData({ tab: e.currentTarget.dataset.tab });
  },

  async load() {
    const fid = wx.getStorageSync('familyId');
    const token = wx.getStorageSync('token');
    if (!fid || !token) {
      wx.redirectTo({ url: '/pages/index/index' });
      return;
    }
    try {
      const [daily, contractLog] = await Promise.all([
        request({ url: '/api/families/' + fid + '/history/daily', data: { days: 30 } }),
        request({ url: '/api/families/' + fid + '/history/contract', data: { limit: 50 } })
      ]);
      const dailyRows = (daily || []).map((item) => ({
        ...item,
        usedText: fmtUsed(item.usedSeconds || 0)
      }));
      const contractRows = (contractLog || []).map((item) => ({
        ...item,
        timeText: (item.changedAt || '').replace('T', ' ').substring(0, 19)
      }));
      this.setData({ daily: dailyRows, contractLog: contractRows });
    } catch (e) {
      wx.showToast({ title: e.message || '加载失败', icon: 'none' });
    }
  }
});
