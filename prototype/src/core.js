/* ===== B. 상태 모델 (Compose: ViewModel StateFlow) =====
   S 저장되는 앱 데이터 / UI 화면 상태 / ENV 기기 환경(시연 도구가 바꿈) */
const KEY='setive-proto-v2';
let S,UI,ENV={notif:'on',chip:true,pip:true,alarm:true,recFail:false,saveFail:false,vpip:true,chGo:true,chEnd:true,ring:'sound',pipbar:false,theme:'light',fs:1,w:412};
const uiInit=()=>({where:'app',prev:'app',locked:false,tab:'home',stack:[],sheet:null,snack:null,pip:null,pipMenu:false,pipPos:null,shade:false,hud:null,
  openItem:null,errs:{},month:null,day:null,recView:'cal',sp:'week',so:0,sm:'sets',spart:null,qp:'',lic:null,q:'',part:'',eq:'',solo:null,loading:false,saveErr:false,off:{},chat:[['운동 중이야?'],['응 벤치 하는 중',1],['끝나면 밥 먹자. 7시 반 어때?']],vid:{play:true,full:false}});
const clone=o=>JSON.parse(JSON.stringify(o));
function persist(){
  if(ENV.saveFail){UI.saveErr=true;return false}
  try{localStorage.setItem(KEY,JSON.stringify(S))}catch(e){UI.saveErr=true;return false}
  UI.saveErr=false;return true;
}
const mergeSet=o=>{const d=seed('empty').settings,r={...d,...o};if(!plateOk(r.plate))r.plate=d.plate;return r};
function load(){try{const r=JSON.parse(localStorage.getItem(KEY));if(r&&r.settings&&r.workouts){r.settings=mergeSet(r.settings);return r}}catch(e){}return seed('base')}
const commit=()=>{persist();render()};
/* 앱 화면에만 적용되는 테마·글씨 크기. 글씨는 휴대폰 글꼴 크기와 곱하고 2배까지만 */
const inApp=()=>UI.where==='app'&&!UI.locked;
const themeNow=()=>inApp()&&S.settings.theme!=='sys'?S.settings.theme:ENV.theme;
const TXT=[1,1.15,1.3],textNow=()=>inApp()?Math.max(ENV.fs,Math.min(2,ENV.fs*TXT[S.settings.text])):ENV.fs;

/* ===== C. 계산 ===== */
const esc=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const N=v=>{if(v===''||v==null)return NaN;return Number(String(v).replace(',','.'))};
const LB=2.2046226218;
const conv=(w,u,to)=>u===to?w:to==='lb'?w*LB:w/LB;
const f1=v=>String(+(Math.round(v*100)/100).toFixed(2));
const unit=()=>S.settings.unit;
const wv=s=>s.w===''||s.w==null?'':isNaN(N(s.w))?s.w:(s.u||'kg')===unit()?f1(N(s.w)):String(Math.round(conv(N(s.w),s.u||'kg',unit())*10)/10);
const ex=id=>S.exercises.find(e=>e.id===id)||CATALOG.find(e=>e.id===id);
const exRest=id=>S.exRest[id]??null;
const allEx=()=>[...S.exercises.filter(e=>!e.archived),...CATALOG];
const mmss=s=>{s=Math.max(0,s);const m=Math.floor(s/60);return String(m).padStart(2,'0')+':'+String(s%60).padStart(2,'0')};
const dur=s=>s<120?s+'초':Math.floor(s/60)+'분'+(s%60?' '+s%60+'초':'');
const el=ms=>{const s=Math.max(0,Math.floor(ms/1000)),h=Math.floor(s/3600);return(h?h+':':'')+String(Math.floor(s/60)%60).padStart(2,'0')+':'+String(s%60).padStart(2,'0')};
const elK=ms=>{const m=Math.max(1,Math.round(ms/6e4));return m<60?m+'분':Math.floor(m/60)+'시간'+(m%60?' '+m%60+'분':'')};
const WD='일월화수목금토';
const dt=t=>{const d=new Date(t);return`${d.getMonth()+1}월 ${d.getDate()}일 ${WD[d.getDay()]}`};
const hm=t=>{const d=new Date(t);return String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0')};
const dk=t=>{const d=new Date(t);return d.getFullYear()+'-'+(d.getMonth()+1)+'-'+d.getDate()};
const ago=t=>{const a=new Date();a.setHours(0,0,0,0);const b=new Date(t);b.setHours(0,0,0,0);const n=Math.round((a-b)/DAY);return n===0?'오늘':n===1?'어제':n+'일 전'};
function setTxt(e,s){const u=unit();return e.type==='w'?`${wv(s)}${u} × ${s.r}`:e.type==='a'?`+${wv(s)}${u} × ${s.r}`:e.type==='s'?`보조 ${wv(s)}${u} × ${s.r}`:e.type==='b'?`${s.r}회`:dur(+s.t)}
/* 숫자 색: 시간 ct, 중량·볼륨 cw, 횟수 cr, 완료 세트 cd. 단위 글자를 항상 함께 써서 색만으로 구분하지 않음 */
const C=(k,t)=>`<i class="c${k}">${t}</i>`;
function setH(e,s){const u=unit(),w=esc(wv(s))+u,r=esc(s.r);return e.type==='t'?C('t',dur(+s.t)):e.type==='b'?C('r',r+'회'):(e.type==='a'?C('w','+'+w):e.type==='s'?'보조 '+C('w',w):C('w',w))+' × '+C('r',r)}
const mag=(e,s)=>e.type==='w'?conv(N(s.w),s.u||'kg','kg')*N(s.r):e.type==='t'?N(s.t):N(s.r);
const has=(e,k)=>k==='w'?'was'.includes(e.type):k==='r'?e.type!=='t':e.type==='t';
function lastPerf(exId,skip){if(ENV.recFail)return null;for(const w of S.workouts){if(w.id===skip)continue;const it=w.items.find(i=>i.exId===exId&&i.sets.some(isMain));if(it)return{sets:it.sets,at:w.endAt,w}}return null}
const perfs=exId=>S.workouts.filter(w=>w.items.some(i=>i.exId===exId)).map(w=>({w,it:w.items.find(i=>i.exId===exId)}));
/* 화면의 세트 수는 본 세트만. 드롭은 앞 본 세트에 묶고 워밍업은 빼고 셈 */
const doneN=it=>it.sets.filter(s=>s.done&&isMain(s)).length;
const anyDone=a=>a.items.some(i=>i.sets.some(s=>s.done));
const totals=w=>{let sets=0,reps=0,vol=0,n=0;w.items.forEach(i=>{const e=ex(i.exId);i.sets.forEach(s=>{if(s.done===false||s.k==='u')return;if(isMain(s))sets++;if(e.type!=='t')reps+=N(s.r)||0;if(e.type==='w'){vol+=(conv(N(s.w),s.u||'kg',unit())*N(s.r))||0;n++}})});return{sets,reps,vol:Math.round(vol),n}};
const restFor=it=>it.rest??exRest(it.exId)??S.settings.rest;
function nextSet(){const a=S.active;if(!a)return null;const from=Math.max(0,a.items.findIndex(i=>i.id===UI.openItem));const ord=[...a.items.slice(from),...a.items.slice(0,from)];for(const it of ord){const x=it.sets.findIndex(s=>!s.done);if(x>=0)return{it,x,s:it.sets[x]}}return null}
const validName=s=>s&&s.trim().length>0;
function setErr(e,s){
  if(has(e,'w')){const w=N(s.w);if(isNaN(w))return[e.type==='s'?'보조 중량이 필요합니다':'중량이 필요합니다','w'];if(w<0)return['중량은 0 이상이어야 합니다','w'];if(e.type!=='w'&&w===0)return['0보다 큰 중량이 필요합니다','w']}
  if(has(e,'r')){const r=N(s.r);if(!(r>=1)||r%1)return['횟수는 1 이상이어야 합니다','r']}
  if(has(e,'t')){const t=N(s.t);if(!(t>=1)||t%1)return['시간은 1초 이상이어야 합니다','t']}
  return null;
}
const norm=(e,s)=>{if(has(e,'w'))s.w=N(s.w);if(has(e,'r'))s.r=N(s.r);if(has(e,'t'))s.t=N(s.t);return s};

/* ===== D. 타이머 (종료 시각 기준, 한 번에 하나) ===== */
const live=()=>S.timer&&(S.timer.st==='run'||S.timer.st==='pause');
const left=(t=S.timer)=>!t?0:t.st==='run'?Math.max(0,Math.ceil((t.endAt-Date.now())/1000)):t.left;
function timerName(t){if(t.kind==='solo')return'휴식 타이머';const a=S.active,it=a&&a.items.find(i=>i.id===t.itemId);if(!it)return a?a.name:'휴식';const st=it.sets.find(s=>s.id===t.setId);return ex(it.exId).name+' '+(st&&st.k==='u'?'워밍업':doneN(it)+(a.routineId?'/'+mainN(it.sets):'세트 완료'))}
function startTimer(kind,sec,itemId,setId){
  S.timer={id:uid(),kind,init:sec,span:sec,st:'run',endAt:Date.now()+sec*1000,left:sec,itemId:itemId||null,setId:setId||null,noteOff:false,pipOff:false};
  S.ended=null;UI.hud=null;say(`휴식 ${dur(sec)} 시작`);
}
function killTimer(){S.timer=null;if(UI.pip==='timer'){UI.pip=null;UI.pipMenu=false}}
function adjust(d){
  const t=S.timer;if(!live())return;const l=left()+d;
  if(l<=0)return expire();
  t.span=Math.max(t.span+d,l);if(t.st==='run')t.endAt+=d*1000;else t.left=l;t.left=l;say('남은 시간 '+dur(l));
}
function toggleT(){const t=S.timer;if(!live())return;if(t.st==='run'){t.left=left();t.st='pause';say('휴식 멈춤')}else{t.endAt=Date.now()+t.left*1000;t.st='run';say('휴식 다시 시작')}}
const away=()=>UI.where!=='app'||UI.locked;
function expire(){
  const t=S.timer;if(!live())return;
  const name=t.kind==='solo'?'휴식 타이머':timerName(t);t.st='over';
  S.ended={id:t.id,kind:t.kind,at:Date.now()};
  if(UI.pip==='timer'){UI.pip=null;UI.pipMenu=false}
  const aw=away(),got=!aw||(ENV.notif==='on'&&ENV.chEnd);
  if(aw&&got&&!UI.shade)UI.hud=t.id;
  if(got&&S.settings.sound&&ENV.ring==='sound')beep();if(got&&S.settings.vib&&ENV.ring!=='mute'&&navigator.vibrate)try{navigator.vibrate([200,100,200])}catch(e){}
  say('휴식 끝. '+name);persist();render();
  if(UI.hud)setTimeout(()=>{if(UI.hud===t.id){UI.hud=null;render()}},6000);
}
let AC;function beep(){try{AC=AC||new(window.AudioContext||webkitAudioContext)();[0,.22].forEach(o=>{const a=AC.createOscillator(),g=AC.createGain();a.frequency.value=880;g.gain.setValueAtTime(.12,AC.currentTime+o);g.gain.exponentialRampToValueAtTime(.001,AC.currentTime+o+.18);a.connect(g).connect(AC.destination);a.start(AC.currentTime+o);a.stop(AC.currentTime+o+.2)})}catch(e){}}
const say=m=>{const l=document.getElementById('live');if(l){l.textContent='';setTimeout(()=>l.textContent=m,30)}};
function snack(msg,undo,icon){UI.snack={msg,undo,icon,id:uid()};const id=UI.snack.id;say(msg);setTimeout(()=>{if(UI.snack&&UI.snack.id===id){UI.snack=null;render()}},undo?7000:3200)}

/* ===== E. 운동 만들기 ===== */
function prefill(exId,target,tAt){
  /* 줄 구성은 루틴 목표 → 지난 기록 → 빈 세트 3개. 값은 같은 종류의 같은 순번끼리만 가져옴. 빈 목표는 지난 기록으로 채움 */
  const lp=lastPerf(exId),e=ex(exId),hasT=!!(target&&target.length),base=hasT?target:lp?lp.sets:[{},{},{}],L=lp?slotMap(lp.sets):{},K=slots(base),useT=hasT&&lp&&tAt>lp.at;
  const sets=base.map((b0,i)=>{const a=L[K[i].key],b=hasT?b0:null,src=(useT?[b,a]:[a,b]).filter(Boolean),of=k=>src.find(s=>s[k]!==''&&s[k]!=null),o={id:uid(),done:false,...(b0.k?{k:b0.k}:{})};
    if(has(e,'w')){const s=of('w');o.w=s?s.w:'';o.u=s?s.u||'kg':unit()}
    if(has(e,'t')){const s=of('t');o.t=s?s.t:''}else{const s=of('r');o.r=s?s.r:''}
    return o});
  return{sets,newGoal:!!useT};
}
function begin(w){UI.day=null;UI.qp='';scr.workout=0;S.active={id:uid(),startAt:Date.now(),note:'',routineId:null,...w};S.ended=null;UI.openItem=S.active.items[0]?.id||null;UI.errs={};UI.stack=[{n:'workout'}];commit()}
function startRoutine(id){guard(()=>{const r=S.routines.find(x=>x.id===id);begin({name:r.name,routineId:id,items:r.items.map(it=>({id:uid(),exId:it.exId,rest:it.rest,note:'',...prefill(it.exId,it.sets,it.targetAt)}))})})}
function startFree(){guard(()=>{begin({name:'자유 운동',items:[]})})}
function repeat(id){guard(()=>{const w=S.workouts.find(x=>x.id===id);begin({name:w.name,routineId:S.routines.some(r=>r.id===w.routineId)?w.routineId:null,items:w.items.map(it=>({id:uid(),exId:it.exId,rest:it.rest,note:'',sets:it.sets.map(s=>({...s,id:uid(),done:false}))}))})})}
function guard(fn){
  const go=()=>askNotif(fn);
  if(!S.active)return go();
  const n=S.active.items.reduce((a,i)=>a+doneN(i),0),some=anyDone(S.active);
  confirm_('진행 중인 운동이 있습니다',`${S.active.name} · 완료 ${n}세트`,[
    ['이어서 하기','p',()=>{UI.stack=[{n:'workout'}];render()}],
    [some?'완료한 세트 저장하고 새로 시작':'삭제하고 새로 시작',some?'s':'d',()=>{if(some)saveActive([]);else dropActive();go()}],['취소','t']]);
}
function askNotif(fn){
  if(ENV.notif!=='ask')return fn();
  UI.sheet={k:'confirm',title:'휴식 시간을 알림으로 표시하시겠습니까?',body:'다른 앱에서도 남은 시간을 보고 조작할 수 있습니다.',acts:[
    ['알림 켜기','p',()=>{UI.sheet={k:'confirm',sys:true,title:'Setive에서 알림을 보내도록 허용하시겠습니까?',body:'',acts:[['허용','p',()=>{ENV.notif='on';fn();render()}],['허용 안 함','s',()=>{ENV.notif='off';fn();render()}]]};render()}],
    ['나중에','t',()=>{fn();render()}]]};render();
}
function confirm_(title,body,acts){UI.sheet={k:'confirm',title,body,acts};render()}
function menu_(title,items,kind){UI.sheet={k:'menu',title,items,kind};render()}

/* ===== F. 세트 기록 ===== */
const findSet=(iid,sid)=>{const it=S.active&&S.active.items.find(i=>i.id===iid);return it?[it,it.sets.find(s=>s.id===sid)]:[]};
let lastTap={};
function check(iid,sid){
  const[it,s]=findSet(iid,sid);if(!s)return;const now=Date.now();
  /* 빠른 두 번 누름은 한 번으로. 완료 뒤 화면이 바뀌어 다른 세트가 손가락 아래로 와도 무시 */
  if(now-lastTap.t<(lastTap.id===sid?600:400))return;
  /* 세트는 앞에서부터 차례로만 완료 */
  const turn=it.sets.findIndex(x=>!x.done);if(!s.done&&it.sets[turn]!==s){snack(`${slotName(it.sets,turn)}부터 완료할 수 있습니다`);return render()}
  lastTap={id:sid,t:now};
  if(s.done){s.done=false;delete s.doneAt;if(S.timer&&S.timer.setId===sid)killTimer();say('세트 완료 취소');return commit()}
  const e=ex(it.exId),er=setErr(e,s);
  if(er){UI.errs[sid]=er;render();const f=document.querySelector(`[data-in="${iid},${sid},${er[1]}"]`);if(f)f.focus();return}
  delete UI.errs[sid];norm(e,s);s.done=true;s.doneAt=now;UI.popId=sid;
  if(it.sets.every(x=>x.done)){const nx=nextSet();if(nx)UI.openItem=nx.it.id}
  if(S.settings.pr&&isMain(s)&&!ENV.recFail){const H=prScan(it.exId,S.active).filter(h=>h.s===s);if(H.length)snack('신기록 · '+H.map(h=>pName(h.e,h.m)+' '+pTxt(h.e,h.m,s)).join(', '),null,'cup')}
  /* 다음이 드롭이면 쉬지 않고 이어 감. 남아 있던 세트 휴식은 끝내고 독립 타이머는 유지 */
  const nx=it.sets[turn+1];if(nx&&nx.k==='d'&&!nx.done){if(S.timer&&(S.timer.kind==='rest'||S.timer.st==='over'))killTimer();S.ended=null;return commit()}
  const run=()=>{if(S.settings.auto)startTimer('rest',restFor(it),iid,sid);commit()};
  if(S.settings.auto&&live()&&S.timer.kind==='solo'){persist();return confirm_('세트 휴식을 시작하시겠습니까?','세트는 저장했습니다.\n진행 중인 휴식 타이머를 끝냅니다.',[['세트 휴식 시작','p',run],['지금 타이머 유지','s',()=>commit()]])}
  if(!S.settings.auto&&S.timer&&S.timer.st==='over')S.timer=null;
  if(S.settings.auto)run();else commit();
}
function withUndo(msg,fn){const a=clone(S.active),t=clone(S.timer);fn();snack(msg,()=>{S.active=a;if(t&&(!S.timer||S.timer.id===t.id))S.timer=t;commit()});commit()}
function dropActive(){S.active=null;if(S.timer&&S.timer.kind==='rest')killTimer()}
function saveActive(goalIds){
  const a=S.active,now=Date.now();
  const w={id:uid(),name:a.name,routineId:a.routineId,startAt:a.startAt,endAt:now,note:a.note,items:a.items.map(i=>({id:i.id,exId:i.exId,rest:i.rest,note:i.note,sets:keepDone(i.sets)})).filter(i=>i.sets.length)};
  const r=S.routines.find(x=>x.id===a.routineId);
  if(r)goalIds.forEach(id=>{const it=r.items.find(x=>x.exId===id),d=w.items.find(x=>x.exId===id);if(it&&d){
    const have=slotMap(d.sets),L=slots(it.sets),D=slots(d.sets),all=[...d.sets.map((s,i)=>{const c=clone(s);delete c.done;delete c.doneAt;c.id=uid();return[D[i].ord,c]}),...it.sets.map((s,i)=>[L[i].ord,s,L[i].key]).filter(x=>!have[x[2]])];
    all.sort((x,y)=>x[0][0]-y[0][0]||x[0][1]-y[0][1]||x[0][2]-y[0][2]);it.sets=fixKinds(all.map(x=>x[1]));it.targetAt=now}});
  S.workouts.unshift(w);S.workouts.sort((x,y)=>y.startAt-x.startAt);dropActive();return w;
}
function goalDiffs(){
  const a=S.active,r=S.routines.find(x=>x.id===a.routineId);if(!r)return[];
  return a.items.map(i=>{const g=r.items.find(x=>x.exId===i.exId),d=i.sets.filter(s=>s.done),e=ex(i.exId);if(!g||!d.length)return null;
    const x=s=>(isMain(s)?'':KN[s.k]+' ')+(setErr(e,s)?s.r?s.r+'회':'빈칸':setTxt(e,s)),dd=keepDone(i.sets),G=slotMap(g.sets),K=slots(dd),A=g.sets.map(x).join(', '),B=dd.map(x).join(', ');return dd.every((s,k)=>G[K[k].key]&&x(s)===x(G[K[k].key]))?null:{id:i.exId,name:e.name,A,B}}).filter(Boolean);
}
function finish(){
  const a=S.active,done=a.items.reduce((n,i)=>n+doneN(i),0),rest=a.items.reduce((n,i)=>n+mainN(i.sets)-doneN(i),0);
  if(!anyDone(a))return confirm_('저장하지 않고 끝내시겠습니까?','완료한 세트가 없습니다.',[['저장하지 않고 끝내기','d',()=>{dropActive();UI.stack=[];UI.tab='home';commit()}],['계속 운동하기','s']]);
  UI.sheet={k:'finish',done,rest,left:a.items.some(i=>i.sets.some(s=>!s.done)),diffs:goalDiffs(),on:{}};render();
}
/* 루틴 저장 */
function toRoutine(w){const r={id:uid(),name:w.name,items:w.items.map(i=>({id:uid(),exId:i.exId,rest:i.rest,targetAt:w.endAt,sets:i.sets.map(s=>{const c=clone(s);delete c.done;delete c.doneAt;return{...c,id:uid()}})}))};UI.stack.push({n:'routine',d:r,isNew:true,o:''});render()}

/* ===== G. 이동 ===== */
const top_=()=>UI.stack[UI.stack.length-1];
const SK={exercise:'ex',exform:'exf'};
const push=r=>{scr[SK[r.n]||r.n]=0;UI.stack.push(r);UI.sheet=null;render()};
function pop(force){
  const r=top_();if(!r)return;
  if(!force&&r.o!==undefined&&JSON.stringify(r.d)!==r.o&&(r.n!=='routine'||r.d.items.length||r.d.name))
    return confirm_('저장하지 않고 나가시겠습니까?','바꾼 내용이 사라집니다.',[['저장하지 않고 나가기','d',()=>pop(true)],['계속 편집','s']]);
  UI.stack.pop();if(r.n==='picker'){UI.q='';UI.part='';UI.eq=''}render();
}
function goto_(w){
  if(UI.where===w&&!UI.shade){UI.locked=false;return render()}
  const from=UI.where;UI.shade=false;UI.hud=null;
  if(w!=='recents'||from!=='recents')UI.prev=from;
  UI.where=w;UI.locked=false;
  if(w==='app'){if(UI.pip==='timer')UI.pip=null;UI.pipMenu=false;S.ended=null}
  if(from==='app'&&w!=='app'&&S.settings.pip&&live()&&S.timer.st==='run'&&!S.timer.pipOff)showPip();
  if(from==='video'&&w!=='video'&&UI.vid.play&&ENV.vpip){if(UI.pip==='timer')S.timer.pipOff=true;UI.pip='video';UI.pipMenu=false;UI.vid.full=false}
  else if(from==='video'&&w!=='video'){UI.vid.play=false;UI.vid.full=false}
  if(w==='video'){if(UI.pip==='video')UI.pip=null;UI.vid.play=true}
  commit();
}
function showPip(){if(!ENV.pip||!live())return;if(UI.pip==='video')UI.vid.play=false;UI.pip='timer';UI.pipMenu=false}
function openFromNote(kind){goto_('app');if(kind==='rest'&&S.active)UI.stack=[{n:'workout'}];else if(kind==='solo')UI.stack=[{n:'timer'}];const it=S.timer&&S.timer.itemId;if(it&&S.active){const i=S.active.items.find(x=>x.id===it);if(i&&!i.sets.every(s=>s.done))UI.openItem=it}render()}
function back(){
  if(UI.locked)return;
  if(UI.sheet){UI.sheet=null;return render()}
  if(UI.shade){UI.shade=false;return render()}
  if(UI.where==='app'){if(UI.stack.length)return pop();if(UI.tab!=='home'){UI.tab='home';return render()}return goto_('home')}
  if(UI.where==='video'&&UI.vid.full){UI.vid.full=false;return render()}
  if(UI.where==='sysset')return goto_('app');
  if(UI.where!=='home')goto_('home');
}
/* ===== H. 백업 ===== */
function exportBackup(){
  const o={app:'Setive',version:1,exportedAt:Date.now(),data:{exercises:S.exercises,exRest:S.exRest,routines:S.routines,workouts:S.workouts,settings:S.settings}};
  const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([JSON.stringify(o)],{type:'application/json'}));const d=new Date();
  a.download=`Setive-백업-${d.getFullYear()}${String(d.getMonth()+1).padStart(2,'0')}${String(d.getDate()).padStart(2,'0')}.json`;a.click();setTimeout(()=>URL.revokeObjectURL(a.href),2e3);
  S.lastBackup=Date.now();snack('백업 파일을 저장했습니다');commit();
}
function readBackup(txt){
  let o;try{o=JSON.parse(txt);const d=o.data,num=v=>typeof v==='number'&&isFinite(v);if(o.app!=='Setive'||o.version!==1)throw 0;
    if(![d.exercises,d.routines,d.workouts].every(Array.isArray)||!['kg','lb'].includes(d.settings.unit)||!num(d.settings.rest))throw 0;
    const ids=new Set([...CATALOG.map(e=>e.id),...d.exercises.map(e=>e.id)]);
    d.exercises.forEach(e=>{if(!validName(e.name)||!TYPES[e.type])throw 0});
    d.routines.forEach(r=>{if(!validName(r.name))throw 0;r.items.forEach(i=>{if(!ids.has(i.exId)||!Array.isArray(i.sets))throw 0})});
    d.workouts.forEach(w=>{if(!num(w.startAt)||!num(w.endAt))throw 0;w.items.forEach(i=>{if(!ids.has(i.exId)||!Array.isArray(i.sets))throw 0})});
    /* 세트 종류가 없는 백업은 모두 본 세트 */
    [...d.routines,...d.workouts].forEach(x=>x.items.forEach(i=>{i.sets.forEach(s=>{if(s.k!=='u'&&s.k!=='d')delete s.k});fixKinds(i.sets)}));
  }catch(e){return confirm_('백업 파일을 읽을 수 없습니다','손상됐거나 Setive 백업 파일이 아닙니다.\n지금 기록은 그대로 있습니다.',[['다른 파일 고르기','p',()=>document.getElementById('file').click()],['닫기','t']])}
  const d=o.data;confirm_('이 백업으로 바꾸시겠습니까?',`${dt(o.exportedAt)} 백업 · 운동 ${d.workouts.length}회, 루틴 ${d.routines.length}개, 내 종목 ${d.exercises.length}개\n지금 있는 운동 ${S.workouts.length}회와 루틴 ${S.routines.length}개는 사라집니다.${S.active?'\n진행 중인 운동도 함께 사라집니다.':''}`,[
    ['백업으로 바꾸기','d',()=>{const old=clone(S);S={...seed('empty'),...clone(d),settings:mergeSet(d.settings),exRest:d.exRest||{},lastBackup:S.lastBackup};killTimer();UI.stack=[];if(!persist()){S=old;UI.saveErr=false;return confirm_('복원하지 못했습니다','저장 공간이 부족합니다.\n지금 기록은 그대로 있습니다.',[['확인','p']])}snack('백업에서 복원했습니다');commit()}],['취소','s']]);
}
