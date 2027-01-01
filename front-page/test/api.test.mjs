import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {runInNewContext} from 'node:vm';

const source = readFileSync(new URL('../js/api.js', import.meta.url), 'utf8');

// 为每个用例创建独立的浏览器环境，模拟本地会话、页面跳转和网络请求。
function client(fetch, port = '5173') {
  const storage = new Map([['fm_token', 'token7'], ['fm_user', '{}']]);
  const location = {port, pathname: '/pages/generation.html'};
  const localStorage = {getItem: key => storage.get(key), removeItem: key => storage.delete(key)};
  const api = runInNewContext(source + '\napi', {fetch, Headers, location, localStorage});
  return {api, storage, location};
}

test('创建草稿通过代理携带 JWT 并读取 201 响应中的 data', async () => {
  const {api} = client(async (url, {headers}) => {
    assert.equal(url, '/api/generations');
    assert.equal(headers.get('Authorization'), 'Bearer token7');
    assert.equal(headers.get('Content-Type'), 'application/json');
    return Response.json({code: 200, message: 'ok', data: {id: 12}}, {status: 201});
  });
  assert.deepEqual(await api('/api/generations', {method: 'POST', body: '{}'}), {id: 12});
});

test('Live Server 登录和注册不发送旧令牌', async () => {
  const {api} = client(async (url, {headers}) => {
    assert.ok(url.startsWith('http://localhost:8080/api/auth/'));
    assert.equal(headers.has('Authorization'), false);
    return Response.json({code: 200, message: 'ok', data: null});
  }, '5500');
  for (const path of ['/api/auth/login', '/api/auth/register']) {
    assert.equal(await api(path, {method: 'POST', body: '{}'}), null);
  }
});

for (const status of [401, 403]) {
  test(status + ' 返回错误信息，只有 401 清除会话并跳转', async () => {
    const {api, storage, location} = client(async () =>
      Response.json({code: status, message: '访问失败', data: null}, {status}));
    await assert.rejects(api('/api/decks'), /访问失败/);
    assert.equal(storage.size, status === 401 ? 0 : 2);
    assert.equal(location.href, status === 401 ? 'login.html' : undefined);
  });
}
