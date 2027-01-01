(() => {
  // 初始化与窗口事件
  renderIcons();
  landscape();
  window.addEventListener('resize', landscape);

  //------------------------------------------------------------------------------------------------------------------------------------------------
  // 图标与背景绘制
  function renderIcons() {
    // 页面用 data-icon 指定图标名，共享同一套 SVG 路径。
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
  }

  // 固定随机种子，让星空和山脊在窗口缩放时保持稳定。
  function landscape(){
   const c=document.getElementById('sky'),ctx=c.getContext('2d'),w=innerWidth,h=innerHeight,r=Math.min(devicePixelRatio,2);
   // 按屏幕像素密度放大画布，最高使用两倍分辨率以限制显存占用。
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
})();
