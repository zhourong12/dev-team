const { request } = require('../../../utils/request.js');
const { fetchJsCode } = require('../../../utils/auth.js');

Page({
  data: { nickname: '', loading: false },

  async submit() {
    const n = (this.data.nickname || '').trim();
    if (!n) {
      wx.showToast({ title: '请填写昵称', icon: 'none' });
      return;
    }
    this.setData({ loading: true });
    try {
      const jsCode = await fetchJsCode();
      const res = await request({
        url: '/api/families',
        method: 'POST',
        data: { parentNickname: n, jsCode }
      });
      wx.setStorageSync('token', res.token);
      wx.setStorageSync('familyId', res.familyId);
      wx.showToast({ title: '创建成功', icon: 'success' });
      wx.redirectTo({ url: '/pages/parent/home/home' });
    } catch (e) {
      wx.showToast({ title: e.message || '失败', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  }
});
