(function () {
  var $ = function (id) {
    return document.getElementById(id);
  };

  function show(id) {
    document.querySelectorAll('.view').forEach(function (el) {
      el.classList.toggle('hidden', el.id !== id);
    });
    document.querySelectorAll('.nav a').forEach(function (a) {
      a.classList.toggle('active', a.dataset.view === id);
    });
  }

  function log(msg, isErr) {
    var el = $('log');
    if (!el) return;
    var line = document.createElement('div');
    line.textContent = new Date().toLocaleTimeString() + ' ' + msg;
    if (isErr) line.className = 'log-err';
    el.prepend(line);
  }

  function fmtSec(sec) {
    sec = Math.max(0, Math.floor(sec || 0));
    var m = Math.floor(sec / 60);
    var s = sec % 60;
    return m + ' 分 ' + s + ' 秒';
  }

  function newMockJsCode(prefix) {
    return prefix + '_' + Math.random().toString(36).slice(2) + '_' + Date.now();
  }

  async function trySilentLogin() {
    var code = ScApi.getMockJsCode();
    if (!code || ScApi.getToken()) return;
    try {
      var r = await ScApi.request('POST', '/api/auth/wechat-login', { code: code });
      if (r.bound && r.token) {
        ScApi.setToken(r.token);
        ScApi.setFamilyId(r.familyId);
        log('已用保存的模拟 code 自动登录');
        $('me-snippet').textContent =
          (r.role === 'PARENT' ? '家长' : '孩子') + ' · ' + (r.nickname || '');
      }
    } catch (e) {
      /* 未绑定则忽略 */
    }
  }

  async function loadMeSnippet() {
    if (!ScApi.getToken()) {
      $('me-snippet').textContent = '未登录';
      return;
    }
    try {
      var me = await ScApi.request('GET', '/api/me');
      $('me-snippet').textContent =
        (me.role === 'PARENT' ? '家长' : '孩子') + ' · ' + me.nickname + ' · family #' + me.familyId;
    } catch (e) {
      $('me-snippet').textContent = '登录已失效';
      ScApi.setToken('');
      ScApi.setFamilyId('');
    }
  }

  async function parentCreate() {
    var nick = $('p-nick').value.trim();
    if (!nick) return alert('请填写家长昵称');
    var code = newMockJsCode('web_parent');
    $('p-js').value = code;
    try {
      var r = await ScApi.request('POST', '/api/families', {
        parentNickname: nick,
        jsCode: code
      });
      ScApi.setToken(r.token);
      ScApi.setFamilyId(r.familyId);
      ScApi.setMockJsCode(code);
      log('创建家庭成功，家庭码：' + r.joinCode);
      $('ph-code').textContent = r.joinCode;
      await loadMeSnippet();
      show('parent-home');
    } catch (e) {
      log(e.message, true);
      alert(e.message);
    }
  }

  async function childJoin() {
    var code6 = $('c-code').value.trim();
    var nick = $('c-nick').value.trim();
    if (!/^\d{6}$/.test(code6)) return alert('请输入6位家庭码');
    if (!nick) return alert('请填写孩子昵称');
    var jsc = newMockJsCode('web_child');
    $('c-js').value = jsc;
    try {
      var r = await ScApi.request('POST', '/api/families/join', {
        joinCode: code6,
        childNickname: nick,
        jsCode: jsc
      });
      ScApi.setToken(r.token);
      ScApi.setFamilyId(r.familyId);
      ScApi.setMockJsCode(jsc);
      log('孩子加入成功');
      await loadMeSnippet();
      show('child-timer');
    } catch (e) {
      log(e.message, true);
      alert(e.message);
    }
  }

  async function loadSettings() {
    var fid = ScApi.getFamilyId();
    if (!fid) return alert('请先登录');
    var c = await ScApi.request('GET', '/api/families/' + fid + '/contract');
    $('s-limit').value = c.dailyLimitMinutes;
    $('s-theme').value = c.stickerThemeId;
  }

  async function saveSettings() {
    var fid = ScApi.getFamilyId();
    var lim = parseInt($('s-limit').value, 10);
    var th = parseInt($('s-theme').value, 10);
    try {
      await ScApi.request('PUT', '/api/families/' + fid + '/contract', {
        dailyLimitMinutes: lim,
        stickerThemeId: th
      });
      log('契约已保存');
      alert('已保存');
    } catch (e) {
      log(e.message, true);
      alert(e.message);
    }
  }

  var tickTimer = null;
  function clearTick() {
    if (tickTimer) {
      clearInterval(tickTimer);
      tickTimer = null;
    }
  }

  async function refreshChildTimer() {
    clearTick();
    try {
      var st = await ScApi.request('GET', '/api/sessions/active');
      if (st.active && st.sessionId) {
        $('ct-status').textContent = '进行中';
        $('ct-end').disabled = false;
        var started = Date.parse(st.startedAt);
        function bump() {
          var sec = Math.floor((Date.now() - started) / 1000);
          var m = Math.floor(sec / 60);
          var s = sec % 60;
          $('ct-elapsed').textContent =
            (m < 10 ? '0' : '') + m + ':' + (s < 10 ? '0' : '') + s;
        }
        bump();
        tickTimer = setInterval(bump, 1000);
      } else {
        $('ct-status').textContent = '未开始';
        $('ct-elapsed').textContent = '00:00';
        $('ct-end').disabled = true;
      }
    } catch (e) {
      log(e.message, true);
    }
  }

  async function childStart() {
    try {
      await ScApi.request('POST', '/api/sessions/start');
      log('已开始计时');
      await refreshChildTimer();
    } catch (e) {
      alert(e.message);
    }
  }

  async function childEnd() {
    try {
      var st = await ScApi.request('GET', '/api/sessions/active');
      if (!st.active || !st.sessionId) return;
      await ScApi.request('POST', '/api/sessions/' + st.sessionId + '/end');
      log('已结束计时');
      await refreshChildTimer();
    } catch (e) {
      alert(e.message);
    }
  }

  async function loadSummary() {
    if (!ScApi.getToken() || !ScApi.getFamilyId()) {
      alert('请先登录');
      return;
    }
    var fid = ScApi.getFamilyId();
    var s = await ScApi.request('GET', '/api/families/' + fid + '/summary/today');
    $('sum-used').textContent = fmtSec(s.usedSeconds);
    $('sum-limit').textContent = s.dailyLimitMinutes + ' 分钟';
    $('sum-seal').textContent = s.sealEligible ? '今日可盖「说到做到」章' : '暂不满足盖印条件';
    var box = $('sum-sessions');
    box.innerHTML = '';
    (s.sessions || []).forEach(function (it) {
      var d = document.createElement('div');
      d.className = 'row';
      d.textContent =
        it.childNickname + ' · ' + it.status + ' · ' + fmtSec(it.durationSeconds || 0);
      box.appendChild(d);
    });
  }

  async function loadHistory(which) {
    if (!ScApi.getToken() || !ScApi.getFamilyId()) {
      alert('请先登录');
      return;
    }
    var fid = ScApi.getFamilyId();
    if (which === 'daily') {
      var rows = await ScApi.request('GET', '/api/families/' + fid + '/history/daily', null, {
        days: 30
      });
      var el = $('hist-daily');
      el.innerHTML = '';
      rows.forEach(function (r) {
        var d = document.createElement('div');
        d.className = 'row';
        d.textContent =
          r.date + ' · 已用 ' + fmtSec(r.usedSeconds) + ' · ' + (r.underLimit ? '未超上限' : '超过上限');
        el.appendChild(d);
      });
    } else {
      var logs = await ScApi.request('GET', '/api/families/' + fid + '/history/contract', null, {
        limit: 50
      });
      var el2 = $('hist-contract');
      el2.innerHTML = '';
      logs.forEach(function (r) {
        var d = document.createElement('div');
        d.className = 'row';
        d.textContent =
          String(r.changedAt).replace('T', ' ').slice(0, 19) +
          ' · ' +
          r.operatorNickname +
          ' · 上限' +
          r.dailyLimitMinutes +
          '分 · 主题' +
          r.stickerThemeId +
          ' · ' +
          r.reason;
        el2.appendChild(d);
      });
    }
  }

  function bindNav() {
    document.querySelectorAll('.nav a').forEach(function (a) {
      a.addEventListener('click', function (e) {
        e.preventDefault();
        var v = a.dataset.view;
        show(v);
        if (v === 'parent-home') {
          if (!ScApi.getToken()) {
            alert('请先登录（家长建家或孩子加入）');
            return;
          }
          ScApi.request('GET', '/api/me')
            .then(function (me) {
              $('ph-code').textContent = me.joinCode || '—';
            })
            .catch(function (err) {
              log(err.message, true);
            });
        }
        if (v === 'settings')
          loadSettings().catch(function (err) {
            log(err.message, true);
          });
        if (v === 'child-timer') {
          if (!ScApi.getToken()) {
            alert('请先登录');
            return;
          }
          ScApi.request('GET', '/api/me')
            .then(function (me) {
              if (me.role !== 'CHILD') {
                alert('当前为家长账号，请用孩子流程加入家庭后再使用计时');
                show('landing');
                return;
              }
              return refreshChildTimer();
            })
            .catch(function (err) {
              log(err.message, true);
            });
        }
        if (v === 'summary')
          loadSummary().catch(function (err) {
            log(err.message, true);
          });
        if (v === 'history') {
          loadHistory('daily').catch(function (err) {
            log(err.message, true);
          });
          loadHistory('contract').catch(function (err) {
            log(err.message, true);
          });
        }
      });
    });
  }

  function init() {
    $('api-base').value = ScApi.getBase();
    $('api-base').addEventListener('change', function () {
      ScApi.setBase($('api-base').value.trim());
      log('API 地址已更新');
    });

    $('btn-save-base').addEventListener('click', function () {
      ScApi.setBase($('api-base').value.trim());
      log('已保存 API 地址');
    });

    $('btn-parent-create').addEventListener('click', parentCreate);
    $('btn-child-join').addEventListener('click', childJoin);
    $('btn-settings-save').addEventListener('click', function () {
      saveSettings().catch(function (e) {
        alert(e.message);
      });
    });
    $('btn-ct-start').addEventListener('click', function () {
      childStart().catch(function (e) {
        alert(e.message);
      });
    });
    $('btn-ct-end').addEventListener('click', function () {
      childEnd().catch(function (e) {
        alert(e.message);
      });
    });
    $('btn-logout').addEventListener('click', function () {
      ScApi.setToken('');
      ScApi.setFamilyId('');
      ScApi.setMockJsCode('');
      clearTick();
      log('已退出');
      loadMeSnippet();
      show('landing');
    });

    bindNav();

    trySilentLogin()
      .then(loadMeSnippet)
      .then(function () {
        if (!ScApi.getToken()) {
          show('landing');
          return;
        }
        return ScApi.request('GET', '/api/me').then(function (me) {
          $('ph-code').textContent = me.joinCode || '—';
          if (me.role === 'CHILD') {
            show('child-timer');
            return refreshChildTimer();
          }
          show('parent-home');
        });
      })
      .catch(function (e) {
        log(e.message, true);
        show('landing');
      });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
