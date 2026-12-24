/* ===== I. 컴포넌트 (Compose: Composable 단위) ===== */
const IC={cup:'M8 4h8v5a4 4 0 01-8 0zM8 5.5H4.5a3.5 3.5 0 003.7 4M16 5.5h3.5a3.5 3.5 0 01-3.7 4M12 13v4M8.5 20h7M10 17h4',disc:'M12 4a8 8 0 100 16 8 8 0 000-16zM12 10a2 2 0 100 4 2 2 0 000-4z',drop:'M5 5h6v5h4v5h4v4',sun:'M12 8a4 4 0 100 8 4 4 0 000-8zM12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M18.7 5.3l-1.4 1.4M6.7 17.3l-1.4 1.4',moon:'M19.5 14.5A8 8 0 019.5 4.5a8 8 0 1010 10z',help:'M12 3.5a8.5 8.5 0 100 17 8.5 8.5 0 000-17zM9.5 9.5a2.5 2.5 0 114 2c-1 .7-1.5 1.2-1.5 2.2M12 16.8h.01',home:'M4 11l8-7 8 7v9h-5v-6H9v6H4z',list:'M8 6h12M8 12h12M8 18h12M4 6h.01M4 12h.01M4 18h.01',cal:'M4 6h16v14H4zM4 10h16M8 3v4M16 3v4',gear:'M4 7h9M17 7h3M4 17h3M11 17h9M15 4.5v5M9 14.5v5',play:'M8 5l11 7-11 7z',pause:'M8 5v14M16 5v14',check:'M5 12.5l4.5 4.5L19 7.5',plus:'M12 5v14M5 12h14',more:'M12 5h.01M12 12h.01M12 19h.01',back:'M15 5l-7 7 7 7',search:'M11 4a7 7 0 100 14 7 7 0 000-14zM16 16l4.5 4.5',x:'M6 6l12 12M18 6L6 18',up:'M6 15l6-6 6 6',down:'M6 9l6 6 6-6',right:'M9 5l7 7-7 7',trash:'M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13',edit:'M4 20l1-4L16 5l3 3L8 19z',copy:'M8 8h12v12H8zM16 8V4H4v12h4',timer:'M12 6a7.5 7.5 0 100 15 7.5 7.5 0 000-15zM12 10v4M9.5 2.5h5',pip:'M3 5h18v14H3zM12 12h6v4h-6z',bell:'M6 16V11a6 6 0 1112 0v5l2 2H4zM10 21h4',skip:'M6 5l9 7-9 7zM18 5v14',lock:'M6 11h12v9H6zM9 11V8a3 3 0 016 0v3',msg:'M4 5h16v11H10l-5 4v-4H4z',vid:'M3 6h12v12H3zM15 11l6-4v10l-6-4z',full:'M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5',alert:'M12 4l9 16H3zM12 10v4M12 17h.01',file:'M6 3h8l4 4v14H6zM14 3v4h4',info:'M12 4a8 8 0 100 16 8 8 0 000-16zM12 11v5M12 8h.01',reset:'M5 12a7 7 0 107-7H7M10 2L7 5l3 3',bat:'M3 8h15v8H3zM21 11v2',wifi:'M3 9.5a13 13 0 0118 0M6.5 13a8 8 0 0111 0M12 17.5h.01',sq:'M6 6h12v12H6z',ci:'M12 5a7 7 0 100 14 7 7 0 000-14z',box:'M4 8h16v12H4zM3 4h18v4H3zM10 12h4'};
const ic=(n,c='')=>`<svg class="i ${c}" viewBox="0 0 24 24" aria-hidden="true"><path d="${IC[n]}"/></svg>`;
const A=(a,p)=>`data-a="${a}"${p!==undefined?` data-p="${esc(p)}"`:''}`;
const btn=(l,a,p,c='p',x='')=>`<button class="btn ${c}" ${A(a,p)} ${x}>${l}</button>`;
const ib=(i,label,a,p,x='')=>`<button class="ib" aria-label="${esc(label)}" ${A(a,p)} ${x}>${ic(i)}</button>`;
const sw=(on,label,a,p)=>`<button class="sw" role="switch" aria-checked="${!!on}" aria-label="${esc(label)}" ${A(a,p)}></button>`;
const chips=(arr,cur,a)=>`<div class="fchips">${arr.map(([v,l])=>`<button class="fc" aria-pressed="${cur===v}" ${A(a,v)}>${esc(l)}</button>`).join('')}</div>`;
const bar=(t,acts='')=>`<header class="bar">${ib('back','뒤로','pop')}<h1>${t}</h1>${acts}</header>`;
const blocks=()=>`<div class="blocks" data-blocks aria-hidden="true"></div>`;
const T=(k='left')=>`<span data-tt="${k}">${k==='left'?mmss(left()):''}</span>`;
function print_(w){const max={};return`<div class="print" aria-hidden="true">${w.items.map(i=>{const e=ex(i.exId),Z=i.sets.filter(s=>s.k!=='u'),m=Math.max(...Z.map(s=>mag(e,s)||0),1);return!Z.length?'':`<span>${Z.map(s=>`<i style="height:${Math.max(12,Math.round(mag(e,s)/m*100))}%"></i>`).join('')}</span>`}).join('')}</div>`}
function setBars(e,sets,prev){
  const m=Math.max(...sets.map(s=>mag(e,s)||0),...(prev||[]).map(s=>mag(e,s)||0),1),K=slots(sets),B=prev?slotMap(prev):{};
  return`<ul class="sbars">${sets.map((s,i)=>{const p=B[K[i].key];return`<li ${isMain(s)?'':'class="sx"'}>${isMain(s)?'':`<small>${K[i].sn}</small>`}<div class="col" aria-hidden="true"><i style="height:${Math.max(4,mag(e,s)/m*100)}%"></i>${p?`<u style="bottom:${mag(e,p)/m*100}%"></u>`:''}</div><span class="num">${setH(e,s)}</span></li>`}).join('')}</ul>`;
}
const recRow=w=>{const t=totals(w);return`<li><button class="rec" ${A('record',w.id)}><span class="x"><b>${esc(w.name)}</b><small>${dt(w.startAt)} · ${C('t',elK(w.endAt-w.startAt))} · ${C('d',t.sets+'세트')}</small></span>${print_(w)}</button></li>`};
const fail=t=>`<div class="notice bad" role="alert"><p><b>${t}</b>다른 기능은 그대로 쓸 수 있습니다.</p>${btn('다시 시도','retryRec',undefined,'t')}</div>`;
/* 안내: 한 번에 하나만 */
function notice(){
  const o=UI.off;
  if((ENV.notif!=='on'||!ENV.chGo)&&!o.n)return`<div class="notice"><button class="np" ${A('goSet','noti')}><b>알림이 꺼져 있습니다</b>다른 앱에서 남은 시간을 볼 수 없습니다.</button>${btn('허용','notifOn',undefined,'t')}${ib('x','안내 닫기','off','n')}</div>`;
  if(!ENV.alarm&&!o.a)return`<div class="notice"><button class="np" ${A('goSet','noti')}><b>종료 알림이 늦을 수 있습니다</b>정시 알림을 허용하면 제시간에 알립니다.</button>${btn('허용','sysset',undefined,'t')}${ib('x','안내 닫기','off','a')}</div>`;
  if(ENV.pip&&live()&&!S.settings.pip&&!S.settings.pipHint)return`<div class="notice"><button class="np" ${A('goSet','noti')}><b>작은 창으로도 볼 수 있습니다</b>다른 앱 위에 남은 시간을 띄웁니다.</button>${btn('켜기','pipOn',undefined,'t')}${ib('x','안내 닫기','pipNo')}</div>`;
  return'';
}
const saveBanner=()=>UI.saveErr?`<div class="notice bad" role="alert" style="margin:.25rem var(--gut)"><p><b>저장 공간이 부족합니다</b>방금 바꾼 내용이 저장되지 않았습니다.</p>${btn('다시 저장','retrySave',undefined,'t')}</div>`:'';

/* --- 휴식 독 --- */
function dock(full){
  const t=S.timer;
  if(!t)return full?`<div class="dock idle"><span class="muted">${nowDrop()?'쉬지 않고 드롭 세트':'휴식 '+dur(curRest())}</span>${btn(ic('timer','rs')+'휴식 시작','manual',undefined,'t')}</div>`:'';
  if(t.st==='ready')return full?`<div class="dock idle"><span class="num" style="font-size:1.5rem;font-weight:700">${mmss(t.left)}</span>${btn(ic('play')+'시작','restart',undefined,'t')}</div>`:'';
  if(t.st==='over'){const n=t.kind==='rest'&&nextSet();return`<div class="dock over"><p><b>휴식 끝</b>${n?esc(ex(n.it.exId).name)+' '+slotName(n.it.sets,n.x)+' 차례':t.kind==='rest'&&S.active?'남은 세트 없음':'휴식 타이머'}</p>${t.kind==='solo'?ib('reset','다시 시작','restart'):''}${ib('x','닫기','endT')}</div>`}
  const pz=t.st==='pause',nm=esc(timerName(t));
  if(!full)return`<div class="dock mini ${pz?'paused':''}"><button class="time" ${A('timer')} aria-label="타이머 크게 보기">${T()}</button><div class="lab2"><span class="cl2">${pz?'멈춤 · ':''}${nm}</span>${blocks()}</div>${ib(pz?'play':'pause',pz?'재개':'일시정지','toggleT')}</div>`;
  return`<div class="dock ${pz?'paused':''}"><div class="r1"><button class="time" ${A('timer')} aria-label="타이머 크게 보기">${T()}</button><div class="lab2">${pz?'<b>멈춤</b><br>':''}<span class="cl2">${nm}</span></div>${ENV.pip?ib('pip','작은 창으로 보기','pipNow'):''}</div>${blocks()}<div class="acts"><button ${A('adj',-15)} aria-label="15초 줄이기">−15초</button><button class="k" ${A('toggleT')}>${pz?'재개':'일시정지'}</button><button ${A('adj',15)} aria-label="15초 늘리기">+15초</button><button ${A('endT')}>${t.kind==='solo'?'종료':'건너뛰기'}</button></div></div>`;
}
const nowDrop=()=>{const n=nextSet();return!!n&&n.s.k==='d'&&n.x>0&&n.it.sets[n.x-1].done};
const curRest=()=>{const n=nextSet(),it=S.active&&(S.active.items.find(i=>i.id===UI.openItem)||(n&&n.it));return it?restFor(it):S.settings.rest};

/* --- 홈 --- */
const setsN=r=>r.items.reduce((n,i)=>n+mainN(i.sets),0);
const byOld=()=>S.routines.map(r=>({r,l:ENV.recFail?null:S.workouts.find(w=>w.routineId===r.id)})).sort((a,b)=>(a.l?a.l.startAt:0)-(b.l?b.l.startAt:0));
/* 제목 줄 전체를 누르면 이동 */
const hgo=(t,a,p,label)=>`<h2 class="h2"><button class="hgo" ${A(a,p)} aria-label="${t}, ${label}">${t}${ic('right')}</button></h2>`;
const PRE=[30,60,90,120,180];
const presets=(a,cur)=>`<div class="presets ${a==='pick'?'pick':''}">${PRE.map(s=>`<button ${A(a,s)} aria-label="${dur(s)}${a==='solo'?' 타이머 시작':''}" ${a==='pick'?`aria-pressed="${cur===s}"`:''}><span class="bk" aria-hidden="true">${'<i></i>'.repeat(s/15)}</span><b>${s<120?s:s/60}<small style="font:600 .8125rem var(--txt)">${s<120?'초':'분'}</small></b></button>`).join('')}</div>`;
/* 이번 주 한 칸 = 하루 */
function week_(){if(ENV.recFail)return'';const[a]=span('week',0),R=agg(...span('week',0)),td=new Date().getDay(),D=[...WD].map((d,i)=>{const s=new Date(a);s.setDate(s.getDate()+i);const n=R.L.filter(w=>dk(w.startAt)===dk(s)).length;return`<span class="${n?'on':''} ${i===td?'td':''}"><i>${n?ic('check'):''}</i>${d}</span>`}).join('');
  return`<button class="wk7" aria-label="이번 주 운동 ${R.n}회, 통계 보기" ${A('goStat')}><span class="ds" aria-hidden="true">${D}</span><span class="wt"><b class="num ${R.n?'cd':''}">${R.n}회</b><small>${R.ms?C('t',elK(R.ms)):'이번 주'}</small></span>${ic('right')}</button>`}
function vHome(){
  const a=S.active,rs=byOld(),nx=rs.find(x=>x.r.items.length);
  let top='';
  if(a){const d=a.items.reduce((n,i)=>n+doneN(i),0),t=a.items.reduce((n,i)=>n+mainN(i.sets),0),n=nextSet();
    top=`<section class="hot"><div class="hs"><div class="hc"><h2>${esc(a.name)}</h2><p class="clock num ct">${T('elapsed')}</p></div>${n?`<div class="nowf">${figure(ex(n.it.exId),true)}</div>`:''}</div><p class="sub">${t?`${C('d',d)}/${t}세트`:'종목 없음'}${n?` · 다음 ${esc(ex(n.it.exId).name)} ${slotName(n.it.sets,n.x)}`:''}</p>${btn('이어하기','resume',undefined,'p w')}</section>`}
  else if(nx){const r=nx.r,n=r.items.length;top=`<section class="hero start"><div class="hs"><div class="hc nxr"><h2>다음 루틴</h2><p class="nt1">${esc(r.name)}</p><p class="sub">${ENV.recFail?'':(nx.l?ago(nx.l.startAt):'아직 하지 않음')+'<br>'}${n}종목 · ${setsN(r)}세트</p></div><div class="hm">${bodyMap(partLoad(r.items))}</div></div>${btn(ic('play','f')+'루틴 시작','start',r.id,'p w')}${btn('자유 운동 시작','free',undefined,'t w')}</section>`}
  else top=`<section class="hero start"><div class="hs"><div class="hc nxr"><h2>자유 운동</h2><p class="sub">운동 시간을 재면서<br>종목을 고릅니다.</p></div><div class="hm">${bodyMap(PALL)}</div></div>${btn(ic('play','f')+'운동 시작','free',undefined,'p w')}</section>`;
  const L=a?rs:rs.filter(x=>x!==nx);
  return`<header class="bar top"><h1 class="brand">Setive</h1><span class="muted">${dt(Date.now())}</span>${ib('help','도움말','doc','help')}</header><div class="scroll" data-sk="home">${week_()}${top}
  ${!S.routines.length?`<h2 class="h2">기본 루틴</h2>${starterRows()}`:!L.length?'':`<h2 class="h2">${a?'루틴으로 시작':'다른 루틴'}</h2><ul class="rows">${L.map(({r,l})=>`<li class="rt"><button class="x wf" ${A('editRoutine',r.id)}><span class="tb">${bodyMap(partLoad(r.items))}</span><span><b>${esc(r.name)}</b><small>${l?ago(l.startAt)+' · ':''}${r.items.length}종목 · ${setsN(r)}세트</small></span></button><button class="go" aria-label="${esc(r.name)} 시작" ${A('start',r.id)}>${ic('play','f')}</button></li>`).join('')}</ul>`}
  ${hgo('휴식 타이머','timer',undefined,'시간 직접 입력')}${presets('solo')}
  ${S.workouts.length?hgo('최근 운동','tab','records','전체 기록'):'<h2 class="h2">최근 운동</h2>'}${ENV.recFail?fail('기록을 불러오지 못했습니다'):S.workouts.length?`<ul class="rows">${S.workouts.slice(0,4).map(recRow).join('')}</ul>`:'<p class="muted">아직 운동 기록이 없습니다.</p>'}</div>`;
}
/* --- 루틴 --- */
/* 루틴 한 개: 쓰는 부위, 지난 기록에서 계산한 숫자, 볼륨 변화, 종목 그림 */
function routineRow(r,next){
  const H=ENV.recFail?[]:S.workouts.filter(w=>w.routineId===r.id),l=H[0],n=setsN(r),V=H.slice(0,6).map(w=>totals(w).vol).reverse(),mx=Math.max(...V,1),d=V.length>1?V.at(-1)-V.at(-2):0;
  return`<li class="rb"><div class="rr">${`<button class="x" ${A('editRoutine',r.id)}><b>${esc(r.name)}</b><small>${next?'<em class="nx">다음 차례</em>':''}${l?ago(l.startAt)+' · '+H.length+'회 완료':'아직 기록 없음'}</small></button>`}${ib('more',r.name+' 메뉴','routineMenu',r.id)}<button class="go" aria-label="${esc(r.name)} 시작" ${A('start',r.id)}>${ic('play','f')}</button></div>
  ${r.items.length?`<div class="rbm"><span class="rbf">${bodyMap(partLoad(r.items))}</span><dl class="rbs"><div><dt>세트</dt><dd class="cn">${n}</dd></div>${H.length?`<div><dt>평균 시간</dt><dd class="ct">${Math.round(H.reduce((a,w)=>a+w.endAt-w.startAt,0)/H.length/6e4)}<small>분</small></dd></div>`:''}${mx>1?`<div class="rbv"><dt>지난 볼륨</dt><dd class="cw">${V.at(-1).toLocaleString()}<small>${unit()}</small></dd></div>${V.length>1?`<div class="rbt"><span aria-hidden="true">${V.map(x=>`<i style="height:${Math.max(8,x/mx*100)}%"></i>`).join('')}</span><small>${d?`이전보다 ${d>0?C('d','▲ '+d.toLocaleString()+unit()):'▼ '+(-d).toLocaleString()+unit()}`:'이전과 같음'}</small></div>`:''}`:''}</dl></div>
  <ul class="rbx">${r.items.map(i=>{const e=ex(i.exId);return`<li><button ${A('exercise',e.id)}><span class="tf">${thumb(e)}</span><b>${esc(e.name)}</b><small>${(s=>s&&!setErr(e,s)?setH(e,s)+'<br>':s&&s.r?C('r',s.r+'회')+'<br>':'')(main1(i.sets))}${mainN(i.sets)}세트</small></button></li>`}).join('')}</ul>`:'<p class="muted">종목 없음</p>'}</li>`}
/* 부위로 종목 찾기 */
const PALL={가슴:1,등:1,어깨:1,이두:1,삼두:1,하체:1,둔근:1,복부:1};
const partNav=()=>`<ul class="pnv">${PARTS.map(k=>`<li><button ${A('browsePart',k)}><span>${k==='유산소'?figure(ex(exByName('러닝머신'))):bodyMap(k==='전신'?PALL:{[k]:1})}</span><b>${k}</b><small>${allEx().filter(e=>e.part===k).length}개</small></button></li>`).join('')}</ul>`;
function vRoutines(){
  const nx=!S.active&&S.routines.length>1&&(byOld().find(x=>x.r.items.length)||{}).r;
  return`<header class="bar top"><h1>루틴</h1>${ib('plus','루틴 만들기','newRoutine')}</header><div class="scroll" data-sk="routines">${S.routines.length?`<ul class="rows">${S.routines.map(r=>routineRow(r,r===nx)).join('')}</ul>`:`<div class="empty"><b>아직 루틴이 없습니다</b><p class="muted">자주 하는 종목을 묶어 한 번에 시작합니다.</p>${btn('루틴 만들기','newRoutine')}</div>`}
  <h2 class="h2">기본 루틴</h2>${starterRows()}
  ${hgo('종목 찾아보기','browse',undefined,'전체 '+allEx().length+'개')}${partNav()}<ul class="rows" style="margin-top:1rem"><li><button class="opt" ${A('myEx')}><span class="x"><b>내 종목</b></span>${S.exercises.length?`<span class="muted">${S.exercises.length}개</span>`:''}${ic('right')}</button></li></ul></div>`;
}
const kindBtn=(it,s,x)=>{const K=slots(it.sets)[x];return`<button class="sn ${isMain(s)?'':'kx'}" aria-label="${K.name} 종류 바꾸기" ${A('dKind',it.id+','+s.id)}>${K.sn}</button>`};
const setFields=(e,s,key,cls='')=>{const f=(k,lab,mode)=>`<input class="vin k${k} ${UI.errs[s.id]&&UI.errs[s.id][1]===k?'bad':''}" id="f-${key}-${k}" data-in="${key},${k}" inputmode="${mode}" autocomplete="off" maxlength="7" placeholder="–" value="${esc(k==='w'?wv(s):s[k])}" aria-label="${lab}" ${UI.errs[s.id]?'aria-invalid="true"':''}>`;
  return[has(e,'w')?[f('w',(e.type==='s'?'보조 중량 ':e.type==='a'?'추가 중량 ':'중량 ')+unit(),'decimal'),unit()]:null,has(e,'r')?[f('r','횟수','numeric'),'회']:null,has(e,'t')?[f('t','시간 초','numeric'),'초']:null].filter(Boolean)};
function vRoutine(p){
  const d=p.d;
  return`${bar(p.isNew?'새 루틴':'루틴 편집')}<div class="scroll" data-sk="routine"><label class="fld" style="margin-top:.25rem"><span>루틴 이름</span><input class="in ${p.err?'bad':''}" id="rname" data-df="name" maxlength="40" value="${esc(d.name)}" placeholder="예: 가슴·삼두" ${p.err?'aria-invalid="true" aria-describedby="rerr"':''}></label>${p.err?`<p class="err" id="rerr" style="margin-top:.375rem">${ic('alert')}${p.err}</p>`:''}
  <h2 class="h2">종목 ${d.items.length||''}</h2>${d.items.length?`<ul class="rows">${d.items.map((it,i)=>{const e=ex(it.exId);return`<li style="padding:.625rem 0"><div class="rh" style="display:flex;align-items:center;gap:.25rem .5rem"><span class="tf">${thumb(e)}</span><b style="flex:1;min-width:0;line-height:1.3">${esc(e.name)}</b>${ib('up',e.name+' 위로','rMove',it.id+',-1',i?'':'disabled')}${ib('down',e.name+' 아래로','rMove',it.id+',1',i<d.items.length-1?'':'disabled')}${ib('trash',e.name+' 빼기','rDel',it.id)}</div>${it.sets.map((s,x)=>`<div class="set1">${kindBtn(it,s,x)}${setFields(e,s,it.id+','+s.id).map(([h,u])=>h+`<span>${u}</span>`).join('')}${ib('x',slotName(it.sets,x)+' 빼기','rsDel',it.id+','+s.id,it.sets.length>1?'':'disabled')}</div>`).join('')}<div class="addrow">${btn(ic('plus')+'세트','rsAdd',it.id,'t')}${btn(ic('timer')+'휴식 '+(it.rest?dur(it.rest):'기본 '+dur(exRest(it.exId)??S.settings.rest)),'rRest',it.id,'t')}</div></li>`}).join('')}</ul>`:'<p class="muted">종목을 추가하고 목표 세트를 정합니다.</p>'}${btn(ic('plus')+'종목 추가','rAdd',undefined,'t add')}</div><div class="foot">${btn('저장','rSave',undefined,'p')}</div>`;
}
/* --- 종목 --- */
function found(){const q=UI.q.replace(/\s/g,'').toLowerCase();return allEx().filter(e=>(!UI.part||e.part===UI.part||e.sub.includes(UI.part))&&(!UI.eq||e.eq===UI.eq)&&(!q||[e.name,e.en,...e.alias].some(n=>n.replace(/[\s-]/g,'').toLowerCase().includes(q))))}
const exListHtml=p=>{const L=found();return L.length?`<p class="muted" style="font-size:.875rem;padding:.5rem 0 0">${L.length}개</p><ul class="rows">${L.map(e=>{const on=p.sel.includes(e.id);return`<li class="rt pk"><button class="x wf" ${A(p.mode==='browse'?'exercise':'pickEx',e.id)} ${p.mode==='browse'?'':`aria-pressed="${on}"`}><span class="tf">${thumb(e)}</span><span><b>${esc(e.name)}</b><small>${e.part}${e.sub.length?' · '+e.sub.join(', '):''} · ${e.eq}${e.custom?' · 내 종목':''}</small></span></button>${p.mode==='browse'?ic('right'):`${ib('info',e.name+' 자세히','exercise',e.id)}<span aria-hidden="true" style="width:1.75rem;height:1.75rem;border-radius:var(--r-s);display:grid;place-items:center;border:2px solid ${on?'var(--done)':'var(--ctl)'};background:${on?'var(--done)':'transparent'};color:var(--surface)">${on?ic('check'):''}</span>`}</li>`}).join('')}</ul>`:`<div class="empty"><b>${UI.q?`‘${esc(UI.q)}’ 종목이 없습니다`:'조건에 맞는 종목이 없습니다'}</b><p class="muted">직접 만들면 바로 기록할 수 있습니다.</p>${btn(ic('plus')+'새 종목 만들기','newEx')}${UI.part||UI.eq?btn('조건 지우기','clearF',undefined,'t'):''}</div>`};
function vPicker(p){return`${bar(p.mode==='browse'?'종목':'종목 추가',ib('plus','새 종목 만들기','newEx'))}<div style="padding:0 var(--gut);display:grid;flex:none"><label class="sr" for="q">종목 검색</label><div class="qr"><input class="in" id="q" type="search" data-q value="${esc(UI.q)}" placeholder="종목 이름, 영문, 줄임말" autocomplete="off">${ib('x','검색어 지우기','clearQ')}</div>${chips([['','전체 부위'],...PARTS.map(x=>[x,x])],UI.part,'part')}${chips([['','전체 기구'],...EQS.map(x=>[x,x])],UI.eq,'eq')}</div><div class="scroll" data-sk="picker" id="exlist">${exListHtml(p)}</div>${p.mode!=='browse'?`<div class="foot">${btn(p.sel.length?p.sel.length+'개 추가':'추가','addSel',undefined,'p',p.sel.length?'':'disabled')}</div>`:''}`}
function best(e,h){const L=h.flatMap(x=>x.it.sets).filter(isMain);if(!L.length)return'';const mx=f=>Math.max(...L.map(f).map(x=>x||0)),cell=(t,v,c)=>`<div><dt>${t}</dt><dd class="c${c}">${v}</dd></div>`,u=x=>`<small>${x}</small>`;
  return`<h2 class="h2">나의 기록</h2><dl class="stat bst">${has(e,'w')?cell(e.type==='s'?'최소 보조':'최고 중량',f1(Math.round((e.type==='s'?Math.min(...L.map(s=>conv(N(s.w),s.u||'kg',unit()))):mx(s=>conv(N(s.w),s.u||'kg',unit())))*10)/10)+u(unit()),'w'):''}${has(e,'r')?cell('한 세트 최다',mx(s=>+s.r)+u('회'),'r'):cell('최장 시간',dur(mx(s=>+s.t)),'t')}${cell('완료한 세트',L.length+u('세트'),'d')}</dl>`}
function vExercise(p){
  const e=ex(p.id),h=ENV.recFail?[]:perfs(p.id);
  return`${bar(esc(e.name),e.custom?ib('more','종목 메뉴','exMenu',e.id):'')}<div class="scroll" data-sk="ex"><div class="demo">${figure(e,true)}${bodyMap(partLoad([{exId:e.id,sets:[1]}]))}</div><p class="lgd"><span><i></i>주로 쓰는 부위 ${e.part}</span>${e.sub.length?`<span><i class="l"></i>함께 쓰는 부위 ${e.sub.join(', ')}</span>`:''}</p><p class="muted" style="margin-top:.5rem">${e.en?esc(e.en)+'<br>':''}${e.eq} · ${TYPES[e.type]}${e.archived?' · 목록에서 숨김':''}</p><button class="opt" ${A('exRest',e.id)} style="margin-top:.75rem;border-block:1px solid var(--line)">${ic('timer')}<span class="x"><b>기본 휴식</b></span><span>${exRest(e.id)?dur(exRest(e.id)):'공통 '+dur(S.settings.rest)}</span>${ic('right')}</button>${best(e,h)}${vGraph(p,e)}<h2 class="h2">지난 기록</h2>${ENV.recFail?fail('지난 기록을 불러오지 못했습니다'):h.length?`<ul class="rows">${h.slice(0,8).map(({w,it})=>`<li style="padding:.75rem 0"><button style="min-height:3rem;font-weight:700" ${A('record',w.id)}>${dt(w.startAt)} · ${esc(w.name)}</button>${setBars(e,it.sets)}</li>`).join('')}</ul>`:'<p class="muted">이 종목의 기록이 없습니다.</p>'}</div>`;
}
const TYSMP={w:{w:60,r:12},b:{r:12},a:{w:10,r:8},s:{w:20,r:8},t:{t:60}};
function vExForm(p){
  const d=p.d,lock=p.id&&perfs(p.id).length,F={stand:null,...figOpts(d.part,d.eq)},opt=n=>`<small class="muted">${n}</small>`;
  const tile=(on,a,k,pic,l=k)=>`<button class="tl" aria-pressed="${on}" ${A(a,k)}><span>${pic}</span><b>${l}</b></button>`;
  const ty=(k,l)=>`<span class="x"><b>${l}</b></span><span class="num">${setH({type:k},{...TYSMP[k],u:unit()})}</span>`;
  return`${bar(p.id?'종목 수정':'새 종목')}<div class="scroll" data-sk="exf"><div class="demo">${figure({...d,custom:true},true)}${bodyMap(partLoad_(d))}</div><p class="lgd"><span><i></i>주로 쓰는 부위 ${d.part}</span>${d.sub.length?`<span><i class="l"></i>함께 쓰는 부위 ${d.sub.join(', ')}</span>`:''}</p>
  <label class="fld"><span>종목 이름</span><input class="in ${p.err?'bad':''}" id="ename" data-df="name" maxlength="40" value="${esc(d.name)}" placeholder="예: 랜드마인 프레스" ${p.err?'aria-invalid="true" aria-describedby="eerr"':''}></label>${p.err?`<p class="err" id="eerr" style="margin-top:.375rem">${ic('alert')}${p.err}</p>`:''}
  <h2 class="h2">주로 쓰는 부위</h2><div class="tls" role="group" aria-label="주로 쓰는 부위">${PARTS.map(k=>tile(d.part===k,'exPart',k,partMan(k))).join('')}</div>
  <h2 class="h2">함께 쓰는 부위${opt('선택')}</h2><div class="wrapc" role="group" aria-label="함께 쓰는 부위">${PARTS.filter(x=>x!==d.part).map(x=>`<button class="fc" aria-pressed="${d.sub.includes(x)}" ${A('subT',x)}>${x}</button>`).join('')}</div>
  <h2 class="h2">기구</h2><div class="tls eq" role="group" aria-label="기구">${EQS.map(k=>tile(d.eq===k,'exEq',k,eqIcon(k))).join('')}</div>
  <h2 class="h2">비슷한 동작${opt('그림에 사용')}</h2><ul class="rbx pickf" data-x="${d.part}${d.eq}">${Object.entries(F).map(([k,e])=>`<li><button aria-pressed="${(d.fig||'stand')===k}" ${A('exFig',k)}><span class="tf">${e?thumb(e):figure({custom:true,part:d.part,sub:[],eq:'맨몸',type:'b'})}</span><b>${e?esc(e.name):'기본 자세'}</b></button></li>`).join('')}</ul>
  <h2 class="h2">기록 방식</h2>${lock?`<ul class="rows"><li class="opt">${ty(d.type,TYPES[d.type])}</li></ul><p class="muted" style="font-size:.875rem;margin-top:.375rem">이미 기록이 있어 바꿀 수 없습니다.</p>`:`<ul class="rows" role="radiogroup" aria-label="기록 방식">${Object.entries(TYPES).map(([k,l])=>`<li role="none"><button class="opt" role="radio" aria-checked="${d.type===k}" ${A('exType',k)}><span class="rd" aria-hidden="true"></span>${ty(k,l)}</button></li>`).join('')}</ul>`}
  <label class="fld" style="margin-top:1.75rem"><span>다른 이름 <small class="muted">선택, 쉼표로 구분</small></span><input class="in" data-df="alias" maxlength="80" value="${esc(d.alias)}" placeholder="예: 영문 이름, 줄임말"></label></div><div class="foot">${btn(p.id?'저장':p.pick?'만들고 추가':'만들기','exSave')}</div>`}
/* --- 운동 진행 --- */
function delta(e,s,p){if(!p||!s.done)return'';const u=unit();if(has(e,'w')){const d=conv(N(s.w),s.u,u)-conv(N(p.w),p.u,u);if(Math.abs(d)>.05)return(d>0?'▲ ':'▼ ')+f1(Math.abs(Math.round(d*10)/10))+u}const d=e.type==='t'?s.t-p.t:s.r-p.r;return d?(d>0?'▲ ':'▼ ')+Math.abs(d)+(e.type==='t'?'초':'회'):'같음'}
function setRow(it,s,i,e,pv,now){
  const f=setFields(e,s,it.id+','+s.id),er=UI.errs[s.id],K=slots(it.sets)[i],p=pv&&pv[K.key],stp=unit()==='kg'?2.5:5,q=(k,d,l)=>`<button class="c${k==='t'?'t':k}" ${A('step',[it.id,s.id,k,d])}>${l}</button>`,dl=delta(e,s,p);
  return`<div class="set ${f.length<2?'one':''} ${s.done?'done':''} ${now?'now':''} ${UI.popId===s.id?'pop':''}" data-set="${s.id}"><button class="sn ${isMain(s)?'':'kx'}" aria-label="${K.name} 메뉴" ${A('setMenu',it.id+','+s.id)}>${K.sn}</button><div class="pv">${p?esc(setTxt(e,p)):'<span aria-label="지난 기록 없음">–</span>'}${dl?`<em class="${dl[0]==='▲'?'cd':''}">${dl}</em>`:''}</div>${f.map(([h,u],x)=>`<div class="vw v${x+1}" data-u="${u}">${h}</div>`).join('')}<button class="ck" ${s.done||now?`aria-pressed="${!!s.done}"`:'aria-disabled="true"'} aria-label="${K.name} ${s.done?'완료 취소':now?'완료':'대기'}" ${A('check',it.id+','+s.id)}>${ic(s.done||now?'check':'ci')}</button>${now?`<div class="quick ${f.length<2?'two':''}">${has(e,'w')?q('w',-stp,'−'+stp+unit())+q('w',stp,'+'+stp+unit()):''}${has(e,'r')?q('r',-1,'−1회')+q('r',1,'+1회'):''}${has(e,'t')?q('t',-5,'−5초')+q('t',5,'+5초'):''}</div>`:''}${er?`<p class="err" role="alert">${ic('alert')}${er[0]}</p>`:''}</div>`;
}
/* 운동 중 바로 고르기: 자주 한 종목부터. 누르면 곧바로 추가하고 펼침 */
function quickPick(a){
  const used={};S.workouts.forEach(w=>w.items.forEach(i=>used[i.exId]=(used[i.exId]||0)+1));
  const inn=new Set(a.items.map(i=>i.exId)),L=allEx().filter(e=>!inn.has(e.id)&&(!UI.qp||e.part===UI.qp)).map((e,i)=>[e,used[e.id]||0,i]).sort((x,y)=>y[1]-x[1]||x[2]-y[2]).slice(0,5);
  return`<section class="qk"><h2 class="h2">종목 고르기</h2>${chips([['','자주 한 종목'],...PARTS.map(x=>[x,x])],UI.qp,'qPart')}<ul class="rows">${L.map(([e])=>{const lp=lastPerf(e.id);return`<li><button class="rt wf" aria-label="${esc(e.name)} 추가" ${A('qAdd',e.id)}><span class="tf">${thumb(e)}</span><span class="x"><b>${esc(e.name)}</b><small>${lp?ago(lp.w.startAt)+' · '+setH(e,main1(lp.sets)):e.part+' · '+e.eq}</small></span><span class="pl">${ic('plus')}</span></button></li>`}).join('')}<li><button class="opt" ${A('addEx')}><span class="x"><b>전체 종목</b></span>${ic('right')}</button></li></ul></section>`}
function vWorkout(){
  const a=S.active,d=a.items.reduce((n,i)=>n+doneN(i),0),t=a.items.reduce((n,i)=>n+mainN(i.sets),0),n=nextSet();
  return`<header class="bar wk">${ib('back','뒤로','pop')}<h1>${esc(a.name)}</h1>${ib('more','운동 메뉴','wMenu')}${btn('종료','finish',undefined,'t')}</header>
  <div class="rail"><p class="clock num ct" role="timer" aria-label="운동 시간">${T('elapsed')}</p>${t?`<div class="rp"><span class="num">${C('d',d)}/${t}세트</span><div class="tr" aria-hidden="true">${a.items.map(i=>`<span style="--n:${mainN(i.sets)}">${i.sets.filter(isMain).map(s=>`<i class="${s.done?'on':''}"></i>`).join('')}</span>`).join('')}</div></div>`:''}</div>${saveBanner()}
  <div class="scroll" data-sk="workout">${a.note?`<button class="nt" ${A('note')}>${esc(a.note)}</button>`:''}${ENV.recFail?`<div style="margin-bottom:.5rem">${fail('지난 기록을 불러오지 못했습니다')}</div>`:''}${(x=>x?`<div style="margin-bottom:.625rem">${x}</div>`:'')(notice())}
  ${a.items.length?a.items.map(it=>{const e=ex(it.exId),op=it.id===UI.openItem,dn=doneN(it),tn=mainN(it.sets),all=it.sets.length>0&&it.sets.every(s=>s.done);
    if(!op)return`<section class="ex"><button class="exh" aria-expanded="false" ${A('open',it.id)}><span class="tf">${thumb(e)}</span><span class="x"><b>${esc(e.name)}</b><small>${it.sets.length&&it.sets[0]?((s=>setErr(e,s)?tn+'세트':setH(e,s))(it.sets.find(s=>!s.done)||it.sets[0])):''}${it.note?' · 메모':''}</small></span><span class="cnt ${all?'all':''}">${all?ic('check'):''}${dn}/${tn}</span>${ic('down')}</button></section>`;
    const lp=lastPerf(it.exId),f=setFields(e,it.sets[0]||{id:'_'},'_,_').length,cur=n&&n.it.id===it.id?n.s.id:null,pvm=lp&&slotMap(lp.sets);
    return`<section class="ex open"><div class="exo"><button class="exf" aria-label="${esc(e.name)} 동작 보기" ${A('exercise',e.id)}>${figure(e,true)}</button><h2>${esc(e.name)}</h2>${ib('more',e.name+' 메뉴','itemMenu',it.id)}</div><div class="exm"><button class="link" ${A('itemRest',it.id)}>${ic('timer','rs')}휴식 ${dur(restFor(it))}</button>${canPlate(e)?`<button class="link" ${A('plate',it.id)}>${ic('disc')}원판</button>`:''}<button class="link" ${A('exercise',it.exId)}>지난 기록</button>${it.newGoal?'<span class="tag">새 목표 적용</span>':''}</div>${it.note?`<button class="nt" ${A('note',it.id)}>${esc(it.note)}</button>`:''}
    <div class="sets ${f<2?'one':''}"><div class="sr0" aria-hidden="true"><span>세트</span><span>${lp?ago(lp.w.startAt):'지난 기록'}</span>${has(e,'w')?`<span class="v1 cw">${e.type==='s'?'보조 ':e.type==='a'?'추가 ':''}${unit()}</span>`:''}${has(e,'r')?`<span class="cr ${f<2?'v1':''}">횟수</span>`:''}${has(e,'t')?'<span class="v1 ct">초</span>':''}<span>완료</span></div>${it.sets.map((s,i)=>setRow(it,s,i,e,pvm,s.id===cur)).join('')}</div><div class="addrow">${btn(ic('plus')+'세트 추가','addSet',it.id,'t')}</div></section>`}).join(''):''}
  ${a.routineId?btn(ic('plus')+'종목 추가','addEx',undefined,'t add'):quickPick(a)}</div>`;
}
/* --- 타이머 화면 --- */
function vTimer(){
  const t=S.timer,on=live(),st=t&&t.st,pre=UI.solo??S.settings.rest;
  if(!t||st==='ready'){const v=t?t.left:pre;return`${bar('휴식 타이머')}<div class="scroll" data-sk="timer"><div class="tm"><div class="face idle"><p class="st">대기 중</p><p class="big">${mmss(v)}</p></div><div style="margin-top:1rem">${presets('pick',v)}</div><div class="fld"><span class="lab">직접 입력</span><div class="ms"><input class="in num" id="tmin" data-ms="m" inputmode="numeric" maxlength="2" aria-label="분" value="${Math.floor(v/60)}">분<input class="in num" id="tsec" data-ms="s" inputmode="numeric" maxlength="2" aria-label="초" value="${v%60}">초</div></div>${UI.msErr?`<p class="err" role="alert" style="margin-top:.5rem">${ic('alert')}1초부터 60분까지 입력할 수 있습니다</p>`:''}${btn(ic('play','f')+'시작','soloGo',undefined,'p w','style="margin-top:1.25rem;min-height:3.75rem;font-size:1.125rem"')}</div></div>`}
  const solo=t.kind==='solo',pz=st==='pause';
  return`${bar(solo?'휴식 타이머':'휴식')}<div class="scroll" data-sk="timer"><div class="tm"><div class="face ${pz||st==='over'?'off':''}"><p class="st">${st==='over'?ic('check')+'휴식 끝':pz?ic('pause')+'멈춤':solo?'휴식 중':esc(timerName(t))}</p><p class="big">${T()}</p>${blocks()}</div>
  ${on?`<div class="tc">${btn('−15초','adj',-15,'t','aria-label="15초 줄이기"')}${btn(ic(pz?'play':'pause',pz?'f':'')+(pz?'재개':'일시정지'),'toggleT')}${btn('+15초','adj',15,'t','aria-label="15초 늘리기"')}</div>`:''}
  <div class="t3">${btn('초기화','reset',undefined,'t')}${btn('재시작','restart',undefined,'t')}${btn(st==='over'?'닫기':solo?'종료':'건너뛰기','endT',undefined,'t')}</div>
  <p class="muted" style="font-size:.875rem;margin-top:.75rem">처음 설정 ${dur(t.init)}</p>${on&&ENV.pip?btn(ic('pip')+'작은 창으로 보기','pipNow',undefined,'t','style="align-self:flex-start;margin:.5rem 0 0 -.625rem"'):''}<div style="margin-top:.75rem">${notice()}</div></div></div>`;
}
/* --- 기록 --- */
function vRecords(){
  const now=new Date();UI.month=UI.month||[now.getFullYear(),now.getMonth()];const[y,m]=UI.month,first=new Date(y,m,1).getDay(),n=new Date(y,m+1,0).getDate();
  const by={};S.workouts.forEach(w=>{const k=dk(w.startAt);(by[k]=by[k]||[]).push(w)});
  if(!UI.day){const l=S.workouts.find(w=>{const d=new Date(w.startAt);return d.getFullYear()===y&&d.getMonth()===m});UI.day=l?dk(l.startAt):dk(now)}
  const L=by[UI.day]||[],[dy,dm,dd]=UI.day.split('-').map(Number),fut=y>now.getFullYear()||(y===now.getFullYear()&&m>=now.getMonth());
  return`<header class="bar top"><h1>기록</h1><span class="seg" role="group" aria-label="보기" style="margin-right:.75rem"><button aria-pressed="${UI.recView==='cal'}" ${A('recView','cal')}>캘린더</button><button aria-pressed="${UI.recView==='stat'}" ${A('recView','stat')}>통계</button></span></header><div class="scroll" data-sk="${UI.recView==='cal'?'records':'stats'}">${ENV.recFail?fail('기록을 불러오지 못했습니다'):UI.recView==='stat'?vStats():`<div style="display:flex;align-items:center">${ib('back','이전 달','month',-1)}<b style="flex:1;text-align:center;font-size:1.125rem">${y}년 ${m+1}월</b>${ib('right','다음 달','month',1,fut?'disabled':'')}</div>${(R=>R.n?`<p class="msum">${C('d',R.n+'회')}${C('t',elK(R.ms))}${R.volN?C('w',R.vol.toLocaleString()+unit()):''}</p>`:'')(agg(+new Date(y,m,1),+new Date(y,m+1,1)))}
  <div class="cal">${[...WD].map(d=>`<span class="wd">${d}</span>`).join('')}${'<span></span>'.repeat(first)}${Array.from({length:n},(_,i)=>{const k=`${y}-${m+1}-${i+1}`,c=(by[k]||[]).length;return`<button class="${k===dk(now)?'td':''} ${c?'wd1':''}" aria-pressed="${k===UI.day}" aria-label="${m+1}월 ${i+1}일${c?', 운동 '+c+'회':''}" ${A('day',k)}>${i+1}<u>${'<i></i>'.repeat(Math.min(c,3))}</u></button>`}).join('')}</div>
  <h2 class="h2">${dt(new Date(dy,dm-1,dd))}</h2>${L.length?`<ul class="rows">${L.map(recRow).join('')}</ul>`:S.workouts.length?'<p class="muted">이날은 기록이 없습니다.</p>':`<div class="empty" style="padding-top:0"><b>아직 기록이 없습니다</b><p class="muted">운동을 끝내면 날짜에 표시됩니다.</p>${btn('운동 시작하러 가기','tab','home')}</div>`}`}</div>`;
}
const orig=w=>S.workouts.find(x=>x.id===w);
function vRecord(p){
  const w=p.d||orig(p.id);if(!w)return bar('기록')+'<div class="scroll"><p class="muted">삭제된 기록입니다.</p></div>';
  const t=totals(w),ed=!!p.d;
  return`${bar(p.d?'기록 수정':p.fresh?'운동 완료':ed?'기록 수정':esc(w.name),ed?'':ib('edit','기록 수정','recEdit')+ib('more','기록 메뉴','recMenu',w.id))}<div class="scroll" data-sk="record">
  ${ed?`<p class="muted">${dt(w.startAt)} ${hm(w.startAt)}–${hm(w.endAt)}</p>`:`<section class="hero sum">${bodyMap(partLoad(w.items),'deco')}<h2>${p.fresh?`${C('d',t.sets+'세트')}<br>완료`:esc(w.name)}</h2><p class="sub">${p.fresh?esc(w.name)+'<br>':''}${dt(w.startAt)}<br>${hm(w.startAt)}–${hm(w.endAt)}</p></section>`}
  <dl class="stat"><div><dt>운동 시간</dt><dd class="ct">${elK(w.endAt-w.startAt)}</dd></div><div><dt>종목</dt><dd>${w.items.length}</dd></div><div><dt>세트</dt><dd class="cd">${t.sets}</dd></div><div><dt>횟수</dt><dd class="cr">${t.reps}</dd></div><div><dt>볼륨</dt><dd class="cw">${t.n?t.vol.toLocaleString()+'<small style="font-size:.875rem">'+unit()+'</small>':'–'}</dd></div></dl>
  <p class="muted" style="font-size:.8125rem">운동 시간은 휴식을 포함합니다.<br>볼륨은 중량 × 횟수 종목만 더합니다.</p>
  ${ed?'':vPrs(w)}
  ${ed?`<label class="fld"><span>메모</span><textarea class="in" rows="2" data-df="note" maxlength="300">${esc(w.note)}</textarea></label>`:w.note?`<p class="nt" style="margin-top:.75rem">${esc(w.note)}</p>`:''}
  ${ed?'':'<h2 class="h2">종목별 기록</h2>'}<ul class="rows" ${ed?'style="margin-top:.5rem"':''}>${w.items.map(i=>{const e=ex(i.exId);if(ed)return`<li class="rx"><h3>${esc(e.name)}</h3>${i.sets.map((s,x)=>`<div class="set1">${kindBtn(i,s,x)}${setFields(e,s,i.id+','+s.id).map(([h,u])=>h+`<span>${u}</span>`).join('')}${ib('trash',slotName(i.sets,x)+' 삭제','rsDel',i.id+','+s.id)}</div>${UI.errs[s.id]?`<p class="err" role="alert">${ic('alert')}${UI.errs[s.id][0]}</p>`:''}`).join('')}${btn(ic('plus')+'세트','rsAdd',i.id,'t add')}<label class="fld" style="margin-top:.25rem"><span>${esc(e.name)} 메모</span><textarea class="in" rows="1" data-inote="${i.id}" maxlength="300">${esc(i.note)}</textarea></label></li>`;
    const pv=prevWith(w,i.exId),ps=pv&&pv.items.find(j=>j.exId===i.exId&&j.sets.some(isMain)).sets;return`<li class="rx"><h3 class="wf"><span class="tf">${thumb(e)}</span>${esc(e.name)}</h3>${setBars(e,i.sets,ps)}${i.note?`<p class="nt">${esc(i.note)}</p>`:''}</li>`}).join('')}</ul>
  ${ed?btn(ic('plus')+'종목 추가','rAdd',undefined,'t add'):`<p class="muted" style="font-size:.8125rem">점선: 이전 운동의 같은 세트</p>`}${ed||!p.fresh?'':`${w.routineId?'':btn(ic('plus')+'루틴으로 저장','recRoutine',w.id,'t add')}`}</div><div class="foot">${ed?btn('취소','recCancel',undefined,'t')+btn('저장','recSave'):p.fresh?btn('홈으로','goHome'):btn('이 운동 다시 하기','repeat',w.id)}</div>`;
}
/* --- 설정: 묶음 제목 + 카드 하나 + 구분선 행. 왼쪽 글, 오른쪽 조작. 한 줄에 안 들어가면 조작이 아래 줄로 --- */
const seg=(label,cur,arr,a)=>`<span class="seg" role="group" aria-label="${label}">${arr.map(([k,l,i])=>`<button aria-pressed="${cur===k}" ${A(a,k)}>${i||''}${l}</button>`).join('')}</span>`;
const srow=(t,sub,ctl='',below='')=>`<li class="srow"><div class="srx"><b>${t}</b>${sub?`<small>${sub}</small>`:''}</div>${ctl}${below}</li>`;
const sgo=(t,v,a)=>`<li><button class="srow" ${A(a)}><span class="srx"><b>${t}</b></span>${v?`<span class="muted">${v}</span>`:''}${ic('right')}</button></li>`;
const sdoc=(t,k)=>`<li><button class="srow" ${A('doc',k)}><span class="srx"><b>${t}</b></span>${ic('right')}</button></li>`;
const ssec=(id,t,rows)=>`<section class="ssec" id="set-${id}"><h2>${t}</h2><ul class="scard">${rows}</ul></section>`;
const okst=t=>`<span class="okst">${ic('check')}${t}</span>`;
const perm=(t,on,why,a,l)=>on?srow(t,'',okst('허용됨')):srow(t,why,'',btn(l,a,undefined,'s w'));
function vSettings(){
  const s=S.settings,n=[S.workouts.length,S.routines.length,S.exercises.length],any=n.some(Boolean)||!!S.active;
  const sb=(l,a,c='s',x='')=>btn(l,a,undefined,c+' sm',x),tog=(t,sub,k)=>srow(t,sub,sw(s[k],t,'set',k));
  const nOn=ENV.notif==='on',nWhy=!nOn?'다른 앱에서 남은 시간을 볼 수 없습니다.':!ENV.chGo?'남은 시간 알림이 꺼져 있습니다.':!ENV.chEnd?'휴식 종료 알림이 꺼져 있습니다.':'';
  return`<header class="bar top"><h1>설정</h1></header><div class="scroll set0" data-sk="settings">
  ${ssec('view','화면',srow('테마','',seg('테마',s.theme,[['sys','시스템'],['light','라이트',ic('sun','sun')],['dark','다크',ic('moon','moon')]],'theme'))+srow('글씨 크기','',seg('글씨 크기',String(s.text),[['0','기본'],['1','크게'],['2','아주 크게']],'text')))}
  ${ssec('data','백업',srow('백업 파일',S.lastBackup?'마지막 백업 '+dt(S.lastBackup):'기록은 이 휴대폰에만 있습니다.',sb('저장','export'))+srow('백업에서 복원','지금 기록을 백업 내용으로 바꿉니다.',sb('복원','import')))}
  ${ssec('train','운동',srow('중량 단위','',seg('중량 단위',s.unit,[['kg','kg'],['lb','lb']],'unit'))+sgo('기본 휴식',dur(s.rest),'defRest')+sgo('봉과 원판','봉 '+f1(s.plate[s.unit].bar)+s.unit,'plates')+tog('신기록 안내',s.pr?'세트를 완료할 때 화면에 알립니다.':'운동을 끝낸 뒤 요약에서 확인합니다.','pr')+tog('자동 휴식',s.auto?'세트를 완료하면 휴식을 시작합니다.':'휴식은 직접 시작합니다.','auto'))}
  ${ssec('noti','알림',perm('알림',nOn&&!nWhy,nWhy,'notifOn',ENV.notif==='ask'?'허용':'설정에서 허용')+perm('정시 알림',ENV.alarm,'화면이 꺼지면 종료 알림이 늦을 수 있습니다.','sysset','설정에서 허용')+sgo('휴대폰 알림 설정','','sysset')+tog('소리','','sound')+tog('진동','','vib')+(ENV.pip?tog('작은 창',s.pip?'다른 앱 위에 남은 시간을 띄웁니다.':'다른 앱에서는 알림으로 확인합니다.','pip'):srow('작은 창','이 휴대폰에서는 쓸 수 없습니다.',sw(false,'작은 창','set','pip').replace('<button','<button disabled'))))}
  ${ssec('clean','정리',srow('모든 기록',any?`운동 ${n[0]}회 · 루틴 ${n[1]}개 · 내 종목 ${n[2]}개`:'지울 기록이 없습니다.',sb('삭제','wipe','do',any?'':'disabled')))}
  ${ssec('info','앱 정보',srow('버전',`Setive 1.0.0 · 기본 종목 ${CATALOG.length}개`)+sdoc('도움말','help')+sdoc('개인정보 처리방침','privacy')+sdoc('오픈소스 라이선스','license')+sdoc('이용 안내','terms'))}</div>`;
}
/* --- 문서: 제목 줄 오른쪽 닫기, 아래 확인 하나 --- */
const DOCS={
  help:['도움말',[
    ['운동 시작','홈에서 운동 시작을 누르면 운동 시간이 바로 올라갑니다.','같은 화면에서 종목을 골라 세트를 기록합니다.'],
    ['세트 기록','중량과 횟수를 확인하고 오른쪽 체크를 누릅니다.','세트는 1세트부터 차례로 완료합니다.','지난 기록이 있으면 값이 미리 채워집니다.','세트 번호를 누르면 워밍업이나 드롭 세트로 바꾸고 복사하거나 삭제할 수 있습니다.','바벨과 스미스 종목은 원판을 누르면 한쪽에 끼울 원판을 계산합니다.'],
    ['휴식 타이머','세트를 완료하면 자동으로 시작합니다.','휴식 중에 15초씩 줄이거나 늘릴 수 있습니다.','다른 앱에서는 알림이나 작은 창으로 확인합니다.'],
    ['루틴','자주 하는 종목과 목표를 묶어 한 번에 시작합니다.','운동을 끝낸 뒤 그대로 루틴으로 저장할 수 있습니다.'],
    ['기록과 통계','날짜별 기록은 캘린더에, 기간과 부위별 합계는 통계에 있습니다.','워밍업은 세트 수와 볼륨에 넣지 않고, 드롭 세트는 앞 세트와 묶어 1세트로 셉니다.','종목을 누르면 최고 중량과 볼륨의 변화를 그래프로 볼 수 있습니다.']]],
  privacy:['개인정보 처리방침',[
    ['한눈에 보기','회원가입이 없습니다.','기록은 이 휴대폰에만 저장합니다.','기록을 외부로 보내지 않습니다.'],
    ['보관 정보','운동 기록과 메모','루틴과 직접 만든 종목','앱 설정'],
    ['연결하는 곳','연결하는 외부 서비스가 없습니다.','백업 파일은 직접 고른 곳에만 저장합니다. 파일에는 운동 기록과 메모가 들어 있습니다.'],
    ['사용하는 권한','알림: 남은 휴식 시간과 종료를 알립니다.','진동: 휴식 종료를 알립니다.','알람 및 리마인더: 화면이 꺼져 있어도 제시간에 알립니다.','허용하지 않아도 기록과 앱 안의 타이머는 쓸 수 있습니다.'],
    ['정보 지우기','설정의 정리에서 모든 기록을 삭제합니다.','앱을 삭제하면 휴대폰에 저장한 정보도 삭제됩니다.','따로 저장한 백업 파일은 직접 삭제해야 합니다.']],1],
  license:['오픈소스 라이선스',null],
  terms:['이용 안내',[
    ['휴식 시간','기본 휴식 시간은 운동 처방이 아닙니다.','몸 상태에 맞게 바꿀 수 있습니다.'],
    ['동작 그림','동작을 알아보기 위한 단순한 그림입니다.','정확한 자세는 전문가에게 확인해야 합니다.'],
    ['알림','휴대폰의 절전 상태나 무음 설정에 따라 늦거나 들리지 않을 수 있습니다.'],
    ['기록 보관','앱을 삭제하거나 휴대폰을 바꾸면 기록이 옮겨지지 않습니다.','바꾸기 전에 백업 파일을 저장해야 합니다.'],
    ['건강','통증이나 어지러움이 있으면 운동을 멈춰야 합니다.']],1]};
const LIC=[['Kotlin','JetBrains s.r.o.','앱을 만든 언어입니다.'],['Jetpack Compose','The Android Open Source Project','화면을 그립니다.'],['AndroidX Room','The Android Open Source Project','운동 기록을 저장합니다.'],['AndroidX Lifecycle','The Android Open Source Project','화면 상태를 유지합니다.'],['kotlinx.coroutines','JetBrains s.r.o.','타이머와 저장 작업을 처리합니다.'],['Pretendard','© 2021 Kil Hyung-jin','글자에 쓰는 글꼴입니다.','OFL 1.1'],['DINish','© 2021 The DINish Project Authors','숫자에 쓰는 글꼴입니다.','OFL 1.1']];
function vDoc(p){const[t,b,date]=DOCS[p.k];
  return`<header class="bar top"><h1>${t}</h1>${ib('x','닫기','pop')}</header><div class="scroll doc" data-sk="doc">${b?b.map(([h,...L])=>`<h2>${h}</h2>${L.length>1?`<ul>${L.map(x=>`<li>${x}</li>`).join('')}</ul>`:`<p>${L[0]}</p>`}`).join(''):`<ul class="rows">${LIC.map(([n,o,d,l],i)=>{const on=UI.lic===i;return`<li><button class="opt" aria-expanded="${on}" ${A('lic',i)}><span class="x"><b>${n}</b></span><span class="muted">${l||'Apache 2.0'}</span>${ic('right',on?'rot':'')}</button>${on?`<p class="muted lx">${o}<br>${d}</p>`:''}</li>`}).join('')}</ul>`}${date?'<p class="when">시행일 2026년 12월 24일</p>':''}</div><div class="foot">${btn('확인','pop')}</div>`}
function vMyEx(){const l=S.exercises;return`${bar('내 종목',ib('plus','새 종목 만들기','newEx'))}<div class="scroll" data-sk="myex">${l.length?`<ul class="rows">${l.map(e=>`<li class="rt"><button class="x wf" ${A('exercise',e.id)}><span class="tf">${thumb(e)}</span><span><b>${esc(e.name)}</b><small>${e.part} · ${e.eq}${e.archived?' · 목록에서 숨김':''}</small></span></button>${e.archived?btn('목록에 되돌리기','unarch',e.id,'t'):ib('more',e.name+' 메뉴','exMenu',e.id)}</li>`).join('')}</ul>`:`<div class="empty"><b>직접 만든 종목이 없습니다</b><p class="muted">목록에 없는 기구나 동작을 추가할 수 있습니다.</p>${btn('새 종목 만들기','newEx')}</div>`}</div>`}

const TABS=[['home','홈','home'],['routines','루틴','list'],['records','기록','cal'],['settings','설정','gear']];
const skel=()=>`<header class="bar top"><h1 class="brand">Setive</h1></header><div class="scroll" aria-busy="true" aria-label="불러오는 중"><div class="panel hero"><div class="sk" style="height:2rem;width:55%"></div>${'<div class="sk" style="height:1.125rem;margin-top:1rem"></div>'.repeat(5)}<div class="sk" style="height:3rem;margin-top:1.25rem"></div></div><div class="sk" style="height:3.25rem;margin-top:1.25rem"></div><div class="sk" style="height:3.25rem;margin-top:.75rem"></div></div>`;
function vApp(){
  if(UI.loading)return skel();
  if(top_()&&top_().n==='workout'&&!S.active)UI.stack.pop();
  const r=top_(),V={workout:vWorkout,timer:vTimer,picker:vPicker,exercise:vExercise,exform:vExForm,routine:vRoutine,record:vRecord,myex:vMyEx,doc:vDoc,starter:vStarter,plates:vPlates};
  const body=r?V[r.n](r):{home:vHome,routines:vRoutines,records:vRecords,settings:vSettings}[UI.tab]();
  const isW=r&&r.n==='workout',noDock=r&&['timer','picker','exform','routine','doc','starter','plates'].includes(r.n);
  const sn=UI.snack?`<div class="snack">${UI.snack.icon?ic(UI.snack.icon):''}<span>${esc(UI.snack.msg)}</span>${UI.snack.undo?btn('되돌리기','undo',undefined,'t'):''}</div>`:'';
  return`${!isW?saveBanner():''}${body}<div class="btm">${sn}${isW?dock(true):noDock?'':(S.active&&(r||UI.tab!=='home')?`<button class="resume" ${A('resume')}><span><span class="cl2">${esc(S.active.name)}</span> <span class="num">${T('elapsed')}</span></span>이어하기${ic('right')}</button>`:'')+dock(false)}</div>${r?'':`<nav class="tabs" aria-label="주요 메뉴">${TABS.map(([k,l,i])=>`<button ${A('tab',k)} ${UI.tab===k?'aria-current="page"':''}><span>${ic(i)}</span>${l}</button>`).join('')}</nav>`}`;
}
/* --- 시트 --- */
function restPick(cur,def){return`<div style="margin-top:.75rem">${presets('sPick',cur)}</div><div class="fld"><span class="lab">직접 입력</span><div class="ms"><input class="in num" id="smin" inputmode="numeric" maxlength="2" aria-label="분" value="${cur?Math.floor(cur/60):''}">분<input class="in num" id="ssec" inputmode="numeric" maxlength="2" aria-label="초" value="${cur?cur%60:''}">초</div></div>${UI.sheet.err?`<p class="err" role="alert" style="margin-top:.5rem">${ic('alert')}1초부터 60분까지 입력할 수 있습니다</p>`:''}<div class="acts">${btn('저장','sRest')}${def?btn(def,'sRestDef',undefined,'t'):''}</div>`}
/* 세트 종류. 드롭은 본 세트나 드롭 바로 뒤에서만 고를 수 있음 */
const kindSeg=({sets,st})=>{const x=sets.indexOf(st),ok=x>0&&sets[x-1].k!=='u';return`<div class="seg w" role="group" aria-label="세트 종류">${['','u','d'].map(k=>`<button aria-pressed="${(st.k||'')===k}" ${k==='d'&&!ok?'disabled':''} ${A('sKind',k)}>${KN[k]}</button>`).join('')}</div>${ok?'':'<p class="muted ksub">드롭 세트는 본 세트 바로 뒤에 둘 수 있습니다.</p>'}`};
function vSheet(){
  const s=UI.sheet;let h='';
  if(s.k==='confirm')h=`<h2 tabindex="-1" id="sht">${esc(s.title)}</h2>${s.body?`<p class="muted" style="white-space:pre-line">${esc(s.body)}</p>`:''}<div class="acts">${s.acts.map(([l,c],i)=>btn(esc(l),'sAct',i,c==='d'&&s.acts.some(a=>a[1]==='p')?'t dx':c==='s'?'t':c)).join('')}</div>`;
  if(s.k==='menu')h=`<h2 tabindex="-1" id="sht">${esc(s.title)}</h2>${s.kind?kindSeg(s.kind):''}${s.items.map(([i,l,,c,dis],x)=>`<button class="mi ${c||''}" ${A('sItem',x)} ${dis?'disabled':''}>${ic(i)}${esc(l)}</button>`).join('')}`;
  if(s.k==='plate')h=plateSheet(s);
  if(s.k==='rest')h=`<h2 tabindex="-1" id="sht">${esc(s.title)}</h2>${restPick(s.cur,s.def)}`;
  if(s.k==='note')h=`<h2 tabindex="-1" id="sht">${esc(s.title)}</h2><label class="sr" for="noteta">메모</label><textarea class="in" id="noteta" rows="4" maxlength="300">${esc(s.v)}</textarea><div class="acts">${btn('저장','sNote')}</div>`;
  if(s.k==='finish')h=`<h2 tabindex="-1" id="sht">운동을 끝내시겠습니까?</h2><p class="muted">완료한 ${s.done?s.done+'세트를':'워밍업을'} 저장합니다.${s.rest?`<br>하지 않은 ${s.rest}세트는 기록에 남지 않습니다.`:s.left?'<br>하지 않은 워밍업·드롭 세트는 기록에 남지 않습니다.':''}</p>${s.diffs.length?`<h3 style="font-size:1rem;margin-top:1.25rem">다음 목표를 오늘 기록으로 바꾸시겠습니까?</h3><p class="muted" style="font-size:.875rem">켜지 않은 종목은 목표를 유지합니다.</p><ul class="rows">${s.diffs.map(d=>`<li class="opt"><span class="x"><b>${esc(d.name)}</b><small>목표 ${esc(d.A)}</small><small style="color:var(--ink)">오늘 ${esc(d.B)}</small></span>${sw(s.on[d.id],d.name+' 목표 바꾸기','goal',d.id)}</li>`).join('')}</ul>`:''}<div class="acts">${btn('운동 끝내기','sFinish')}${btn('계속하기','sClose',undefined,'t')}</div>`;
  return`<div class="scrim ${UI.sheetStill?'still':''}" data-scrim><div class="sheet ${s.sys?'sys':''}" role="dialog" aria-modal="true" aria-labelledby="sht">${h}</div></div>`;
}
/* ===== J. 기기 시스템 화면 (휴대폰이 그리는 영역) ===== */
const noteOn=()=>ENV.notif==='on'&&ENV.chGo&&live()&&!S.timer.noteOff;
function ntf(){
  let h='';
  if(noteOn()){const t=S.timer,pz=t.st==='pause';h+=`<div class="ntf" data-swipe="noteOff"><button class="o" ${A('openNote',t.kind)}><span class="top"><em>${ic('timer')}</em>Setive</span><span class="tt"><span class="num">${T()}</span><b>${pz?'멈춤 · ':''}${esc(timerName(t))}</b></span>${blocks()}</button><div class="ac"><button ${A('toggleT')}>${pz?'재개':'일시정지'}</button><button ${A('adj',15)}>+15초</button><button ${A('endT')}>${t.kind==='solo'?'종료':'휴식 종료'}</button></div>${`<button class="cl ib" aria-label="알림 지우기" ${A('noteOff')}>${ic('x')}</button>`}</div>`}
  if(S.ended&&ENV.notif==='on'&&ENV.chEnd)h+=endedNtf();return h;
}
function endedNtf(){const n=S.ended.kind==='rest'&&nextSet();return`<div class="ntf" data-swipe="endOff"><button class="o" ${A('openNote',S.ended.kind)}><span class="top"><em>${ic('timer')}</em>Setive</span><span class="tt"><b>휴식 끝</b></span><span style="display:block;padding-bottom:.375rem">${n?esc(ex(n.it.exId).name)+' '+slotName(n.it.sets,n.x)+' 차례':S.ended.kind==='rest'?'남은 세트 없음':'휴식 타이머'}</span></button><button class="cl ib" aria-label="알림 지우기" ${A('endOff')}>${ic('x')}</button></div>`}
const APPS=[['app','Setive','timer','#14181d;color:#ffc51f'],['chat','메시지','msg','#2c7a55'],['video','영상','vid','#a23b3b'],['sysset','휴대폰 설정','gear','#56616c']];
function vOther(){
  const w=UI.where;
  if(UI.locked)return`<div class="img" style="background:linear-gradient(170deg,#16222e,#3a5a66)"></div><div class="lk"><p class="num" data-tt="clock">${hm(Date.now())}</p><p>${dt(Date.now())}</p></div><div style="padding:2rem .75rem 0;flex:1">${ntf()}</div><div style="padding:0 1.5rem 1.5rem">${btn('잠금 해제','unlock',undefined,'w','style="background:#ffffff2e;color:#fff"')}</div>`;
  if(w==='home')return`<div class="img"></div><div class="lk"><p class="num" data-tt="clock">${hm(Date.now())}</p><p>${dt(Date.now())}</p></div><div class="grid">${APPS.map(([k,l,i,c])=>`<button ${A('goto',k)}><span class="ai" style="background:${c}">${ic(i)}</span>${l}</button>`).join('')}</div>`;
  if(w==='recents')return`<div class="img" style="background:var(--line)"></div><div class="rcs">${[UI.prev,...APPS.map(a=>a[0])].filter((k,i,a)=>k!=='home'&&k!=='recents'&&a.indexOf(k)===i).map(k=>{const a=APPS.find(x=>x[0]===k);return`<button ${A('goto',k)}><span class="ai" style="background:${a[3]}">${ic(a[2])}</span><b>${a[1]}</b>${k==='app'&&S.active?`<span class="muted">${esc(S.active.name)} 진행 중</span>`:''}</button>`}).join('')}</div>`;
  if(w==='chat')return`<header class="bar top"><h1 style="font-size:1.125rem">민준</h1></header><div class="scroll" data-sk="chat"><ul class="msgs">${UI.chat.map(([m,me])=>`<li class="${me?'me':''}">${esc(m)}</li>`).join('')}</ul></div><form class="comp" data-form="chat"><label class="sr" for="ci">메시지 입력</label><input class="in" id="ci" autocomplete="off" placeholder="메시지 입력">${btn('보내기','send',undefined,'p')}</form>`;
  if(w==='sysset')return`<header class="bar">${ib('back','뒤로','sysBack')}<h1>Setive 알림</h1></header><div class="scroll"><ul class="rows"><li class="opt"><span class="x"><b>알림 허용</b><small>남은 휴식 시간과 종료 알림</small></span>${sw(ENV.notif==='on','알림 허용','env','notif')}</li>${ENV.notif==='on'?`<li class="opt"><span class="x"><b>진행 중인 휴식</b><small>남은 시간과 조작 버튼</small></span>${sw(ENV.chGo,'진행 중인 휴식 알림','env','chGo')}</li><li class="opt"><span class="x"><b>휴식 종료</b><small>휴식이 끝나면 알림</small></span>${sw(ENV.chEnd,'휴식 종료 알림','env','chEnd')}</li>`:''}<li class="opt"><span class="x"><b>상단에 실시간 표시</b><small>화면 맨 위에 남은 시간 표시</small></span>${sw(ENV.chip,'상단에 실시간 표시','env','chip')}</li><li class="opt"><span class="x"><b>알람 및 리마인더</b><small>화면이 꺼져 있어도 제시간에 알림</small></span>${sw(ENV.alarm,'알람 및 리마인더','env','alarm')}</li></ul></div>`;
  const v=UI.vid,scene=`<div class="vid ${v.play?'':'stop'}"><div class="h1"></div><div class="vc">${ib(v.play?'pause':'play',v.play?'영상 멈춤':'영상 재생','vplay')}<span>겨울 능선 산책</span>${ib('full',v.full?'전체 화면 끝내기':'전체 화면','vfull')}</div></div>`;
  return v.full?scene:`${scene}<div class="scroll"><h1 style="font-size:1.25rem;line-height:1.3;padding:1rem 0 .25rem">겨울 능선 산책 40분</h1><p class="muted">걷기 좋은 길</p></div>`;
}
function vPip(){
  if(!UI.pip||UI.locked)return'';
  const[x,y]=pipXY();const pos=`transform:translate(${x}px,${y}px)`;
  if(UI.pip==='video')return`<div class="pip" id="pw" style="${pos}"><div class="vid"><div class="h1"></div></div>${UI.pipMenu?`<div class="pm"><div>${`<button aria-label="영상 크게 보기" ${A('goto','video')}>${ic('full')}</button><button aria-label="영상 창 닫기" ${A('vpipX')}>${ic('x')}</button>`}</div><div></div></div>`:`<button class="pb" aria-label="영상 창 메뉴 열기" ${A('pipMenu')}></button>`}</div>`;
  const t=S.timer,pz=t.st==='pause',b=(i,l,a,p)=>`<button aria-label="${l}" ${A(a,p)}>${i}</button>`;
  const acts=pz?b('−15','15초 줄이기','adj',-15)+b(ic('play','f'),'재개','toggleT')+b('+15','15초 늘리기','adj',15):b(ic('pause'),'일시정지','toggleT')+b('+15','15초 늘리기','adj',15)+b(ic('skip'),t.kind==='solo'?'종료':'건너뛰기','endT');
  return`<div class="pip ${pz?'pz':''} ${ENV.pipbar&&!UI.pipMenu?'hasbar':''}" id="pw" style="${pos}">${UI.pipMenu?`<div class="pb"></div><div class="pm"><div>${b(ic('full'),'앱으로 돌아가기','openNote',t.kind)}<span class="num">${T()}</span>${b(ic('x'),'작은 창 닫기','pipX')}</div><div>${acts}</div></div>`:`<button class="pb ${timerName(t).length+(pz?5:0)>26?'lg':''}" aria-label="작은 창 메뉴 열기. 방향키로 창 이동" ${A('pipMenu')}><small>${pz?'멈춤 · ':''}${esc(timerName(t))}</small><span class="num">${T()}</span>${blocks()}</button>${ENV.pipbar?`<div class="pa">${acts}</div>`:''}`}</div>`;
}
function pipXY(){const m=document.getElementById('main'),W=m.clientWidth,H=m.clientHeight;let[x,y]=UI.pipPos||[W,H-190];return[Math.max(8,Math.min(W-208,x)),Math.max(44,Math.min(H-126,y))]}

/* ===== K. 그리기: 바뀐 영역만 교체, 초점·스크롤 유지 ===== */
const cache={},scr={};
function put(id,html){if(cache[id]===html)return;cache[id]=html;const el=document.getElementById(id),sk=()=>el.querySelector('.scroll')?.dataset.sk,Q=()=>[...el.querySelectorAll('.fchips,.rbx,.pnv')],k=sk(),L=Q().map(e=>[e.dataset.x,e.scrollLeft]);el.innerHTML=html;if(k&&k===sk())Q().forEach((e,i)=>{if(L[i]&&L[i][1]&&L[i][0]===e.dataset.x)e.scrollLeft=L[i][1]})}
const keyOf=e=>!e||e===document.body?null:e.id?'#'+CSS.escape(e.id):e.dataset&&e.dataset.a?`[data-a="${e.dataset.a}"]`+(e.dataset.p!==undefined?`[data-p=${JSON.stringify(e.dataset.p)}]`:''):null;
let opener=null,hadSheet=false;
function render(){
  const D=document.getElementById('device'),fe=document.activeElement,fk=keyOf(fe),sel=fe&&fe.selectionStart!==undefined&&fe.type!=='search'?[fe.selectionStart,fe.selectionEnd]:null;
  document.querySelectorAll('#view [data-sk]').forEach(e=>scr[e.dataset.sk]=e.scrollTop);
  D.dataset.theme=themeNow();document.documentElement.style.fontSize=16*textNow()+'px';
  const app=UI.where==='app'&&!UI.locked,full=UI.where==='video'&&UI.vid.full&&!UI.locked,onimg=UI.locked||UI.where==='home'||full;
  const v=document.getElementById('view');v.className='main '+(app?'':UI.locked?'wall':UI.where==='home'?'wall launch':UI.where==='recents'?'wall':full?'full':'');
  put('view',app?vApp():vOther());
  const chip=noteOn()&&ENV.chip&&!app&&!full&&!UI.locked;
  put('sbar',full?'':`<span data-tt="clock">${hm(Date.now())}</span>${chip?`<span class="chip">${ic(S.timer.st==='pause'?'pause':'timer').replace('class="i','style="width:14px;height:14px" class="i')}${T()}</span>`:noteOn()?`<span class="sico">${ic('timer')}</span>`:''}<span class="sp"></span><span class="sico">${ic('wifi')}${ic('bat')}</span>`);
  const sb=document.getElementById('sbar');sb.classList.toggle('onimg',onimg);sb.hidden=full;sb.style.display=full?'none':'';sb.disabled=UI.locked;
  const nb=document.getElementById('nbar');nb.classList.toggle('onimg',onimg);nb.style.background=full?'#000':'';nb.style.visibility=UI.locked?'hidden':'';
  put('pip',vPip());
  put('sheet',UI.sheet&&app?vSheet():'');D.classList.toggle('ov',!!cache.sheet);D.classList.toggle('ovs',!!cache.sheet&&!!UI.sheet.sys);
  const sh=UI.shade&&!UI.locked,was=!!cache.shade;
  put('shade',sh?`<div class="shade ${was?'still':''}" role="dialog" aria-label="알림"><div class="hd"><span class="num" data-tt="clock">${hm(Date.now())}</span><button class="btn t" style="color:#fff" ${A('shade')}>닫기</button></div>${ntf()||'<p style="padding:1rem .5rem">새 알림 없음</p>'}<button style="flex:1" tabindex="-1" aria-hidden="true" ${A('shade')}></button></div>`:'');
  put('hud',UI.hud&&S.ended&&!sh&&!UI.locked?`<div class="hud" role="alert">${endedNtf()}</div>`:'');
  const lockBg=!!cache.sheet||!!cache.shade;['view','pip'].forEach(i=>document.getElementById(i).inert=lockBg);
  document.querySelectorAll('#view [data-sk]').forEach(e=>{const k=e.dataset.sk;if(k==='chat')e.scrollTop=1e6;else if(scr[k])e.scrollTop=scr[k]});UI.popId=null;
  tick(true);tools();
  if(cache.sheet&&!hadSheet){opener=fk;document.getElementById('sht')?.focus({preventScroll:true})}
  else if(!cache.sheet&&hadSheet&&opener){document.querySelector(opener)?.focus({preventScroll:true})}
  else if(fk&&document.activeElement===document.body){const e=document.querySelector('#device '+fk);if(e){e.focus({preventScroll:true});if(sel)try{e.setSelectionRange(...sel)}catch(x){}}}
  hadSheet=!!cache.sheet;UI.sheetStill=hadSheet;
}
function tick(force){
  const t=S.timer;if(t&&t.st==='run'&&t.endAt+(!ENV.alarm&&away()?4000:0)<=Date.now())return expire();
  const l=mmss(left()),c=hm(Date.now());
  document.querySelectorAll('[data-tt]').forEach(e=>{const k=e.dataset.tt,v=k==='left'?(t&&t.st==='over'?'00:00':l):k==='clock'?c:S.active?el(Date.now()-S.active.startAt):'';if(e.textContent!==v)e.textContent=v});
  const bs=document.querySelectorAll('[data-blocks]');if(!bs.length||!t)return;
  const u=t.span>900?60:t.span>360?30:15,n=Math.ceil(t.span/u),sec=t.st==='run'?Math.max(0,(t.endAt-Date.now())/1000):t.st==='over'?0:t.left;
  bs.forEach(b=>{if(b.childElementCount!==n)b.innerHTML='<i></i>'.repeat(n);for(let i=0;i<n;i++){const z=Math.min(u,t.span-i*u),c=b.children[i].style;c.flexGrow=z/u;c.setProperty('--f',Math.max(0,Math.min(1,(sec-i*u)/z)).toFixed(3))}});
}
