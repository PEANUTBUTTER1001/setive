/* ===== I-2. 통계 (Compose: StatsViewModel + StatsScreen). 운동은 시작한 날짜에 넣고 완료한 세트만 셈 ===== */
const SP={day:{l:'일간',n:7,now:'오늘',one:'어제',cmp:'전날'},week:{l:'주간',n:6,now:'이번 주',one:'지난주',cmp:'전주'},month:{l:'월간',n:6,now:'이번 달',one:'지난달',cmp:'전달'}};
const SM={sets:'세트',vol:'볼륨',min:'시간'};
function span(p,o){const d=new Date(),y=d.getFullYear(),m=d.getMonth(),t=d.getDate();
  if(p==='day')return[+new Date(y,m,t-o),+new Date(y,m,t-o+1)];
  if(p==='week'){const s=t-d.getDay()-7*o;return[+new Date(y,m,s),+new Date(y,m,s+7)]}
  return[+new Date(y,m-o,1),+new Date(y,m-o+1,1)]}
function agg(a,b){
  const L=S.workouts.filter(w=>w.startAt>=a&&w.startAt<b),R={L,n:L.length,days:new Set(L.map(w=>dk(w.startAt))).size,ms:0,sets:0,reps:0,vol:0,volN:0,parts:{}};
  const P=k=>R.parts[k]=R.parts[k]||{main:0,sub:0,ex:{}};
  L.forEach(w=>{const t=totals(w);R.ms+=w.endAt-w.startAt;R.sets+=t.sets;R.reps+=t.reps;R.vol+=t.vol;R.volN+=t.n;
    w.items.forEach(i=>{const e=ex(i.exId),D=i.sets.filter(s=>s.done!==false&&s.k!=='u'),n=mainN(D);if(!n)return;
      [[e.part,'main'],...e.sub.map(k=>[k,'sub'])].forEach(([k,r])=>{const p=P(k);p[r]+=n;const x=p.ex[e.id]=p.ex[e.id]||{e,r,n:0,reps:0,vol:0,t:0};x.n+=n;D.forEach(s=>{if(e.type==='t')x.t+=+s.t;else x.reps+=+s.r;if(e.type==='w')x.vol+=conv(N(s.w),s.u||'kg',unit())*s.r})})})});
  return R}
const md=t=>{const d=new Date(t);return`${d.getMonth()+1}월 ${d.getDate()}일`};
function spanName(p,o){const[a,b]=span(p,o),A_=new Date(a),B=new Date(b-1);
  return p==='day'?dt(a):p==='month'?`${A_.getFullYear()}년 ${A_.getMonth()+1}월`:md(a)+'–'+(A_.getMonth()===B.getMonth()?B.getDate()+'일':md(B))}
const spanTick=(p,o)=>{const d=new Date(span(p,o)[0]);return p==='day'?`${WD[d.getDay()]}<br>${d.getDate()}`:p==='month'?d.getMonth()+1+'월':`${d.getMonth()+1}/${d.getDate()}`};
const MC={sets:'d',vol:'w',min:'t'};
const mVal=(r,m)=>m==='sets'?r.sets:m==='vol'?r.vol:Math.round(r.ms/6e4);
const mTxt=(v,m)=>m==='sets'?v+'세트':m==='vol'?v.toLocaleString()+unit():v?elK(v*6e4):'0분';
const mShort=(v,m)=>m==='vol'&&v>=1e4?f1(Math.round(v/1e3)/10)+'만':m==='min'&&v>=60?f1(Math.round(v/6)/10)+'시간':m==='min'?v+'분':v.toLocaleString();
/* 막대를 누르면 그 기간으로 이동 */
function trend(p,o,val,txt,short,label,c='d'){
  const n=SP[p].n,pg=Math.floor(o/n)*n,L=Array.from({length:n},(_,i)=>pg+n-1-i),V=L.map(k=>val(agg(...span(p,k)))),mx=Math.max(...V,1);
  return`<div class="trend m${c}" role="group" aria-label="${label}" style="--n:${n}">${L.map((k,i)=>`<button aria-pressed="${k===o}" aria-label="${spanName(p,k)}, ${txt(V[i])}" ${A('sOff',k)}><span class="col"><em class="num">${k===o||V[i]===mx?short(V[i]):''}</em><i style="height:${V[i]?Math.max(4,V[i]/mx*100):0}%"></i></span><small>${spanTick(p,k)}</small></button>`).join('')}</div>`}
function vStats(){
  const p=UI.sp,o=UI.so,[a,b]=span(p,o),R=agg(a,b),pr=span(p,o+1),part=!o&&p!=='day',now=Date.now();
  const Q=agg(pr[0],part?Math.min(pr[1],pr[0]+now-a):pr[1]),m=UI.sm,cw=part?SP[p].one+' 이맘때':SP[p].cmp;
  const df=(x,y,f)=>x===y?`${cw}와 같음`:`${cw}보다 <span style="white-space:nowrap">${x>y?C('d','▲ '+f(x-y)):'▼ '+f(y-x)}</span>`;
  const cell=(t,v,d,c)=>`<div><dt>${t}</dt><dd class="c${c}">${v}</dd><dd class="df">${d}</dd></div>`,cm=v=>v.toLocaleString();
  const ps=PARTS.filter(k=>R.parts[k]).sort((x,y)=>R.parts[y].main-R.parts[x].main||R.parts[y].sub-R.parts[x].sub),mx=Math.max(1,...ps.map(k=>R.parts[k].main+R.parts[k].sub)),none=PARTS.filter(k=>!R.parts[k]);
  return`<div class="seg w" role="group" aria-label="기간 단위">${Object.entries(SP).map(([k,v])=>`<button aria-pressed="${k===p}" ${A('sPer',k)}>${v.l}</button>`).join('')}</div>
  <div class="pnav">${ib('back','이전 기간','sOff',o+1)}<b>${spanName(p,o)}<small>${o===0?SP[p].now:o===1?SP[p].one:''}</small></b>${ib('right','다음 기간','sOff',o-1,o?'':'disabled')}</div>
  <dl class="stat two">${cell(p==='day'?'운동':'운동한 날',p==='day'?R.n+'회':R.days+'일'+(R.n>R.days?`<small> ${R.n}회</small>`:''),p==='day'?df(R.n,Q.n,v=>v+'회'):df(R.days,Q.days,v=>v+'일'),'n')}${cell('운동 시간',R.ms?elK(R.ms):'0분',df(Math.round(R.ms/6e4),Math.round(Q.ms/6e4),v=>elK(v*6e4)),'t')}${cell('세트',R.sets+(R.reps?`<small> ${C('r',cm(R.reps)+'회')}</small>`:''),df(R.sets,Q.sets,v=>v+'세트'),'d')}${cell('볼륨',cm(R.vol)+`<small>${unit()}</small>`,df(R.vol,Q.vol,v=>cm(v)+unit()),'w')}</dl>
  <h2 class="h2">추이<span class="seg sm" role="group" aria-label="추이 기준">${Object.entries(SM).map(([k,l])=>`<button aria-pressed="${k===m}" ${A('sMet',k)}>${l}</button>`).join('')}</span></h2>
  ${trend(p,o,r=>mVal(r,m),v=>mTxt(v,m),v=>mShort(v,m),SP[p].l+' '+SM[m]+' 추이',MC[m])}
  <h2 class="h2">부위별 세트</h2>${ps.length?`<div class="mapbox">${bodyMap(norm1(Object.fromEntries(ps.map(k=>[k,R.parts[k].main+R.parts[k].sub/2]))))}<p class="scale" aria-hidden="true">적게<i class="m1"></i><i class="m2"></i><i class="m3"></i><i class="m4"></i>많이</p></div><p class="lgd"><span><i></i>주로 쓴 부위</span><span><i class="s"></i>함께 쓴 부위</span></p><ul class="rows parts">${ps.map(k=>{const x=R.parts[k],op=UI.spart===k,E=Object.values(x.ex).sort((q,r)=>(q.r==='sub')-(r.r==='sub')||r.n-q.n);
    return`<li><button class="pt" aria-expanded="${op}" ${A('sPart',k)}><b>${k}</b><span class="v">${x.main}세트${R.sets&&x.main?` · ${Math.round(x.main/R.sets*100)}%`:''}${x.sub?`<small>함께 ${x.sub}세트</small>`:''}</span>${ic(op?'up':'down')}<span class="hb" aria-hidden="true"><i style="width:${x.main/mx*100}%"></i><i class="s" style="width:${x.sub/mx*100}%"></i></span></button>${op?`<div class="pd"><h3>${k} ${SP[p].l} 추이</h3>${trend(p,o,r=>r.parts[k]?r.parts[k].main:0,v=>v+'세트',v=>v,k+' 세트 추이')}<ul>${E.map(q=>`<li><button class="opt" ${A('exercise',q.e.id)}><span class="tf">${thumb(q.e)}</span><span class="x"><b>${esc(q.e.name)}</b><small>${q.n}세트 · ${q.e.type==='w'?cm(Math.round(q.vol))+unit():q.e.type==='t'?dur(q.t):q.reps+'회'}${q.r==='sub'?' · 함께 쓴 종목':''}</small></span>${ic('right')}</button></li>`).join('')}</ul></div>`:''}</li>`}).join('')}</ul>${none.length?`<p class="muted" style="font-size:.875rem;margin-top:.5rem">하지 않은 부위: ${none.join(', ')}</p>`:''}`:`<p class="muted">${S.workouts.length?'이 기간에는 운동 기록이 없습니다.':'아직 운동 기록이 없습니다.'}</p>`}
  ${R.n?`<h2 class="h2">이 기간의 운동</h2><ul class="rows">${R.L.map(recRow).join('')}</ul>`:''}
  <p class="muted" style="font-size:.8125rem;margin-top:1rem">완료한 세트만 집계합니다. 워밍업은 빼고, 드롭 세트는 앞 세트와 묶어 1세트로 셉니다.<br>볼륨은 중량 × 횟수 종목만 더합니다.</p>`}
