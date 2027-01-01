// node front-page/dev.mjs   本地同源代理，避免修改后端 CORS 配置。
import {createServer,request} from 'node:http';
import {readFile} from 'node:fs/promises';
const files = new Map();
for (const page of ['generation','login','decks','cards']) files.set('/pages/'+page+'.html','text/html');
for (const script of ['api','auth','generation','decks','cards']) files.set('/js/'+script+'.js','text/javascript');
for (const style of ['generation','common']) files.set('/css/'+style+'.css','text/css');
createServer(async(req,res)=>{
 const path=req.url.split('?')[0];
 if(path==='/'){res.writeHead(302,{Location:'/pages/generation.html'});return res.end()}
 if(/^\/api\/generations(?:\/\d+(?:\/(?:cards|save))?)?$/.test(path)){
  const proxy=request({hostname:'127.0.0.1',port:process.env.BACKEND_PORT||8080,path:req.url,method:req.method,headers:req.headers,timeout:110000},r=>{
   res.writeHead(r.statusCode,r.headers);r.pipe(res);
  });
  proxy.on('timeout',()=>proxy.destroy());
  proxy.on('error',()=>{if(!res.headersSent)res.writeHead(502,{'Content-Type':'application/json'});res.end(JSON.stringify({message:'无法连接 FlashMind 后端，请检查 Spring Boot 服务。'}))});
  return req.pipe(proxy);
 }
 if(!files.has(path)){res.writeHead(404);return res.end()}
 res.setHeader('Content-Type',files.get(path)+'; charset=utf-8');
 res.end(await readFile(new URL('.'+path,import.meta.url)));
}).listen(5173,'127.0.0.1',()=>console.log('http://127.0.0.1:5173'));
