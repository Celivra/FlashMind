const API_BASE = 'http://localhost:8080';

function getToken() { return localStorage.getItem('fm_token'); }

async function fetchJson(url, options = {}) {
  const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
  const token = getToken();
  if (token) headers['Authorization'] = 'Bearer ' + token;

  const res = await fetch(url, { ...options, headers });
  const body = await res.json().catch(() => null);

  if (res.status === 401) {
    clearSession();
    if (!location.pathname.endsWith('login.html')) location.href = 'login.html';
    throw new Error(body?.message || '登录已过期');
  }
  if (!res.ok || !body) throw new Error(body?.message || '请求失败');
  return body;
}

async function api(path, options = {}) {
  const body = await fetchJson(API_BASE + path, options);
  if (body.code !== 200) throw new Error(body.message || '请求失败');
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
function requireLogin() {
  if (!getToken()) { location.href = 'login.html'; }
}
