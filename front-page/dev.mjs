// node front-page/dev.mjs
import {createServer, request} from 'node:http';
import {readFile} from 'node:fs/promises';
import {pathToFileURL} from 'node:url';

const host = '127.0.0.1';
// 仅向浏览器提供页面、脚本和样式，避免暴露开发脚本和测试文件。
const assets = [
  [/^\/pages\/[\w-]+\.html$/, 'text/html'],
  [/^\/js\/[\w-]+\.js$/, 'text/javascript'],
  [/^\/css\/[\w-]+\.css$/, 'text/css'],
];

// 流式转发请求和响应，保留原始查询参数、认证头和后端状态码。
function proxyApi(req, res, backendPort, timeout) {
  const upstream = request({
    hostname: host, port: backendPort, method: req.method, path: req.url,
    headers: req.headers, timeout
  }, response => {
    res.writeHead(response.statusCode, response.headers);
    response.on('error', () => res.destroy());
    response.pipe(res);
  });

  function fail(code, message) {
    if (res.destroyed || res.writableEnded) return;
    // 响应已开始后不能再发送 JSON 错误体，直接终止不完整的响应。
    if (res.headersSent) return res.destroy();
    res.writeHead(code, {'Content-Type': 'application/json; charset=utf-8'});
    res.end(JSON.stringify({code, message, data: null}));
  }
  upstream.on('timeout', () => {
    fail(504, '后端响应超时，请稍后重试。');
    upstream.destroy();
  });
  upstream.on('error', () => fail(502, '无法连接 FlashMind 后端，请检查 Spring Boot 服务。'));
  res.on('close', () => upstream.destroy());
  req.pipe(upstream);
}

export function createDevServer({backendPort = 8080, timeout = 110000} = {}) {
  return createServer(async (req, res) => {
    const path = req.url.split('?')[0];
    res.setHeader('Cache-Control', 'no-store');
    if (path.startsWith('/api/')) return proxyApi(req, res, backendPort, timeout);
    if (!['GET', 'HEAD'].includes(req.method)) {
      return res.writeHead(405, {Allow: 'GET, HEAD'}).end();
    }
    if (path === '/') return res.writeHead(302, {Location: '/pages/generation.html'}).end();
    const asset = assets.find(([pattern]) => pattern.test(path));
    if (!asset) return res.writeHead(404).end();
    try {
      const data = await readFile(new URL('.' + path, import.meta.url));
      res.writeHead(200, {'Content-Type': asset[1] + '; charset=utf-8'});
      res.end(data);
    } catch (error) {
      res.writeHead(error.code === 'ENOENT' ? 404 : 500).end();
    }
  });
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const port = Number(process.env.PORT ?? 5173);
  const backendPort = Number(process.env.BACKEND_PORT ?? 8080);
  if (![port, backendPort].every(p => Number.isInteger(p) && p > 0 && p <= 65535)
      || port === backendPort || port === 5500) {
    console.error('PORT 和 BACKEND_PORT 须为不同的有效端口，前端 5500 预留给 Live Server。');
    process.exit(1);
  }
  const server = createDevServer({backendPort});
  server.on('error', error => {
    console.error(error.code === 'EADDRINUSE' ? '端口 ' + port + ' 已被占用，请设置其他 PORT。' : error.message);
    process.exitCode = 1;
  });
  server.listen(port, host, () => console.log('http://' + host + ':' + port + '  →  Spring Boot :' + backendPort));
}
