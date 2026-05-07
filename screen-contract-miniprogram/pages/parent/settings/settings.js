const { request } = require('../../../utils/request.js');

Page({
  data: {
    familyId: 0,
    dailyLimitMinutes: 60,
    stickerThemeId: 1,
    loading: false
  },

  async onLoad() {
    const fid = wx.getStorageSync('familyId');
    this.setData({ familyId: fid });
    if (!fid) {
      wx.redirectTo({ url: '/pages/parent/create/create' });
      return;
    }
    await this.load();
  },

  async load() {
    const fid = this.data.familyId;
    try {
      const c = await request({ url: '/api/families/' + fid + '/contract' });
      this.setData({
        dailyLimitMinutes: c.dailyLimitMinutes,
        stickerThemeId: c.stickerThemeId
      });
    } catch (e) {
      wx.showToast({ title: e.message || '加载失败', icon: 'none' });
    }
  },

  onLimit(e) {
    this.setData({ dailyLimitMinutes: e.detail.value });
  },

  pick(e) {
    const id = Number(e.currentTarget.dataset.id);
    this.setData({ stickerThemeId: id });
  },

  async save() {
    const fid = this.data.familyId;
    this.setData({ loading: true });
    try {
      await request({
        url: '/api/families/' + fid + '/contract',
        method: 'PUT',
        data: {
          dailyLimitMinutes: this.data.dailyLimitMinutes,
          stickerThemeId: this.data.stickerThemeId
        }
      });
      wx.showToast({ title: '已保存', icon: 'success' });
    } catch (e) {
      wx.showToast({ title: e.message || '失败', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  }
});
