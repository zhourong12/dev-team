(function (global) {
  function getBase() {
    return localStorage.getItem('sc_api_base') || 'http://127.0.0.1:8080';
  }

  function setBase(url) {
    localStorage.setItem('sc_api_base', url.replace(/\/$/, ''));
  }

  function getToken() {
    return localStorage.getItem('sc_token') || '';
  }

  function setToken(t) {
    if (t) localStorage.setItem('sc_token', t);
    else localStorage.removeItem('sc_token');
  }

  function getFamilyId() {
    return localStorage.getItem('sc_family_id') || '';
  }

  function setFamilyId(id) {
    if (id) localStorage.setItem('sc_family_id', String(id));
    else localStorage.removeItem('sc_family_id');
  }

  function getMockJsCode() {
    return localStorage.getItem('sc_mock_js_code') || '';
  }

  function setMockJsCode(code) {
    if (code) localStorage.setItem('sc_mock_js_code', code);
    else localStorage.removeItem('sc_mock_js_code');
  }

  function buildUrl(path, query) {
    var base = getBase();
    var u = base + path;
    if (query && typeof query === 'object' && Object.keys(query).length) {
      var qs = Object.keys(query)
        .map(function (k) {
          return encodeURIComponent(k) + '=' + encodeURIComponent(String(query[k]));
        })
        .join('&');
      u += (path.indexOf('?') >= 0 ? '&' : '?') + qs;
    }
    return u;
  }

  function request(method, path, body, query) {
    var opts = {
      method: method || 'GET',
      headers: { 'Content-Type': 'application/json' }
    };
    var tok = getToken();
    if (tok) opts.headers['Authorization'] = 'Bearer ' + tok;
    if (body && method !== 'GET') opts.body = JSON.stringify(body);
    return fetch(buildUrl(path, method === 'GET' ? query : undefined), opts).then(function (res) {
      return res.text().then(function (text) {
        var data = text ? JSON.parse(text) : {};
        if (!res.ok) {
          var err = (data && data.error) || res.statusText || '请求失败';
          throw new Error(err);
        }
        return data;
      });
    });
  }

  global.ScApi = {
    getBase: getBase,
    setBase: setBase,
    getToken: getToken,
    setToken: setToken,
    getFamilyId: getFamilyId,
    setFamilyId: setFamilyId,
    getMockJsCode: getMockJsCode,
    setMockJsCode: setMockJsCode,
    request: request
  };
})(typeof window !== 'undefined' ? window : this);
