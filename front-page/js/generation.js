'use strict';

// 功能逻辑
requireLogin();
const $ = id => document.getElementById(id);
// 从闪卡列表进入时预填卡组，实际归属仍由服务端校验。
const initialDeck = new URLSearchParams(location.search).get('deckId');
if (/^[1-9][0-9]*$/.test(initialDeck)) $('deck').value = initialDeck;
const modal=$('modal'),content=$('content'),source=$('source'),count=$('count');
let busy=false,dirty=false,quantity=5,timer;
const presets=document.querySelectorAll('.amount button');

function closeModal(){
 if(!busy&&(!dirty||confirm('放弃尚未保存的修改？'))){dirty=false;modal.close()}
}
$('close').onclick=closeModal;
modal.oncancel=e=>{e.preventDefault();closeModal()};
window.onbeforeunload=e=>{if(dirty||busy){e.preventDefault();e.returnValue=true}};
function request(path='',method='GET',body){
 return api('/api/generations'+path,{method,body:JSON.stringify(body)});
}
// 防止重复提交。结束后只恢复本次操作前可用的控件。
async function run(fn){
 if(busy)return;
 busy=true;
 const root=modal.open?modal:document;
 const controls=[...root.querySelectorAll('button,input,textarea')].filter(el=>!el.disabled);
 controls.forEach(el=>el.disabled=true);
 try{await fn()}catch(e){note(e instanceof TypeError?'无法连接后端，请检查 Spring Boot 服务及跨域配置。':e.message)}
 finally{busy=false;controls.forEach(el=>el.disabled=false)}
}

source.oninput=renderSourceState;
source.oninput();
$('clear').onclick=()=>{source.value='';source.oninput();source.focus()};
$('sample').onclick=()=>{
 if(source.value&&!confirm('用示例替换当前文本？'))return;
 source.value='光合作用是绿色植物利用光能，把二氧化碳和水转化为有机物并释放氧气的过程。叶绿体是光合作用的主要场所。\n\n光反应在类囊体薄膜上进行，水分解释放氧气，同时生成 ATP 和 NADPH。碳反应在叶绿体基质中进行，利用光反应产生的 ATP 和 NADPH 固定二氧化碳，合成有机物。';
 source.oninput();
};

function select(n){
 quantity=n;
 renderPresets(n);
}
presets.forEach(b=>b.onclick=()=>{count.value='';select(+b.textContent)});
count.oninput=()=>select(count.value?null:5);select(5);
$('generate').onsubmit=e=>{
 e.preventDefault();
 if(!source.value.trim())return note('请填写学习文本');
 const deckId=Number($('deck').value);
 if(!Number.isSafeInteger(deckId)||deckId<1)return note('请输入有效卡组 ID');
 run(async()=>{
  const restoreButton=showGenerating();
  try{
   const data=await request('','POST',{deckId,text:source.value,count:quantity??+count.value});
   preview(data);
  }finally{restoreButton()}
 });
};

// 生成历史页码从 0 开始，与卡组和闪卡列表的分页约定不同。
function historyPage(page=0){
 showHistoryLoading();
 run(async()=>{
  try{
   const records=await request('?page='+page+'&size=10');
   renderHistory(records,page);
  }catch(e){showHistoryError(e.message,page)}
 });
}
$('history').onclick=()=>historyPage();
$('help').onclick=showHelp;

function loadPreview(id,page){
 return run(async()=>preview(await request('/'+id),page));
}

function refill(data){
  source.value=data.source;source.oninput();$('deck').value=data.deckId;count.value=data.requestedCount||5;count.oninput();closeModal();
}

// 历史详情与新生成结果共用预览弹窗，只有草稿状态允许增删和编辑。
function preview(data,page){
 const path='/'+data.id;
 // 提交修改后用服务端返回的新版本替换本地草稿，后续入库时需要该版本号。
 async function update(){
  if(!dirty)return;
  const cards=[...content.querySelectorAll('article')].map(a=>{
   const [q,r]=a.querySelectorAll('textarea');return {question:q.value.trim(),answer:r.value.trim()};
  });
  if(!cards.length||cards.some(c=>!c.question||!c.answer))throw Error('请保留至少一张卡片并填完整问答');
  data=await request(path+'/cards','PUT',{version:data.version,cards});dirty=false;
 }

 function saveDraft(){
  return run(async()=>{
   await update();
   preview(data,page);
   note('草稿已保存');
  });
 }

 function saveToDeck(){
  return run(async()=>{
   await update();
   preview(await request(path+'/save','POST',{version:data.version}),page);
   note('已保存到卡组');
  });
 }

 renderPreview(data,page,saveDraft,saveToDeck);
}

//------------------------------------------------------------------------------------------------------------
// 页面渲染与样式

const statuses={PENDING:'待生成',GENERATING:'生成中',DRAFT:'待确认',SAVED:'已保存',FAILED:'生成失败'};

function renderSourceState(){
 $('length').textContent=source.value.length.toLocaleString('en-US');
 $('clear').disabled=!source.value;
}

function renderPresets(n){
 presets.forEach(b=>{const active=+b.textContent===n;b.classList.toggle('active',active);b.setAttribute('aria-pressed',active)});
}

function showGenerating(){
 const button=$('submit'),original=button.innerHTML;
 button.textContent='正在提炼知识点…';
 return ()=>{button.innerHTML=original};
}

// 原生模态框打开时，提示也要放入对话框内才能显示在遮罩上方。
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

function showHistoryLoading(){
 show('生成历史');element(content,'p','正在查询…');
}

function showHistoryError(message,page){
 content.replaceChildren();
 element(content,'p',message);
 action('重试',()=>historyPage(page));
}

function renderHistory(records,page){
 content.replaceChildren();
 if(!records.length)element(content,'p',page?'已经到最后一页了。':'还没有生成记录。');
 for(const row of records){
  const b=action('',()=>loadPreview(row.id,page),false,content);
  b.className='record';
  element(b,'small',statuses[row.status]+' · '+row.count+' 张 · '+row.createdAt.replace('T',' '));
  element(b,'span',row.excerpt);
 }
 if(page)action('上一页',()=>historyPage(page-1));
 element($('actions'),'small','第 '+(page+1)+' 页');
 if(records.length===10)action('下一页',()=>historyPage(page+1));
}

function renderPreview(data,page,saveDraft,saveToDeck){
 show('闪卡预览 · '+statuses[data.status]);
 const editable=data.status==='DRAFT';
 element(content,'small','卡组 #'+data.deckId+' · '+data.cards.length+' 张 · '+data.modelName);
 const details=element(content,'details','');element(details,'summary','查看原文');element(details,'p',data.source);
 if(data.error)element(content,'p',data.error);
 if(page!==undefined)action('返回历史',()=>{if(!dirty||confirm('放弃尚未保存的修改？'))historyPage(page)});
 if(['PENDING','GENERATING'].includes(data.status))action('刷新状态',()=>loadPreview(data.id,page));
 if(data.status==='FAILED')action('重新填写',()=>refill(data));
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
 action('保存修改',saveDraft);
 action('批量保存到卡组',saveToDeck,true);
}

function showHelp(){
 show('使用帮助');
 for(const text of ['1. 粘贴学习文本，或点击「填入示例」体验。文本最多 20,000 字符。','2. 输入你已有的卡组 ID，选择 1–30 张闪卡。短文本建议少选几张。','3. 生成后可增删和编辑问答。「保存修改」会更新草稿，「批量保存到卡组」会提交全部卡片。','4. 从「生成历史」继续编辑草稿或查看已保存的卡片。'])element(content,'p',text);
}
