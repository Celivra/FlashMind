// dev.mjs 代理所有业务接口，Live Server 直接请求本机后端。
const API_BASE = location.port === '5500' ? 'http://localhost:8080' : '';

function getToken() { return localStorage.getItem('fm_token'); }

// 统一处理登录凭证和响应格式。调用方直接使用 data，失败时捕获异常。
async function api(path, options = {}) {
  const headers = new Headers(options.headers);
  if (options.body != null && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  const token = getToken();
  if (token && path !== '/api/auth/login' && path !== '/api/auth/register') {
    headers.set('Authorization', 'Bearer ' + token);
  }

  const res = await fetch(API_BASE + path, { ...options, headers });
  const body = await res.json().catch(() => null);
  if (res.status === 401 || body?.code === 401) {
    // 旧请求可能在重新登录后才返回 401，不能清除新会话。
    if (token === getToken()) {
      clearSession();
      if (!location.pathname.endsWith('login.html')) location.href = 'login.html';
    }
    throw new Error(body?.message || '登录已过期');
  }
  if (!res.ok || body?.code !== 200) {
    throw new Error(body?.message || '请求失败（HTTP ' + res.status + '）');
  }
  return body.data;
}

function saveSession(token, user) {
  localStorage.setItem('fm_token', token);
  localStorage.setItem('fm_user', JSON.stringify(user));
}
function clearSession() {
  localStorage.removeItem('fm_token');
  localStorage.removeItem('fm_user');
}
function currentUser() {
  try { return JSON.parse(localStorage.getItem('fm_user')); } catch { return null; }
}
// 这里只检查本地是否有令牌，令牌是否有效由后端校验。
function requireLogin() {
  if (!getToken()) { location.href = 'login.html'; }
}
