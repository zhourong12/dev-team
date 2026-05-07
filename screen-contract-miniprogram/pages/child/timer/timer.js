const { request } = require('../../../utils/request.js');

function pad2(n) {
  return n < 10 ? '0' + n : '' + n;
}

function formatElapsed(sec) {
  const s = Math.max(0, Math.floor(sec));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return pad2(m) + ':' + pad2(r);
}

Page({
  data: {
    running: false,
    sessionId: 0,
    startedAtMs: 0,
    elapsedText: '00:00',
    loading: false
  },

  _tick: null,

  onShow() {
    this.ensureChild().then(() => this.refreshState());
  },

  onUnload() {
    this.clearTick();
  },

  onHide() {
    this.clearTick();
  },

  clearTick() {
    if (this._tick) {
      clearInterval(this._tick);
      this._tick = null;
    }
  },

  async ensureChild() {
    try {
      const me = await request({ url: '/api/me' });
      if (me.role !== 'CHILD') {
        wx.showToast({ title: '请使用孩子入口', icon: 'none' });
        wx.redirectTo({ url: '/pages/index/index' });
      }
    } catch (e) {
      wx.redirectTo({ url: '/pages/index/index' });
    }
  },

  async refreshState() {
    this.clearTick();
    try {
      const st = await request({ url: '/api/sessions/active' });
      if (st.active && st.sessionId && st.startedAt) {
        const startedAtMs = Date.parse(st.startedAt);
        this.setData({
          running: true,
          sessionId: st.sessionId,
          startedAtMs
        });
        this.bumpElapsed();
        this._tick = setInterval(() => this.bumpElapsed(), 1000);
      } else {
        this.setData({ running: false, sessionId: 0, startedAtMs: 0, elapsedText: '00:00' });
      }
    } catch (e) {
      wx.showToast({ title: e.message || '加载失败', icon: 'none' });
    }
  },

  bumpElapsed() {
    const ms = this.data.startedAtMs;
    if (!ms) return;
    const sec = (Date.now() - ms) / 1000;
    this.setData({ elapsedText: formatElapsed(sec) });
  },

  async onStart() {
    this.setData({ loading: true });
    try {
      await request({ url: '/api/sessions/start', method: 'POST' });
      wx.showToast({ title: '已开始', icon: 'success' });
      await this.refreshState();
    } catch (e) {
      wx.showToast({ title: e.message || '开始失败', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  },

  async onEnd() {
    const sid = this.data.sessionId;
    if (!sid) return;
    this.setData({ loading: true });
    try {
      await request({ url: '/api/sessions/' + sid + '/end', method: 'POST' });
      wx.showToast({ title: '已结束', icon: 'success' });
      await this.refreshState();
    } catch (e) {
      wx.showToast({ title: e.message || '结束失败', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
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
