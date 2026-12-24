/* ===== L. 조작 (Compose: 화면 이벤트 → ViewModel 액션) ===== */
const draft=()=>top_()&&top_().d;
const mv=(arr,id,d)=>{const i=arr.findIndex(x=>x.id===id),j=i+d;if(j<0||j>=arr.length)return;[arr[i],arr[j]]=[arr[j],arr[i]]};
const actItem=id=>S.active.items.find(i=>i.id===id);
const newPick=(mode,cb)=>push({n:'picker',mode,sel:[],cb});
function soloStart(sec){askNotif(()=>{const go=()=>{startTimer('solo',sec);if(!top_()||top_().n!=='timer')UI.stack.push({n:'timer'});commit()};
  if(live()&&S.timer.kind==='rest')return confirm_('새 타이머를 시작하시겠습니까?','진행 중인 세트 휴식을 끝냅니다.',[['새 타이머 시작','p',go],['지금 휴식 유지','s']]);go()})}
const secOf=(m,s)=>{const a=m===''?0:N(m),b=s===''?0:N(s),v=a*60+b;return a%1||b%1||!(v>=1)||v>3600?null:v};
function editSheet(it){menuRest(ex(it.exId).name+' 휴식',it.rest,'기본값 쓰기 ('+dur(exRest(it.exId)??S.settings.rest)+')',v=>{it.rest=v})}
function menuRest(title,cur,def,cb){UI.sheet={k:'rest',title,cur,def,cb};render()}
/* 세트 추가는 마지막 본 세트의 값으로 본 세트를 만듦 */
const nextMain=sets=>{const c={...clone([...sets].reverse().find(isMain)||sets[sets.length-1]),id:uid(),done:false,doneAt:undefined};delete c.k;return c};
const blankSet=e=>({id:uid(),done:false,...(has(e,'w')?{w:'',u:unit()}:{}),...(has(e,'t')?{t:''}:{r:''})});
const dropItem=(sets,st)=>['drop','드롭 세트 추가',()=>{const x=sets.indexOf(st),at=groupEnd(sets,x);sets.splice(at,0,{...clone(sets[at-1]),id:uid(),k:'d',doneAt:undefined,done:top_().n==='record'});commit()},'',st.k==='u'];
/* 원판 계산 창에서 값이 바뀌면 결과 부분만 다시 그림 */
const plateDraw=()=>{document.getElementById('pcres').innerHTML=plateRes();document.getElementById('pcbtn').innerHTML=plateBtn();cache.sheet=null};
const ACT={
  tab(k){UI.tab=k;UI.stack=[];if(k==='records')UI.day=UI.day||null;render()},
  pop:()=>pop(),sysBack:back,goHome(){UI.stack=[];UI.tab='home';render()},
  goStat(){UI.stack=[];UI.tab='records';UI.recView='stat';UI.sp='week';UI.so=0;scr.stats=0;render()},recView(k){UI.recView=k;scr.stats=0;render()},sPer(k){UI.sp=k;UI.so=0;render()},sOff(k){UI.so=Math.max(0,+k);render()},sMet(k){UI.sm=k;render()},sPart(k){UI.spart=UI.spart===k?null:k;render()},doc(k){UI.lic=null;push({n:'doc',k})},lic(i){UI.lic=UI.lic===+i?null:+i;render()},
  goSet(id){UI.sheet=null;UI.stack=[];UI.tab='settings';render();const e=document.getElementById('set-'+id),b=e.closest('.scroll');b.scrollTop=e.offsetTop-b.offsetTop-8;scr.settings=b.scrollTop},
  theme(k){S.settings.theme=k;commit()},text(k){S.settings.text=+k;commit()},
  notifOn(){ENV.notif==='ask'?askNotif(()=>{}):goto_('sysset')},
  qPart(k){UI.qp=k;render()},qAdd(id){const it={id:uid(),exId:id,rest:null,note:'',...prefill(id)};S.active.items.push(it);UI.openItem=it.id;say(ex(id).name+' 추가');commit();document.querySelector('.ex.open')?.scrollIntoView({block:'start'})},
  clearQ(){UI.q='';scr.picker=0;render();document.getElementById('q').focus()},
  subT(k){const d=draft(),i=d.sub.indexOf(k);i<0?d.sub.push(k):d.sub.splice(i,1);render()},
  resume(){UI.stack=[{n:'workout'}];render()},
  start:startRoutine,free:startFree,repeat,
  timer(){push({n:'timer'})},solo:p=>soloStart(+p),
  soloGo(){const s=secOf(document.getElementById('tmin').value,document.getElementById('tsec').value);UI.msErr=!s;if(!s)return render();soloStart(s)},
  pick(p){UI.msErr=false;if(S.timer&&S.timer.st==='ready')Object.assign(S.timer,{left:+p,init:+p,span:+p});UI.solo=+p;commit()},
  record(id){push({n:'record',id})},browse(){newPick('browse')},browsePart(k){newPick('browse');UI.part=k;render()},exercise(id){push({n:'exercise',id})},myEx(){push({n:'myex'})},
  /* 타이머 */
  toggleT(){toggleT();commit()},adj(p){adjust(+p);if(live())commit()},
  endT(){const t=S.timer,over=t&&t.st==='over';killTimer();S.ended=null;UI.hud=null;if(!over)say('휴식 종료');if(top_()&&top_().n==='timer'&&t&&t.kind==='rest')UI.stack.pop();commit()},
  reset(){const t=S.timer;Object.assign(t,{st:'ready',left:t.init,span:t.init});S.ended=null;if(UI.pip==='timer')UI.pip=null;if(t.kind==='rest'){t.kind='solo';t.itemId=t.setId=null}commit()},
  restart(){const t=S.timer;startTimer(t.kind,t.init,t.itemId,t.setId);commit()},
  manual(){askNotif(()=>{const it=actItem(UI.openItem)||(nextSet()||{}).it;startTimer('rest',it?restFor(it):S.settings.rest,it&&it.id);commit()})},
  pipNow(){S.timer.pipOff=false;S.settings.pipHint=true;UI.where==='app'&&goto_('home');showPip();commit()},
  pipOn(){S.settings.pip=true;S.settings.pipHint=true;snack('다른 앱을 열면 작은 창이 열립니다');commit()},pipNo(){S.settings.pipHint=true;commit()},
  pipMenu(){UI.pipMenu=true;render();clearTimeout(ACT._m);ACT._m=setTimeout(()=>{UI.pipMenu=false;render()},4500)},
  pipX(){S.timer.pipOff=true;UI.pip=null;UI.pipMenu=false;commit()},vpipX(){UI.pip=null;UI.pipMenu=false;UI.vid.play=false;render()},
  off(k){UI.off[k]=1;render()},sysset(){goto_('sysset')},
  /* 세트 */
  open(id){UI.openItem=id;render();document.querySelector('.ex.open')?.scrollIntoView({block:'nearest'})},
  check(p){check(...p.split(','))},
  step(p){if(Date.now()-(lastTap.t||0)<400)return;const[i,s,k,d]=p.split(','),[it,st]=findSet(i,s),e=ex(it.exId);let v=k==='w'?N(wv(st)):N(st[k]);v=Math.max(k==='w'&&e.type==='w'?0:k==='w'?.5:1,Math.round(((isNaN(v)?0:v)+ +d)*100)/100);st[k]=v;if(k==='w')st.u=unit();delete UI.errs[s];commit()},
  setMenu(p){const[i,s]=p.split(','),[it,st]=findSet(i,s),x=it.sets.indexOf(st),last=it.sets.reduce((m,o,i)=>o.done?i:m,-1);menu_(`${ex(it.exId).name} ${slotName(it.sets,x)}`,[
    ['copy','같은 값으로 세트 추가',()=>{let at=st.k==='d'?groupEnd(it.sets,x):Math.max(x,last)+1;while(it.sets[at]&&it.sets[at].k==='d')at++;it.sets.splice(at,0,{...clone(st),id:uid(),done:false,doneAt:undefined});fixKinds(it.sets);commit()}],
    dropItem(it.sets,st),
    ['trash','세트 삭제',()=>withUndo('세트를 삭제했습니다',()=>{cutSet(it.sets,x);if(S.timer&&S.timer.setId===s)killTimer();if(!it.sets.length)S.active.items=S.active.items.filter(o=>o!==it)}),'d']],{sets:it.sets,st})},
  addSet(id){const it=actItem(id);it.sets.push(nextMain(it.sets));commit()},
  /* 루틴·기록 편집에서 세트 종류 */
  dKind(p){const[i,s]=p.split(','),it=draft().items.find(x=>x.id===i),st=it.sets.find(x=>x.id===s);menu_(`${ex(it.exId).name} ${slotName(it.sets,it.sets.indexOf(st))}`,[dropItem(it.sets,st)],{sets:it.sets,st})},
  sKind(k){const{sets,st}=UI.sheet.kind;UI.sheet=null;setKindOf(sets,st,k);say(KN[k]+(k==='u'?'으로':'로')+' 바꿨습니다');commit()},
  itemRest(id){editSheet(actItem(id))},
  plate(id){const it=actItem(id),x=Math.max(0,(i=>i<0?it.sets.length-1:i)(it.sets.findIndex(s=>!s.done))),st=it.sets[x];UI.sheet={k:'plate',e:ex(it.exId),st,name:slotName(it.sets,x),w:wv(st)};render()},
  plateStep(d){const s=UI.sheet,w=N(s.w);s.w=f1(Math.max(0,(isNaN(w)?0:w)+ +d));document.getElementById('pcw').value=s.w;plateDraw()},
  plateSet(v){const s=UI.sheet;s.st.w=+v;s.st.u=unit();delete UI.errs[s.st.id];UI.sheet=null;say('중량 '+wv(s.st)+unit()+' 적용');commit()},
  plates(){push({n:'plates'})},plateU(k){top_().u=k;render()},plateOwn(p){const[u,x]=p.split(','),P=S.settings.plate[u],i=P.own.indexOf(+x);i<0?P.own.push(+x):P.own.splice(i,1);P.own.sort((a,b)=>b-a);commit()},
  /* 기본 루틴 */
  starter(id){push({n:'starter',id})},
  starterAdd(id){const g=STARTERS.find(x=>x.id===id),old=S.routines.slice(),nm=n=>{let k=n,i=2;while(S.routines.some(r=>r.name===k))k=n+' '+i++;return k};
    const L=g.days.map(([n,it])=>({id:uid(),name:nm(n),items:it.map(([x,c,v])=>{const e=ex(exByName(x));return{id:uid(),exId:e.id,rest:null,targetAt:0,sets:Array.from({length:c},()=>{const s=blankSet(e);delete s.done;s[e.type==='t'?'t':'r']=v;return s})}})}));
    S.routines=[...L,...S.routines];UI.stack=[];UI.tab='routines';scr.routines=0;snack(L.length>1?`루틴 ${L.length}개를 추가했습니다`:'루틴을 추가했습니다',()=>{S.routines=old;commit()});commit()},
  /* 종목 그래프 */
  gMet(k){const p=top_();p.gm=k;p.gi=null;render()},gRange(k){const p=top_();p.gr=k;p.gi=null;render()},gMove(i){top_().gi=+i;render()},
  gTap(p,ev){const b=ev.target.closest('.gt'),r=b.getBoundingClientRect(),x=(ev.clientX-r.left)/r.width*100,X=b.dataset.x.split(',').map(Number);let k=0;X.forEach((v,i)=>{if(Math.abs(v-x)<Math.abs(X[k]-x))k=i});top_().gi=k;render()},
  itemMenu(id){const it=actItem(id),L=S.active.items,x=L.indexOf(it);menu_(ex(it.exId).name,[
    ['edit',it.note?'메모 고치기':'메모 쓰기',()=>ACT.note(id)],['timer','휴식 시간 바꾸기',()=>editSheet(it)],
    ['plus','워밍업 세트 추가',()=>{const T=it.sets,at=T.some(s=>s.done)?groupEnd(T,T.reduce((m,o,i)=>o.done?i:m,-1)):T.findIndex(isMain),l=T.filter(s=>s.k==='u').pop();T.splice(at<0?T.length:at,0,l?{...clone(l),id:uid(),done:false,doneAt:undefined}:{...blankSet(ex(it.exId)),k:'u'});fixKinds(T);UI.openItem=id;commit()}],
    ['up','위로 옮기기',()=>{mv(L,id,-1);commit()},'',!x],['down','아래로 옮기기',()=>{mv(L,id,1);commit()},'',x===L.length-1],
    ['trash','종목 빼기',()=>withUndo('종목을 뺐습니다',()=>{S.active.items=L.filter(i=>i.id!==id);if(S.timer&&S.timer.itemId===id)killTimer();UI.openItem=(nextSet()||{it:S.active.items[0]||{}}).it.id}),'d']])},
  wMenu(){menu_(S.active.name,[['edit',S.active.note?'운동 메모 고치기':'운동 메모 쓰기',()=>ACT.note()],['timer','휴식 바로 시작',()=>ACT.manual()],['trash','저장하지 않고 끝내기',()=>confirm_('이 운동을 삭제하시겠습니까?','완료한 세트도 저장되지 않습니다.',[['삭제','d',()=>{const a=S.active;dropActive();UI.stack=[];UI.tab='home';snack('운동을 삭제했습니다',()=>{S.active=a;commit()});commit()}],['계속 운동하기','s']]),'d']])},
  note(id){const o=id?actItem(id):S.active;UI.sheet={k:'note',title:id?ex(o.exId).name+' 메모':'운동 메모',v:o.note,cb:v=>{o.note=v}};render()},
  addEx(){newPick('workout',ids=>{ids.forEach(id=>S.active.items.push({id:uid(),exId:id,rest:null,note:'',...prefill(id)}));const n=S.active.items[S.active.items.length-ids.length];if(!nextSet()||nextSet().it.id===n.id||S.active.items.length===ids.length)UI.openItem=n.id})},
  finish,goal(id){UI.sheet.on[id]=!UI.sheet.on[id];render()},
  sFinish(){const w=saveActive(Object.keys(UI.sheet.on).filter(k=>UI.sheet.on[k]));UI.sheet=null;if(UI.snack&&UI.snack.icon)UI.snack=null;UI.stack=[{n:'record',id:w.id,fresh:true}];UI.day=dk(w.startAt);UI.month=null;scr.record=0;commit()},
  /* 시트 */
  sAct(i){const f=UI.sheet.acts[i][2];UI.sheet=null;f?f():0;render()},sItem(i){const f=UI.sheet.items[i][2];UI.sheet=null;f();render()},sClose(){UI.sheet=null;render()},
  sPick(p){UI.sheet.cur=+p;UI.sheet.err=false;render()},
  sRest(){const v=secOf(document.getElementById('smin').value,document.getElementById('ssec').value);if(!v){UI.sheet.err=true;return render()}UI.sheet.cb(v);UI.sheet=null;commit()},
  sRestDef(){UI.sheet.cb(null);UI.sheet=null;commit()},sNote(){UI.sheet.cb(document.getElementById('noteta').value.trim());UI.sheet=null;commit()},
  /* 종목 */
  part(v){UI.part=v;scr.picker=0;render()},eq(v){UI.eq=v;scr.picker=0;render()},clearF(){UI.part=UI.eq='';render()},
  pickEx(id){const L=top_().sel,i=L.indexOf(id);i<0?L.push(id):L.splice(i,1);render()},
  addSel(){const p=top_();UI.stack.pop();UI.q=UI.part=UI.eq='';p.cb(p.sel);commit()},
  newEx(){const pk=top_()&&top_().n==='picker'&&top_().mode!=='browse',d={name:UI.q&&top_().n==='picker'?UI.q:'',part:UI.part||'가슴',eq:UI.eq||'머신',type:'w',sub:[],alias:''};d.fig=autoFig(d.part,d.eq);push({n:'exform',d,o:JSON.stringify(d),pick:pk})},
  /* 동작 그림을 직접 고르기 전까지는 부위·기구에 맞춰 자동으로 바뀜 */
  exPart(k){const p=top_(),d=p.d;if(d.part===k)return;d.part=k;d.sub=d.sub.filter(x=>x!==k);d.fig=autoFig(k,d.eq);p.figM=false;render()},
  exEq(k){const p=top_(),d=p.d;d.eq=k;if(!p.figM)d.fig=autoFig(d.part,k);render()},
  exFig(k){const p=top_();p.d.fig=k;p.figM=true;render()},exType(k){top_().d.type=k;render()},
  exSave(){const p=top_(),d=p.d,n=d.name.trim();p.err=!n?'종목 이름이 필요합니다':allEx().some(e=>e.name===n&&e.id!==p.id)?'같은 이름의 종목이 이미 있습니다':'';if(p.err){render();document.getElementById('ename').focus();return}
    UI.stack.pop();const sub=d.sub.filter(k=>k!==d.part),alias=d.alias.split(',').map(s=>s.trim()).filter(Boolean);let id=p.id;if(id)Object.assign(ex(id),{name:n,part:d.part,eq:d.eq,type:d.type,sub,alias,fig:d.fig});else{id='c'+uid();S.exercises.unshift({id,name:n,en:'',part:d.part,sub,eq:d.eq,type:d.type,alias,fig:d.fig,rest:null,custom:true,archived:false})}
    if(p.pick){top_().sel.push(id);return ACT.addSel()}UI.q='';snack(p.id?'종목을 수정했습니다':'종목을 만들었습니다');commit()},
  exMenu(id){const e=ex(id);menu_(e.name,[['edit','종목 수정',()=>{const d={name:e.name,part:e.part,eq:e.eq,type:e.type,sub:[...e.sub],alias:e.alias.join(', '),fig:e.fig||'stand'};push({n:'exform',id,d,o:JSON.stringify(d),figM:true})}],e.archived?['box','목록에 되돌리기',()=>ACT.unarch(id)]:['box','목록에서 숨기기',()=>{e.archived=true;snack('목록에서 숨겼습니다. 지난 기록은 유지됩니다.',()=>{e.archived=false;commit()});commit()}]])},
  unarch(id){ex(id).archived=false;snack('목록에 되돌렸습니다');commit()},
  exRest(id){menuRest(ex(id).name+' 기본 휴식',exRest(id),'공통 기본값 쓰기 ('+dur(S.settings.rest)+')',v=>{S.exRest[id]=v})},
  /* 루틴 */
  newRoutine(){const d={id:uid(),name:'',items:[]};push({n:'routine',d,isNew:true,o:JSON.stringify(d)})},
  editRoutine(id){const d=clone(S.routines.find(r=>r.id===id));push({n:'routine',d,o:JSON.stringify(d)})},
  routineMenu(id){const r=S.routines.find(x=>x.id===id),x=S.routines.indexOf(r);menu_(r.name,[['edit','루틴 편집',()=>ACT.editRoutine(id)],['copy','루틴 복제',()=>{const c=clone(r);c.id=uid();c.name=(r.name+' 복사본').slice(0,40);c.items.forEach(i=>i.id=uid());S.routines.splice(x+1,0,c);snack('루틴을 복제했습니다');commit()}],
    ['trash','루틴 삭제',()=>{S.routines.splice(x,1);snack('루틴을 삭제했습니다. 지난 기록은 유지됩니다.',()=>{S.routines.splice(x,0,r);commit()});commit()},'d']])},
  rMove(p){const[id,d]=p.split(',');mv(draft().items,id,+d);render()},rDel(id){const d=draft(),old=d.items.slice();d.items=d.items.filter(i=>i.id!==id);snack('종목을 뺐습니다',()=>{d.items=old;render()});render()},
  rsAdd(id){const it=draft().items.find(i=>i.id===id),l=it.sets.length;it.sets.push({...(l?nextMain(it.sets):prefill(it.exId).sets[0]),id:uid(),...(top_().n==='record'?{done:true}:{})});render()},
  rsDel(p){const[i,s]=p.split(','),d=draft(),it=d.items.find(x=>x.id===i);cutSet(it.sets,it.sets.findIndex(x=>x.id===s));if(!it.sets.length)d.items=d.items.filter(x=>x!==it);render()},
  rRest(id){editSheet(draft().items.find(i=>i.id===id))},
  rAdd(){const d=draft(),rec=top_().n==='record';newPick('routine',ids=>ids.forEach(id=>{const g=prefill(id).sets.map(s=>{if(rec)s.done=true;else delete s.done;return s});d.items.push(rec?{id:uid(),exId:id,rest:null,note:'',sets:g}:{id:uid(),exId:id,rest:null,targetAt:0,sets:g})}))},
  rSave(){const p=top_(),d=p.d;d.name=d.name.trim();p.err=!d.name?'루틴 이름이 필요합니다':!d.items.length?'종목이 하나 이상 필요합니다':'';if(p.err){render();if(!d.name)document.getElementById('rname').focus();return}
    const old=S.routines.find(r=>r.id===d.id),now=Date.now();
    d.items.forEach(it=>{const o=old&&old.items.find(x=>x.id===it.id),e=ex(it.exId),k=x=>x.map(s=>(s.k||'')+(setErr(e,s)?(s.r||''):setTxt(e,s))).join();if(!o||k(o.sets)!==k(it.sets))it.targetAt=p.fromRec?it.targetAt:now;it.sets.forEach(s=>{delete s.done;delete s.doneAt;if(!setErr(e,s))norm(e,s)})});
    old?S.routines[S.routines.indexOf(old)]=d:S.routines.unshift(d);UI.stack.pop();if(p.isNew){UI.stack=[];UI.tab='routines'}snack('루틴을 저장했습니다');commit()},
  /* 기록 */
  month(d){const x=new Date(UI.month[0],UI.month[1]+ +d,1);UI.month=[x.getFullYear(),x.getMonth()];UI.day=null;const has_=S.workouts.some(w=>{const t=new Date(w.startAt);return t.getFullYear()===UI.month[0]&&t.getMonth()===UI.month[1]});if(!has_)UI.day=dk(x);render()},
  day(k){UI.day=k;render()},
  recEdit(){const p=top_();p.d=clone(orig(p.id));p.o=JSON.stringify(p.d);UI.errs={};render()},
  recCancel(){const p=top_(),go=()=>{delete p.d;delete p.o;UI.errs={};render()};if(JSON.stringify(p.d)!==p.o)return confirm_('수정한 내용을 버리시겠습니까?','',[['버리기','d',go],['계속 수정','s']]);go()},
  recSave(){const p=top_(),d=p.d;UI.errs={};d.items.forEach(i=>{const e=ex(i.exId);i.sets.forEach(s=>{const r=setErr(e,s);if(r)UI.errs[s.id]=r;else norm(e,s)})});if(Object.keys(UI.errs).length){render();document.querySelector('.vin.bad')?.focus();return}
    if(!d.items.length)return ACT.recDel(p.id);d.note=d.note.trim();S.workouts[S.workouts.findIndex(w=>w.id===p.id)]=d;delete p.d;delete p.o;snack('기록을 수정했습니다');commit()},
  recDel(id){const w=orig(id);confirm_('이 기록을 삭제하시겠습니까?',`${dt(w.startAt)} ${w.name} · ${totals(w).sets}세트`,[['삭제','d',()=>{const x=S.workouts.indexOf(w);S.workouts.splice(x,1);UI.stack.pop();snack('기록을 삭제했습니다',()=>{S.workouts.splice(x,0,w);commit()});commit()}],['취소','s']])},
  recMenu(id){menu_(orig(id).name,[['play','이 운동 다시 하기',()=>repeat(id)],['list','루틴으로 저장',()=>ACT.recRoutine(id)],['trash','기록 삭제',()=>ACT.recDel(id),'d']])},
  recRoutine(id){toRoutine(orig(id));top_().fromRec=true;render()},
  /* 설정 */
  unit(u){S.settings.unit=u;commit()},defRest(){menuRest('기본 휴식',S.settings.rest,null,v=>{S.settings.rest=v;UI.solo=null})},
  set(k){S.settings[k]=!S.settings[k];if(k==='pip')S.settings.pipHint=true;if(k==='sound'&&S.settings.sound)beep();commit()},
  export:exportBackup,import(){document.getElementById('file').click()},
  wipe(){confirm_('모든 기록을 삭제하시겠습니까?',`운동 ${S.workouts.length}회, 루틴 ${S.routines.length}개, 내가 만든 종목 ${S.exercises.length}개와 설정을 삭제합니다.\n백업 파일이 없으면 되돌릴 수 없습니다.`,[['백업 저장','s',exportBackup],['모두 삭제','d',()=>{killTimer();S=seed('empty');UI.stack=[];UI.tab='home';snack('모든 기록을 삭제했습니다');commit()}],['취소','t']])},
  undo(){const f=UI.snack.undo;UI.snack=null;f();render()},
  retryRec(){ENV.recFail=false;snack('기록을 불러왔습니다');render()},retrySave(){ENV.saveFail=false;if(persist())snack('저장했습니다');render()},
  /* 시스템 */
  goto:goto_,openNote:openFromNote,shade(){UI.shade=!UI.shade;UI.hud=null;render()},noteOff(){S.timer.noteOff=true;commit()},endOff(){S.ended=null;UI.hud=null;commit()},
  unlock(){UI.locked=false;render()},env(k){ENV[k]=k==='notif'?(ENV.notif==='on'?'off':'on'):!ENV[k];render()},
  send(){const i=document.getElementById('ci'),v=i.value.trim();if(!v)return;UI.chat.push([v,1]);i.value='';render();document.getElementById('ci').focus();if(UI.chat.length<8)setTimeout(()=>{UI.chat.push(['오케이 👍']);render()},1600)},
  vplay(){UI.vid.play=!UI.vid.play;if(UI.vid.play&&UI.pip==='video')UI.pip=null;render()},vfull(){UI.vid.full=!UI.vid.full;render()},
  nav(k){if(k==='back')back();else if(!UI.locked){UI.sheet=null;goto_(k)}}
};
/* ===== M. 입력 연결 ===== */
let dragMoved=false;
document.addEventListener('click',e=>{
  if(e.target.matches('[data-scrim]')){UI.sheet=null;return render()}
  const b=e.target.closest('[data-a]');if(!b||b.disabled)return;if(dragMoved){dragMoved=false;return}
  ACT[b.dataset.a](b.dataset.p,e);
});
document.addEventListener('input',e=>{
  const t=e.target,d=t.dataset;
  if(d.in){const[i,s,k]=d.in.split(','),src=(top_()&&top_().d)||S.active,it=src.items.find(x=>x.id===i),st=it&&it.sets.find(x=>x.id===s);if(!st)return;const raw=t.value.replace(',','.');const c=raw.replace(k==='w'?/[^\d.\-]/g:/[^\d\-]/g,'');if(c!==t.value)t.value=c;st[k]=c;if(k==='w')st.u=unit();if(UI.errs[s]){delete UI.errs[s];t.classList.remove('bad');t.removeAttribute('aria-invalid');t.closest('.set')?.querySelector('.err')?.remove()}if(src===S.active)persist()}
  else if(d.inote){const it=top_().d.items.find(x=>x.id===d.inote);if(it)it.note=t.value}
  else if(d.pcw!==undefined){const c=t.value.replace(',','.').replace(/[^\d.]/g,'');if(c!==t.value)t.value=c;UI.sheet.w=c;plateDraw()}
  else if(d.pb){const[k,u]=d.pb.split(','),c=t.value.replace(',','.').replace(/[^\d.]/g,'');if(c!==t.value)t.value=c;const v=N(c),ok=c===''?k==='smith':v>=0&&v<=200;t.classList.toggle('bad',!ok);if(ok){S.settings.plate[u][k]=c===''?null:v;persist()}cache.view=null;if(UI.sheet)plateDraw()}
  else if(d.df)top_().d[d.df]=t.value;
  else if(d.q!==undefined){UI.q=t.value;scr.picker=0;document.getElementById('exlist').innerHTML=exListHtml(top_());cache.view=null}
});
document.addEventListener('focusin',e=>{if(e.target.matches('.vin'))e.target.select()});
document.addEventListener('keydown',e=>{
  if(e.key==='Escape'){if(UI.sheet){UI.sheet=null;render()}else if(UI.shade){UI.shade=false;render()}else if(UI.pipMenu){UI.pipMenu=false;render()}}
  if(e.key==='Enter'&&e.target.matches('.vin')){const c=e.target.closest('.set')?.querySelector('.ck');if(c&&c.getAttribute('aria-pressed')==='false')c.click()}
  const box=document.querySelector('.sheet,.shade');if(e.key==='Tab'&&box){const f=[...box.querySelectorAll('button:not(:disabled):not([tabindex="-1"]),input,select,textarea')];if(f.length){const i=f.indexOf(document.activeElement);if(e.shiftKey&&i<=0){e.preventDefault();f[f.length-1].focus()}else if(!e.shiftKey&&i===f.length-1){e.preventDefault();f[0].focus()}}}
  if(e.target.closest&&e.target.closest('#pw')&&e.key.startsWith('Arrow')){e.preventDefault();const[x,y]=pipXY(),s=24;UI.pipPos=[x+(e.key==='ArrowRight'?s:e.key==='ArrowLeft'?-s:0),y+(e.key==='ArrowDown'?s:e.key==='ArrowUp'?-s:0)];UI.pipPos=pipXY();render()}
});
document.addEventListener('submit',e=>{e.preventDefault();if(e.target.dataset.form==='chat')ACT.send()});
/* 작은 창 이동, 알림 밀어서 지우기 */
let dg=null;
document.addEventListener('pointerdown',e=>{dragMoved=false;const p=e.target.closest('#pw'),n=e.target.closest('.ntf');if(p){const[x,y]=pipXY();dg={k:'pip',x,y,sx:e.clientX,sy:e.clientY,el:p}}else if(n)dg={k:'n',sx:e.clientX,sy:e.clientY,el:n,a:n.dataset.swipe}});
document.addEventListener('pointermove',e=>{if(!dg)return;const dx=e.clientX-dg.sx,dy=e.clientY-dg.sy;if(!dragMoved&&Math.hypot(dx,dy)<7)return;dragMoved=true;if(dg.k==='pip'){UI.pipPos=[dg.x+dx,dg.y+dy];const[x,y]=pipXY();dg.el.style.transform=`translate(${x}px,${y}px)`}else{dg.dx=dx;dg.el.style.transform=`translateX(${dx}px)`;dg.el.style.opacity=1-Math.min(.8,Math.abs(dx)/260)}});
const dgEnd=()=>{if(!dg)return;const d=dg;dg=null;if(!dragMoved)return;setTimeout(()=>dragMoved=false,40);if(d.k==='pip'){const W=document.getElementById('main').clientWidth,[x,y]=pipXY();UI.pipPos=[x+100<W/2?8:W-208,y];cache.pip=null;render()}else if(Math.abs(d.dx||0)>110)ACT[d.a]();else{d.el.style.transform='';d.el.style.opacity=''}};
document.addEventListener('pointerup',dgEnd);document.addEventListener('pointercancel',dgEnd);
document.getElementById('file').addEventListener('change',e=>{const f=e.target.files[0];e.target.value='';if(f)f.text().then(readBackup)});
document.addEventListener('visibilitychange',()=>{if(!document.hidden)tick()});

/* ===== N. 시연 도구: 서비스 화면 밖에서 기기 상황만 바꿈 ===== */
function reboot(){UI=uiInit();UI.loading=true;S=load();cache.view=null;if(S.timer&&S.timer.st==='run'&&S.timer.endAt<=Date.now()){S.timer.st='over'}render();setTimeout(()=>{UI.loading=false;render()},900)}
const TL={
  go:k=>{UI.sheet=null;goto_(k)},lock(){UI.sheet=null;UI.shade=false;UI.hud=null;UI.locked=!UI.locked;render()},reboot,
  restart(){UI=uiInit();S=load();UI.where='home';UI.locked=true;const t=S.timer;if(t){t.noteOff=true;t.pipOff=true;if(t.st==='run'&&t.endAt<=Date.now())t.st='over'}cache.view=null;commit()},
  five(){if(!live())return;const t=S.timer;if(t.st==='run')t.endAt=Date.now()+5000;t.left=5;t.span=Math.max(t.span,5);commit()},
  data(k){killTimer();S=seed(k);UI=uiInit();ENV.recFail=ENV.saveFail=false;Object.keys(scr).forEach(x=>delete scr[x]);TL.cur=k;commit()},
  env(p){const[k,v]=p.split('=');ENV[k]=v==='true'?true:v==='false'?false:isNaN(v)?v:+v;if(k==='notif')UI.off.n=0;if(k==='alarm')UI.off.a=0;if(k==='pip'&&!ENV.pip&&UI.pip==='timer')UI.pip=null;
    if(k==='saveFail'&&ENV.saveFail)persist();if(k==='recFail')cache.view=null;
    document.getElementById('device').style.setProperty('--dw',ENV.w+'px');render()}
};
function tools(){
  const g=(t,arr)=>`<h3>${t}</h3><div class="g">${arr.map(([l,a,p,on])=>`<button data-t="${a}" ${p!==undefined?`data-v="${p}"`:''} ${on===undefined?'':`aria-pressed="${on}"`}>${l}</button>`).join('')}</div>`;
  const e=(k,o)=>o.map(([l,v])=>[l,'env',k+'='+v,ENV[k]===v]);
  const h=`<h2>시연 도구</h2><p style="color:#bcc6cf;margin-top:2px">휴대폰 상황을 바꿔 확인합니다. 앱에는 포함되지 않습니다.</p>
  ${g('화면',[['Setive','go','app',UI.where==='app'&&!UI.locked],['메시지 앱','go','chat',UI.where==='chat'&&!UI.locked],['영상 앱','go','video',UI.where==='video'&&!UI.locked],['화면 잠금','lock',undefined,UI.locked],['앱 다시 열기','reboot'],['휴대폰 다시 켜기','restart']])}
  ${g('휴식 시간',[['5초 남기기','five']])}
  ${g('알림',e('notif',[['허용','on'],['아직 안 물어봄','ask'],['거부','off']]))}
  ${g('상단 실시간 표시',e('chip',[['지원',true],['안 됨',false]]))}
  ${g('정시 알림',e('alarm',[['허용',true],['거부',false]]))}
  ${g('작은 창',e('pip',[['지원',true],['안 됨',false]]))}
  ${g('휴식 종료 소리',e('ring',[['소리','sound'],['진동','vib'],['무음','mute']]))}
  ${g('작은 창 버튼',e('pipbar',[['눌러서 보기',false],['항상 보기',true]]))}
  ${g('영상 앱의 작은 창',e('vpip',[['켜짐',true],['꺼짐',false]]))}
  ${g('기록 상태',[['평소','data','base',(TL.cur||'base')==='base'],['첫 사용','data','empty',TL.cur==='empty'],['긴 이름·큰 값','data','long',TL.cur==='long']])}
  ${g('문제 상황',[['기록 불러오기 실패','env','recFail='+!ENV.recFail,ENV.recFail],['저장 공간 부족','env','saveFail='+!ENV.saveFail,ENV.saveFail]])}
  ${g('테마',e('theme',[['라이트','light'],['다크','dark']]))}
  ${g('글꼴 크기',e('fs',[['100%',1],['130%',1.3],['160%',1.6],['200%',2]]))}
  ${g('화면 폭',e('w',[['412',412],['360',360],['320',320]]))}`;
  if(cache.tools!==h){cache.tools=h;const a=document.activeElement,k=a&&a.dataset&&a.dataset.t?`[data-t="${a.dataset.t}"][data-v="${a.dataset.v}"]`:null,T_=document.getElementById('tools'),y=T_.scrollTop;T_.innerHTML=h;T_.scrollTop=y;if(k)T_.querySelector(k)?.focus({preventScroll:true})}
}
document.addEventListener('click',e=>{const b=e.target.closest('[data-t]');if(b)TL[b.dataset.t](b.dataset.v)});
document.getElementById('tgl').addEventListener('click',e=>{const on=document.getElementById('tools').classList.toggle('on');e.currentTarget.setAttribute('aria-expanded',on)});

if(matchMedia('(prefers-color-scheme:dark)').matches)ENV.theme='dark';
S=load();UI=uiInit();if(S.timer&&S.timer.st==='run'&&S.timer.endAt<=Date.now())S.timer.st='over';
render();setInterval(tick,200);addEventListener('resize',()=>{cache.pip=null;render()});
