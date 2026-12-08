const FixiAuth = (() => {
  const KEYS = { token: 'fixi_token', user: 'fixi_user' };

  function saveSession(auth) {
    localStorage.setItem(KEYS.token, auth.token);
    localStorage.setItem(KEYS.user, JSON.stringify(auth));
  }

  function clear() {
    localStorage.removeItem(KEYS.token);
    localStorage.removeItem(KEYS.user);
  }

  function user() {
    try { return JSON.parse(localStorage.getItem(KEYS.user) || 'null'); } catch { return null; }
  }

  /** Normalize role from AuthResponse (string enum or {name}). */
  function roleOf(u = user()) {
    if (!u) return '';
    const r = u.role;
    if (r && typeof r === 'object' && r.name) return String(r.name).toUpperCase();
    return String(r || '').toUpperCase();
  }

  function isLoggedIn() { return !!localStorage.getItem(KEYS.token); }

  /** True when account role is PROVIDER (approved or pending application). */
  function isProviderAccount() {
    return roleOf() === 'PROVIDER';
  }

  function providerVerificationStatus() {
    const u = user();
    return u && u.verificationStatus ? String(u.verificationStatus).toUpperCase() : null;
  }

  /** Provider profile id (providers.id) when role is PROVIDER. */
  function providerProfileId() {
    if (!isProviderAccount()) return null;
    const u = user();
    const id = u && u.profileId != null ? Number(u.profileId) : NaN;
    return Number.isFinite(id) ? id : null;
  }

  function requireRole(roles, redirect) {
    const u = user();
    const role = roleOf(u);
    if (!u || !roles.map(r => String(r).toUpperCase()).includes(role)) {
      window.location.href = redirect || '/pages/customer/login.html';
      return false;
    }
    return true;
  }

  async function login(email, password) {
    const normalized = String(email || '').trim().toLowerCase();
    const auth = await FixiApi.post('/auth/login', { email: normalized, password });
    saveSession(auth);
    return auth;
  }

  async function refreshMe() {
    if (!isLoggedIn()) return null;
    try {
      const auth = await FixiApi.get('/auth/me');
      if (auth && auth.token) saveSession(auth);
      return auth;
    } catch (ex) {
      // Only drop the session on definitive auth failure — keep token on
      // network / 5xx so My account and role routing stay intact.
      const status = ex && ex.status;
      if (status === 401 || status === 403) clear();
      return null;
    }
  }

  function dashboardFor(role) {
    const r = String(role?.name || role || '').toUpperCase();
    if (r === 'ADMIN') return '/pages/admin/dashboard.html';
    if (r === 'PROVIDER') return '/pages/provider/dashboard.html';
    return '/pages/customer/dashboard.html';
  }

  const api = {
    saveSession, clear, user, roleOf, isLoggedIn, requireRole, login, refreshMe, dashboardFor,
    isProviderAccount, providerVerificationStatus, providerProfileId
  };
  // Classic-script `const` is not `window.FixiAuth` — expose for window.* checks in ui.js.
  window.FixiAuth = api;
  return api;
})();
