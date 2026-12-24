(async()=>{const out=[],W=ms=>new Promise(r=>setTimeout(r,ms));
const H=(e,r)=>{const s=getComputedStyle(e,'::before'),i=s.content!=='none'?parseFloat(s.top):0;return r.height-2*Math.min(0,i||0)};
const chk=n=>{const d=document.querySelector('.screen').getBoundingClientRect();const bad=[];
 document.querySelectorAll('.screen *').forEach(e=>{if(e.closest('.trend,.fchips,.rcs,.vid,.sr,svg,#pip')||!e.offsetWidth)return;const r=e.getBoundingClientRect();
  if(e.matches('.sw,.cl2'))return;if(r.right>d.right+1||r.left<d.left-1)bad.push('넘침 '+(e.className||e.tagName)+' '+Math.round(r.right-d.right)+' '+e.textContent.slice(0,14));
  else if(e.matches('button,.vin,.time,.big,dd,b,h1,h2,small,span,p')&&e.scrollWidth>e.clientWidth+2&&e.clientWidth&&getComputedStyle(e).display!=='inline')bad.push('잘림 '+(e.className||e.tagName)+' '+(e.scrollWidth-e.clientWidth)+' '+(e.value||e.textContent).slice(0,14));
  if(e.matches('button:not(.sbar):not(.sw)')&&!e.disabled&&(H(e,r)<(e.closest('.shade,.hud,.pip')?43:47)||r.width<43))bad.push('작은 버튼 '+(e.className||e.dataset.a)+' '+Math.round(r.width)+'x'+Math.round(r.height));
  if(e.matches('button')&&!e.textContent.trim()&&!e.getAttribute('aria-label')&&!e.hasAttribute('aria-hidden'))bad.push('이름 없는 버튼 '+e.outerHTML.slice(0,60))});
 const yo=(document.querySelector('.screen').innerText.match(/[가-힣]*요(?=[\s.?!,)]|$)/g)||[]).filter(w=>!/^(필요|주요|요)$/.test(w));if(yo.length)bad.push('말투 '+yo.slice(0,4).join());
 const m=document.querySelector('.scroll');if(m&&m.clientHeight<140)bad.push('본문 높이 '+m.clientHeight);
 if(bad.length)out.push(n+': '+[...new Set(bad)].slice(0,5).join(' | '))};
for(const kind of ['base','long','empty'])for(const [w,fs] of [[412,1],[360,1.3],[320,1],[320,2],[412,2]]){
 TL.data(kind);TL.env('w='+w);TL.env('fs='+fs);await W(30);const t=kind+' '+w+' '+fs*100+'% ';
 chk(t+'홈');ACT.goStat();for(const k of ['day','week','month']){ACT.sPer(k);UI.so=k==='day'?2:1;UI.sm=k==='day'?'sets':'vol';UI.spart=PARTS.find(q=>agg(...span(k,UI.so)).parts[q])||null;render();chk(t+'통계 '+k)}UI.recView='cal';UI.sm='sets';UI.stack=[];for(const k of ['help','privacy','license','terms']){ACT.doc(k);if(k==='license')ACT.lic(1);chk(t+'문서 '+k);UI.stack=[]}ENV.notif='off';ENV.alarm=false;ACT.tab('settings');chk(t+'설정 권한꺼짐');ENV.notif='on';ENV.alarm=true;startFree();chk(t+'자유운동');ACT.qPart('하체');document.querySelector('[data-a=qAdd]').click();chk(t+'바로고르기');ACT.tab('home');chk(t+'홈 진행중');dropActive();ACT.wipe();chk(t+'삭제확인');UI.sheet=null;UI.stack=[];ACT.newEx();chk(t+'새종목');UI.stack=[];for(const k of ['routines','records','settings']){ACT.tab(k);chk(t+k)}
 if(S.routines[0]){ACT.editRoutine(S.routines[0].id);chk(t+'루틴편집');UI.stack=[];startRoutine(S.routines[0].id)}else{startFree();chk(t+'빈운동');ACT.addEx();ACT.pickEx(CATALOG[0].id);ACT.addSel();const s=S.active.items[0].sets[0];s.w=20;s.r=10;render()}
 chk(t+'운동');lastTap={};document.querySelector('.set.now .ck').click();chk(t+'휴식중');ACT.toggleT();chk(t+'멈춤');ACT.addEx();chk(t+'종목');UI.q='없는종목이름';UI.stack[1].x=1;render();chk(t+'검색없음');pop(true);
 ACT.timer();chk(t+'타이머');pop();ACT.itemRest(S.active.items[0].id);chk(t+'휴식시트');UI.sheet=null;ACT.itemMenu(S.active.items[0].id);chk(t+'메뉴');UI.sheet=null;
 const x=S.active.items[0].sets[0];x.r=(+x.r||1)+1;ACT.finish();chk(t+'종료');goto_('chat');UI.shade=true;render();chk(t+'알림창');UI.shade=false;goto_('sysset');chk(t+'휴대폰설정');goto_('recents');chk(t+'최근앱');goto_('app');ACT.finish();ACT.sFinish();chk(t+'요약');ACT.recEdit();chk(t+'기록수정');delete top_().d;UI.stack=[];ACT.exercise(CATALOG[0].id);chk(t+'종목상세')}
TL.env('fs=1');TL.env('w=412');TL.data('base');return out})()
