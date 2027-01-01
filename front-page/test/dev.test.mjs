import test from 'node:test';
import assert from 'node:assert/strict';
import {createServer} from 'node:http';
import {once} from 'node:events';
import {createDevServer} from '../dev.mjs';

// 由系统分配空闲端口，测试结束后关闭服务，避免影响正在运行的开发服务器。
async function listen(t, server) {
  server.listen(0, '127.0.0.1');
  await once(server, 'listening');
  t.after(() => server.close());
  return server.address().port;
}

test('页面及其脚本和样式可访问，非公开文件与不存在的资源返回 404', async t => {
  const base = 'http://127.0.0.1:' + await listen(t, createDevServer());
  for (const page of ['login', 'decks', 'cards', 'generation']) {
    const res = await fetch(base + '/pages/' + page + '.html?deckId=1');
    assert.equal(res.status, 200);
    assert.equal(res.headers.get('cache-control'), 'no-store');
    for (const [, file] of (await res.text()).matchAll(/(?:src|href)="([^"]+\.(?:js|css))"/g)) {
      const asset = await fetch(new URL(file, res.url));
      assert.equal(asset.status, 200, file);
      assert.match(asset.headers.get('content-type'), file.endsWith('.js') ? /javascript/ : /css/);
      await asset.text();
    }
  }
  for (const path of ['/dev.mjs', '/js/missing.js', '/js/%2e%2e%2fdev.mjs', '/test/api.test.mjs']) {
    assert.equal((await fetch(base + path)).status, 404);
  }
  assert.equal((await fetch(base)).url, base + '/pages/generation.html');
});

test('代理保留 JWT、请求方法、参数、正文及后端状态码', async t => {
  const backendPort = await listen(t, createServer(async (req, res) => {
    let body = '';
    for await (const chunk of req) body += chunk;
    res.writeHead(201, {'Content-Type':'application/json'});
    res.end(JSON.stringify([req.url, req.method, req.headers.authorization, body]));
  }));
  const port = await listen(t, createDevServer({backendPort}));
  for (const route of ['auth/login', 'decks', 'cards/1', 'generations/2/save']) {
    const path = '/api/' + route + '?page=2';
    const res = await fetch('http://127.0.0.1:' + port + path, {
      method:'POST', headers:{Authorization:'Bearer test'}, body:'{"id":7}'
    });
    assert.equal(res.status, 201);
    assert.deepEqual(await res.json(), [path, 'POST', 'Bearer test', '{"id":7}']);
  }
});

test('后端断开或超时返回统一的错误响应', async t => {
  const backendPort = await listen(t, createServer(req => {
    if (req.url === '/api/offline') req.socket.destroy();
  }));
  const port = await listen(t, createDevServer({backendPort, timeout: 200}));
  for (const [name, code] of [['offline', 502], ['slow', 504]]) {
    const res = await fetch('http://127.0.0.1:' + port + '/api/' + name);
    assert.equal(res.status, code);
    const body = await res.json();
    assert.equal(body.code, code);
    assert.equal(body.data, null);
    assert.ok(body.message);
  }
});
