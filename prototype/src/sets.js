/* ===== C-2. 세트 종류 (Compose: 순수 Kotlin 함수). k 없음 = 본 세트, 'u' = 워밍업, 'd' = 드롭 ===== */
const isMain=s=>s.k!=='u'&&s.k!=='d';
const mainN=a=>a.filter(isMain).length;
const main1=a=>a.find(isMain)||a[0];
const KN={'':'본 세트',u:'워밍업',d:'드롭 세트'};
/* 같은 종류의 같은 순번끼리 연결하는 이름표. 드롭은 앞 본 세트의 순번 + 드롭 순번 */
function slots(sets){let m=0,u=0,d=0;return sets.map(s=>s.k==='u'?{key:'u'+ ++u,ord:[0,u,0],sn:'워밍업',name:u>1?'워밍업 '+u:'워밍업'}:s.k==='d'?{key:'d'+m+'.'+ ++d,ord:[1,m,d],sn:'드롭',name:m+'세트 드롭'}:(d=0,{key:'m'+ ++m,ord:[1,m,0],sn:String(m),name:m+'세트'}))}
const slotName=(sets,x)=>(slots(sets)[x]||{}).name||'';
const slotMap=sets=>{const o={},L=slots(sets);sets.forEach((s,i)=>o[L[i].key]=s);return o};
/* 드롭은 본 세트나 다른 드롭 바로 뒤에만 둘 수 있음 */
const fixKinds=sets=>{sets.forEach((s,i)=>{if(s.k==='d'&&(!i||sets[i-1].k==='u'))delete s.k});return sets};
function setKindOf(sets,s,k){if(k)s.k=k;else delete s.k;fixKinds(sets)}
/* 본 세트를 지우면 바로 뒤 첫 드롭이 본 세트가 됨 */
function cutSet(sets,x){const s=sets.splice(x,1)[0];if(s&&isMain(s)&&sets[x]&&sets[x].k==='d')delete sets[x].k;fixKinds(sets)}
const groupEnd=(sets,x)=>{let i=x+1;while(sets[i]&&sets[i].k==='d')i++;return i};
/* 완료한 세트만 남김. 본 세트를 하지 않고 드롭만 남으면 첫 드롭이 본 세트 */
function keepDone(sets){let lost=false;return fixKinds(sets.map(clone).filter(s=>{if(isMain(s))lost=!s.done;else if(s.k==='u')lost=false;else if(s.done&&lost){delete s.k;lost=false}return s.done}))}

/* ===== C-3. 신기록·늘어난 점·그래프 값. 저장하지 않고 기록에서 매번 계산 ===== */
const kgOf=s=>conv(N(s.w),s.u||'kg','kg');
const PM={w:['w','v'],b:['r'],a:['w'],s:['s'],t:['t']};
const pName=(e,m)=>({w:e.type==='a'?'최고 추가 중량':'최고 중량',v:'한 세트 볼륨',vol:'볼륨',r:'한 세트 최다 횟수',s:'한 세트 최다 횟수',t:'최장 시간'})[m];
const pVal=(m,s)=>m==='w'?kgOf(s):m==='v'?kgOf(s)*N(s.r):m==='t'?N(s.t):N(s.r);
/* kg·lb가 섞이면 환산 반올림 차이는 신기록으로 보지 않음 */
const pTol=(m,a,b)=>(a.u||'kg')===(b.u||'kg')?1e-6:m==='w'?.06:m==='v'?.06*Math.max(N(a.r),N(b.r)):1e-6;
const beats=(m,s,b)=>m==='s'?N(s.r)>N(b.r)&&kgOf(s)<=kgOf(b)+pTol('w',s,b):pVal(m,s)>pVal(m,b)+pTol(m,s,b);
const tops=(m,s,b)=>m==='s'?N(s.r)>N(b.r)||(N(s.r)===N(b.r)&&kgOf(s)<kgOf(b)):pVal(m,s)>pVal(m,b);
/* 완료 시각이 모두 있으면 완료한 순서, 없으면 적힌 순서 */
const mainsOf=(w,id)=>{const L=w.items.filter(i=>i.exId===id).flatMap(i=>i.sets).filter(s=>isMain(s)&&s.done!==false);return L.every(s=>s.doneAt)?L.sort((a,b)=>a.doneAt-b.doneAt):L};
const exIds=w=>[...new Set(w.items.map(i=>i.exId))];
/* 한 운동에서 이 종목의 세트가 앞선 기록을 넘은 모든 순간 */
function prScan(id,w){
  const e=ex(id),old=S.workouts.filter(o=>o.id!==w.id&&o.startAt<w.startAt).flatMap(o=>mainsOf(o,id));if(!old.length)return[];
  return PM[e.type].flatMap(m=>{let b=old[0];old.forEach(s=>{if(tops(m,s,b))b=s});const H=[];mainsOf(w,id).forEach(s=>{if(beats(m,s,b))H.push({e,m,s});if(tops(m,s,b))b=s});return H})}
/* 종목·지표마다 가장 높은 신기록 하나 */
const prsOf=w=>ENV.recFail?[]:exIds(w).flatMap(id=>{const o={};prScan(id,w).forEach(h=>o[h.m]=h);return Object.values(o)});
function pTxt(e,m,s,h){const u=unit(),c=(k,t)=>h?C(k,t):t;
  return m==='w'?c('w',(e.type==='a'?'+':'')+wv(s)+u):m==='v'?c('w',Math.round(conv(N(s.w),s.u||'kg',u)*s.r).toLocaleString()+u):m==='t'?c('t',dur(+s.t)):m==='s'?c('r',s.r+'회')+` (보조 ${wv(s)}${u})`:c('r',s.r+'회')}
/* 운동 하나의 그래프 값. 최고값은 본 세트만, 볼륨은 드롭까지 */
const GM={w:['w','vol'],b:['r'],a:['w'],s:['s'],t:['t']};
function gVal(m,sets){
  const M=sets.filter(s=>isMain(s)&&s.done!==false),u=unit(),w=s=>conv(N(s.w),s.u||'kg',u);if(!M.length)return null;
  if(m==='vol')return{v:Math.round(sets.filter(s=>s.k!=='u'&&s.done!==false).reduce((a,s)=>a+w(s)*N(s.r),0))};
  let b=M[0];M.forEach(s=>{if(tops(m,s,b))b=s});return{v:m==='w'?N(wv(b)):pVal(m,b),as:m==='s'?Math.round(w(b)*10)/10:null}}
const gTxt=(e,m,g)=>m==='w'?(e.type==='a'?'+':'')+f1(g.v)+unit():m==='vol'?g.v.toLocaleString()+unit():m==='t'?dur(g.v):g.v+'회'+(m==='s'?` (보조 ${f1(g.as)}${unit()})`:'');
const GC={w:'w',vol:'w',r:'r',s:'r',t:'t'};
const prevWith=(w,id)=>S.workouts.find(o=>o.id!==w.id&&o.startAt<w.startAt&&mainsOf(o,id).length);
/* 직전 같은 종목보다 늘어난 점. 신기록으로 이미 보여 준 지표는 빼고 최대 3개, 종목이 겹치지 않는 것부터 */
function gains(w,prs){
  if(ENV.recFail)return[];const L=[];
  exIds(w).forEach(id=>{const e=ex(id),o=prevWith(w,id);if(!o)return;const all=x=>x.items.filter(i=>i.exId===id).flatMap(i=>i.sets);
    GM[e.type].forEach(m=>{if(prs.some(p=>p.e.id===id&&p.m===m))return;const a=gVal(m,all(o)),b=gVal(m,all(w));if(!a||!b||b.v<=a.v+(m==='w'?.05:m==='vol'?Math.max(.5,a.v*6e-4):0)||(m==='s'&&b.as>a.as+.05))return;L.push({e,m,a,b,rel:a.v?(b.v-a.v)/a.v:1})})});
  L.sort((x,y)=>y.rel-x.rel);const one=L.filter((x,i)=>L.findIndex(y=>y.e.id===x.e.id)===i);return[...one,...L.filter(x=>!one.includes(x))].slice(0,3)}
const josa=t=>(t.charCodeAt(t.length-1)-44032)%28?'이':'가';
const gainTxt=g=>`${esc(g.e.name)} ${pName(g.e,g.m)}${josa(pName(g.e,g.m))} ${C('d',g.m==='s'||g.m==='r'?g.b.v-g.a.v+'회':g.m==='t'?dur(g.b.v-g.a.v):f1(g.b.v-g.a.v).replace(/\B(?=(\d{3})+(?!\d))/g,',')+unit())} 늘었습니다`;
/* 운동일별 점. 같은 날 여러 번이면 하루로 묶음 */
function gSeries(id,m,range){
  const from=range==='all'?0:(d=>(d.setMonth(d.getMonth()-3),d.setHours(0,0,0,0)))(new Date()),D={};
  S.workouts.forEach(w=>{if(w.startAt<from||!mainsOf(w,id).length)return;const k=dk(w.startAt);(D[k]=D[k]||{at:w.startAt,sets:[]}).sets.push(...w.items.filter(i=>i.exId===id).flatMap(i=>i.sets))});
  return Object.values(D).sort((a,b)=>a.at-b.at).map(d=>({at:d.at,...gVal(m,d.sets)}))}
