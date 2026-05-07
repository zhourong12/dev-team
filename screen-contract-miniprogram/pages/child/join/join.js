const { request } = require('../../../utils/request.js');
const { fetchJsCode } = require('../../../utils/auth.js');

Page({
  data: { joinCode: '', nickname: '', loading: false },

  async submit() {
    const code = (this.data.joinCode || '').trim();
    const n = (this.data.nickname || '').trim();
    if (!/^\d{6}$/.test(code)) {
      wx.showToast({ title: '请输入 6 位数字家庭码', icon: 'none' });
      return;
    }
    if (!n) {
      wx.showToast({ title: '请填写昵称', icon: 'none' });
      return;
    }
    this.setData({ loading: true });
    try {
      const jsCode = await fetchJsCode();
      const res = await request({
        url: '/api/families/join',
        method: 'POST',
        data: { joinCode: code, childNickname: n, jsCode }
      });
      wx.setStorageSync('token', res.token);
      wx.setStorageSync('familyId', res.familyId);
      wx.showToast({ title: '加入成功', icon: 'success' });
      wx.redirectTo({ url: '/pages/child/timer/timer' });
    } catch (e) {
      wx.showToast({ title: e.message || '失败', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  }
});
