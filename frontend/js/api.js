const FixiApi = (() => {
  const BASE = '/api';

  function token() {
    return localStorage.getItem('fixi_token');
  }

  async function request(path, options = {}) {
    const headers = Object.assign({}, options.headers || {});
    if (!(options.body instanceof FormData)) {
      headers['Content-Type'] = headers['Content-Type'] || 'application/json';
    }
    const t = token();
    if (t) headers.Authorization = `Bearer ${t}`;
    const res = await fetch(BASE + path, { ...options, headers });
    const text = await res.text();
    let data = null;
    try { data = text ? JSON.parse(text) : null; } catch { data = { message: text }; }
    if (!res.ok) {
      const err = new Error((data && data.message) || res.statusText || 'Request failed');
      err.status = res.status;
      err.data = data;
      throw err;
    }
    return data;
  }

  /** Fetch authenticated media (enquiry photos/audio) as a blob URL for <img>/<audio>. */
  async function mediaBlobUrl(path) {
    const headers = {};
    const t = token();
    if (t) headers.Authorization = `Bearer ${t}`;
    const res = await fetch(path.startsWith('/api') ? path : (BASE + path), { headers });
    if (!res.ok) throw new Error('Media unavailable');
    const blob = await res.blob();
    return URL.createObjectURL(blob);
  }

  const api = {
    get: (path) => request(path),
    post: (path, body) => request(path, { method: 'POST', body: body instanceof FormData ? body : JSON.stringify(body || {}) }),
    put: (path, body) => request(path, { method: 'PUT', body: JSON.stringify(body || {}) }),
    patch: (path, body) => request(path, { method: 'PATCH', body: JSON.stringify(body || {}) }),
    del: (path) => request(path, { method: 'DELETE' }),
    upload: (path, formData) => request(path, { method: 'POST', body: formData }),
    mediaBlobUrl,
    health: () => request('/health')
  };
  window.FixiApi = api;
  return api;
})();
