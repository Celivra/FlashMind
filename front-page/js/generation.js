'use strict';
const $ = id => document.getElementById(id);
const icons = {
 bolt:'M14 2 4 14h7l-1 8 10-12h-7Z',
 history:'M3 4v6h6M3 10a9 9 0 1 1 1 7M12 7v5l3 2',
 help:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M9 9a3 3 0 1 1 5 2c-1 1-2 1-2 3M12 17h.1',
 stars:'M10 3Q9 12 2 13q7 1 8 9 1-8 8-9-7-1-8-10ZM19 2v6M16 5h6',
 text:'M5 2h10l5 5v15H5ZM14 2v6h6M9 12h7M9 16h5',
 bulb:'M9 18c0-4-4-4-4-9a7 7 0 1 1 14 0c0 5-4 5-4 9ZM10 22h4',
 trash:'M3 6h18M6 6l1 15h10l1-15M9 6V3h6v3M10 10v7M14 10v7',
 deck:'M2 8l10-5 10 5-10 5ZM2 12l10 5 10-5M2 16l10 5 10-5',
 sliders:'M3 6h4m4 0h10M3 12h11m4 0h3M3 18h4m4 0h10M11 6a2 2 0 1 1-4 0 2 2 0 1 1 4 0M18 12a2 2 0 1 1-4 0 2 2 0 1 1 4 0M11 18a2 2 0 1 1-4 0 2 2 0 1 1 4 0'
};
document.querySelectorAll('[data-icon]').forEach(i=>{
 i.innerHTML='<svg viewBox="0 0 24 24" aria-hidden="true"><path d="'+icons[i.dataset.icon]+'"/></svg>';
});
// 固定随机种子，让星空和山脊在窗口缩放时保持稳定。
function landscape(){
 const c=$('sky'),ctx=c.getContext('2d'),w=innerWidth,h=innerHeight,r=Math.min(devicePixelRatio,2);
 c.width=w*r;c.height=h*r;ctx.scale(r,r);
 let seed=74;
 const rand=()=> (seed=seed*16807%2147483647)/2147483647;
 for(let i=0;i<900;i++){
  const x=rand()*w,y=rand()*h,size=rand()**5*1.25+.24;
  ctx.fillStyle='rgba(226,224,255,'+(.2+rand()*.65)+')';
  ctx.beginPath();ctx.arc(x,y,size,0,7);ctx.fill();
  if(size>1.4){ctx.fillRect(x-4,y,8,.6);ctx.fillRect(x,y-4,.6,8)}
 }
 for(let i=0;i<3;i++){
  ctx.save();ctx.translate(w*[.1,.49,.93][i],h*[.24,.15,.22][i]);ctx.rotate(-.48);
  const g=ctx.createLinearGradient(-115,0,0,0);g.addColorStop(0,'transparent');g.addColorStop(1,'#d7d4ff');
  ctx.fillStyle=g;ctx.fillRect(-115,0,115,1);ctx.restore();
 }
 const base=Math.min(h*.48,416);
 for(let layer=0;layer<6;layer++){
  const grad=ctx.createLinearGradient(0,base-100,0,base+330);
  grad.addColorStop(0,['#7862c3','#5149a1','#37347a','#25265c','#191a47','#111432'][layer]);grad.addColorStop(1,'#090b20');
  ctx.fillStyle=grad;ctx.beginPath();ctx.moveTo(0,h);
  for(let i=0;i<=640;i++){
   const t=i/640,a=t*12+layer*3;
   ctx.lineTo(t*w,base+layer*44-110*Math.pow(Math.abs(2*t-1),3)+32*Math.sin(a)+15*Math.cos(a*3)+7*Math.sin(a*7)+rand()*7);
  }
  ctx.lineTo(w,h);ctx.fill();
 }
}
landscape();window.addEventListener('resize',landscape);

const modal=$('modal'),content=$('content'),source=$('source'),count=$('count');
let busy=false,dirty=false,quantity=5,timer;
function note(message){
 const toast=$('toast');
 (modal.open?modal:document.body).append(toast);
 toast.textContent=message;toast.hidden=false;
 clearTimeout(timer);timer=setTimeout(()=>toast.hidden=true,4500);
}
function element(parent,tag,text){
 const el=document.createElement(tag);el.textContent=text;parent.append(el);return el;
}
function action(label,fn,primary=false,parent=$('actions')){
 const button=element(parent,'button',label);
 button.onclick=fn;if(primary)button.className='primary';return button;
}
function show(title){
 $('title').textContent=title;content.replaceChildren();$('actions').replaceChildren();
 $('toast').hidden=true;dirty=false;
 if(!modal.open)modal.showModal();
 content.scrollTop=0;
}
function closeModal(){
 if(!busy&&(!dirty||confirm('放弃尚未保存的修改？'))){dirty=false;modal.close()}
}
$('close').onclick=closeModal;
modal.oncancel=e=>{e.preventDefault();closeModal()};
window.onbeforeunload=e=>{if(dirty||busy){e.preventDefault();e.returnValue=true}};
// Live Server 只托管静态文件。其他环境继续使用同源代理。
const liveServer = ['http://127.0.0.1:5500', 'http://localhost:5500'].includes(location.origin);
const generationApi = liveServer
 ? 'http://' + location.hostname + ':8080/api/generations'
 : '/api/generations';

async function request(path='',method='GET',body){
 const res=await fetch(generationApi+path,{method,credentials:'include',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)});
 const data=await res.json().catch(()=>null);
 if(!res.ok||!data)throw Error(data?.message||'请求失败，请检查后端服务（'+res.status+'）');
 return data;
}
async function run(fn){
 if(busy)return;
 busy=true;
 const root=modal.open?modal:document;
 const controls=[...root.querySelectorAll('button,input,textarea')].filter(el=>!el.disabled);
 controls.forEach(el=>el.disabled=true);
 try{await fn()}catch(e){note(e instanceof TypeError?'无法连接后端，请检查 Spring Boot 服务及跨域配置。':e.message)}
 finally{busy=false;controls.forEach(el=>el.disabled=false)}
}
source.oninput=()=>{$('length').textContent=source.value.length.toLocaleString('en-US');$('clear').disabled=!source.value};
source.oninput();
$('clear').onclick=()=>{source.value='';source.oninput();source.focus()};
$('sample').onclick=()=>{
 if(source.value&&!confirm('用示例替换当前文本？'))return;
 source.value='光合作用是绿色植物利用光能，把二氧化碳和水转化为有机物并释放氧气的过程。叶绿体是光合作用的主要场所。\n\n光反应在类囊体薄膜上进行，水分解释放氧气，同时生成 ATP 和 NADPH。碳反应在叶绿体基质中进行，利用光反应产生的 ATP 和 NADPH 固定二氧化碳，合成有机物。';
 source.oninput();
};
const presets=document.querySelectorAll('.amount button');
function select(n){
 quantity=n;
 presets.forEach(b=>{const active=+b.textContent===n;b.classList.toggle('active',active);b.setAttribute('aria-pressed',active)});
}
presets.forEach(b=>b.onclick=()=>{count.value='';select(+b.textContent)});
count.oninput=()=>select(count.value?null:5);select(5);
$('generate').onsubmit=e=>{
 e.preventDefault();
 if(!source.value.trim())return note('请填写学习文本');
 const deckId=Number($('deck').value);
 if(!Number.isSafeInteger(deckId)||deckId<1)return note('请输入有效卡组 ID');
 run(async()=>{
  const button=$('submit'),original=button.innerHTML;
  button.textContent='正在提炼知识点…';
  try{
   const data=await request('','POST',{deckId,text:source.value,count:quantity??+count.value});
   preview(data);
  }finally{button.innerHTML=original}
 });
};
const statuses={PENDING:'待生成',GENERATING:'生成中',DRAFT:'待确认',SAVED:'已保存',FAILED:'生成失败'};
function historyPage(page=0){
 show('生成历史');element(content,'p','正在查询…');
 run(async()=>{
  try{
   const records=await request('?page='+page+'&size=10');
   content.replaceChildren();
   if(!records.length)element(content,'p',page?'已经到最后一页了。':'还没有生成记录。');
   for(const row of records){
    const b=action('',()=>run(async()=>preview(await request('/'+row.id),page)),false,content);
    b.className='record';
    element(b,'small',statuses[row.status]+' · '+row.count+' 张 · '+row.createdAt.replace('T',' '));
    element(b,'span',row.excerpt);
   }
   if(page)action('上一页',()=>historyPage(page-1));
   element($('actions'),'small','第 '+(page+1)+' 页');
   if(records.length===10)action('下一页',()=>historyPage(page+1));
  }catch(e){content.replaceChildren();element(content,'p',e.message);action('重试',()=>historyPage(page))}
 });
}
$('history').onclick=()=>historyPage();
function preview(data,page){
 show('闪卡预览 · '+statuses[data.status]);
 const path='/'+data.id,editable=data.status==='DRAFT';
 element(content,'small','卡组 #'+data.deckId+' · '+data.cards.length+' 张 · '+data.modelName);
 const details=element(content,'details','');element(details,'summary','查看原文');element(details,'p',data.source);
 if(data.error)element(content,'p',data.error);
 if(page!==undefined)action('返回历史',()=>{if(!dirty||confirm('放弃尚未保存的修改？'))historyPage(page)});
 if(['PENDING','GENERATING'].includes(data.status))action('刷新状态',()=>run(async()=>preview(await request(path),page)));
 if(data.status==='FAILED')action('重新填写',()=>{
  source.value=data.source;source.oninput();$('deck').value=data.deckId;count.value=data.requestedCount||5;count.oninput();closeModal();
 });
 function add(card){
  const article=element(content,'article',''),head=element(article,'div','');head.className='row';
  element(head,'small','问答卡');
  if(!editable){element(article,'h3',card.question);element(article,'p',card.answer);return}
  action('删除',()=>{article.remove();dirty=true},false,head);
  for(const [key,label,max] of [['question','问题',500],['answer','答案',3000]]){
   const input=element(article,'textarea','');input.value=card[key];input.rows=key==='question'?1:3;
   input.placeholder=label;input.setAttribute('aria-label',label);input.maxLength=max;input.oninput=()=>dirty=true;
  }
 }
 data.cards.forEach(add);
 if(!editable)return;
 action('＋ 添加卡片',()=>{
  if(content.querySelectorAll('article').length>=30)return note('最多 30 张卡片');
  add({question:'',answer:''});dirty=true;content.lastChild.querySelector('textarea').focus();
 });
 async function update(){
  if(!dirty)return;
  const cards=[...content.querySelectorAll('article')].map(a=>{
   const [q,r]=a.querySelectorAll('textarea');return {question:q.value.trim(),answer:r.value.trim()};
  });
  if(!cards.length||cards.some(c=>!c.question||!c.answer))throw Error('请保留至少一张卡片并填完整问答');
  data=await request(path+'/cards','PUT',{version:data.version,cards});dirty=false;
 }
 action('保存修改',()=>run(async()=>{await update();preview(data,page);note('草稿已保存')}));
 action('批量保存到卡组',()=>run(async()=>{
  await update();
  preview(await request(path+'/save','POST',{version:data.version}),page);note('已保存到卡组');
 }),true);
}
$('help').onclick=()=>{
 show('使用帮助');
 for(const text of ['1. 粘贴学习文本，或点击「填入示例」体验。文本最多 20,000 字符。','2. 输入你已有的卡组 ID，选择 1–30 张闪卡。短文本建议少选几张。','3. 生成后可增删和编辑问答。「保存修改」会更新草稿，「批量保存到卡组」会提交全部卡片。','4. 从「生成历史」继续编辑草稿或查看已保存的卡片。'])element(content,'p',text);
};
