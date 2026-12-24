/* ===== C-4. 원판 계산 (Compose: 순수 Kotlin 함수 + 설정). 한쪽에 끼울 원판을 적은 장수로 맞춤 ===== */
const PLATES={kg:[25,20,15,10,5,2.5,1.25,.5],lb:[45,35,25,10,5,2.5,1.25]};
const plateSet=()=>({kg:{bar:20,smith:null,own:[25,20,15,10,5,2.5,1.25]},lb:{bar:45,smith:null,own:[45,35,25,10,5,2.5]}});
const plateOk=p=>!!p&&['kg','lb'].every(u=>p[u]&&typeof p[u].bar==='number'&&p[u].bar>=0&&(p[u].smith===null||typeof p[u].smith==='number')&&Array.isArray(p[u].own)&&p[u].own.every(x=>PLATES[u].includes(x)));
const canPlate=e=>e.type==='w'&&['바벨','스미스'].includes(e.eq);
function plateCalc(T,bar,own){
  const side=(T-bar)/2,r=v=>Math.round(v*100)/100;if(side<0)return{low:true,total:bar,per:[],diff:r(bar-T)};
  const L=[...own].sort((a,b)=>b-a),q=4;if(!L.length)return{total:bar,per:[],diff:r(bar-T)};
  /* 아주 무거운 중량은 가장 큰 원판을 먼저 덜어 계산량을 줄임 */
  const base=Math.max(0,Math.floor(side/L[0])-8),rest=(side-base*L[0])*q,K=L.map(p=>Math.round(p*q)),lim=Math.ceil(rest)+K[0],best=Array(lim+1).fill(Infinity),from=Array(lim+1).fill(-1);best[0]=0;
  for(let x=1;x<=lim;x++)K.forEach((k,i)=>{if(x>=k&&best[x-k]+1<best[x]){best[x]=best[x-k]+1;from[x]=i}});
  let hit=0;for(let x=1;x<=lim;x++)if(best[x]<Infinity&&Math.abs(x-rest)<Math.abs(hit-rest)-1e-9)hit=x;
  const n=L.map(()=>0);n[0]=base;for(let x=hit;x>0;x-=K[from[x]])n[from[x]]++;
  const total=r(bar+2*(base*L[0]+hit/q));return{total,per:L.map((p,i)=>[p,n[i]]).filter(x=>x[1]),diff:r(total-T)}}
const barOf=e=>S.settings.plate[unit()][e.eq==='스미스'?'smith':'bar'];

/* 그림: 봉 한쪽 끝. 원판 높이는 무게 순 */
const plateArt=(per,u)=>{const P=PLATES[u];return`<div class="pa1" aria-hidden="true"><i class="bar1"></i><i class="col1"></i>${per.flatMap(([p,n])=>Array(Math.min(n,12)).fill(`<i class="pl1" style="height:${Math.round(100-P.indexOf(p)*9.5)}%"></i>`)).join('')}<i class="end1"></i></div>`};
function plateRes(){
  const s=UI.sheet,e=s.e,u=unit(),bar=barOf(e),t=N(s.w);
  if(bar===null)return'<p class="muted pc0">봉 무게를 입력하면 원판을 계산합니다.</p>';
  if(!(t>0))return'<p class="muted pc0">중량을 입력하면 원판을 계산합니다.</p>';
  const c=plateCalc(t,bar,S.settings.plate[u].own),side=c.per.reduce((a,[p,n])=>a+p*n,0);
  const msg=c.low?`봉 무게 ${f1(bar)}${u}보다 가볍습니다. 봉만 들어도 ${f1(bar)}${u}입니다.`:c.diff?`정확히 맞출 수 없습니다. 가장 가까운 중량은 ${f1(c.total)}${u}이며 목표보다 ${f1(Math.abs(c.diff))}${u} ${c.diff>0?'무겁습니다':'가볍습니다'}.`:'';
  return`${plateArt(c.per,u)}<h3>한쪽에 끼울 원판</h3>${c.per.length?`<ul class="pcl">${c.per.map(([p,n])=>`<li>${C('w',f1(p)+u)} <b class="num">× ${n}</b></li>`).join('')}</ul>`:'<p>원판 없이 봉만 사용합니다.</p>'}
  <p class="muted pcs">봉 ${f1(bar)}${u} + 양쪽 ${f1(side*2)}${u} = ${f1(c.total)}${u}</p>${msg?`<p class="pcm">${ic('info')}${msg}</p>`:''}`}
function plateBtn(){const s=UI.sheet,bar=barOf(s.e),t=N(s.w);if(bar===null||!(t>0))return btn('닫기','sClose',undefined,'s');const c=plateCalc(t,bar,S.settings.plate[unit()].own);return c.total>0&&f1(c.total)!==wv(s.st)?btn(`${f1(c.total)}${unit()}로 적용`.replace('kg로','kg으로'),'plateSet',c.total):btn('확인','sClose')}
const plateSheet=s=>{const u=unit(),st=u==='kg'?2.5:5;return`<h2 tabindex="-1" id="sht">원판 계산</h2><p class="muted">${esc(s.e.name)} ${s.name}</p>${s.e.eq==='스미스'?`<label class="fld"><span>스미스 봉 무게 <small class="muted">기구에 적힌 무게</small></span><span class="un"><input class="in num" id="pbs" data-pb="smith,${u}" inputmode="decimal" maxlength="5" value="${S.settings.plate[u].smith??''}">${u}</span></label>`:''}
  <div class="pcw">${btn('−'+st,'plateStep',-st,'t cw',`aria-label="${st}${u} 줄이기"`)}<label class="un"><span class="sr">목표 중량</span><input class="in num" id="pcw" data-pcw inputmode="decimal" maxlength="7" placeholder="–" value="${esc(s.w)}">${u}</label>${btn('+'+st,'plateStep',st,'t cw',`aria-label="${st}${u} 늘리기"`)}</div><div id="pcres" aria-live="polite">${plateRes()}</div><div class="acts"><div id="pcbtn">${plateBtn()}</div>${btn('봉과 원판 설정','plates',undefined,'t')}</div>`};
/* 설정 화면: 봉 무게와 보유 원판. 고치는 즉시 저장 */
function vPlates(p){
  const u=p.u||unit(),P=S.settings.plate[u],f=(k,l,sub)=>`<label class="fld"><span>${l} <small class="muted">${sub}</small></span><span class="un"><input class="in num" id="pb-${k}" data-pb="${k},${u}" inputmode="decimal" maxlength="5" placeholder="–" value="${P[k]??''}">${u}</span></label>`;
  return`${bar('봉과 원판')}<div class="scroll" data-sk="plates"><div class="seg w" role="group" aria-label="단위">${['kg','lb'].map(k=>`<button aria-pressed="${k===u}" ${A('plateU',k)}>${k}</button>`).join('')}</div>
  ${f('bar','바벨 봉 무게','')}${f('smith','스미스 봉 무게','기구마다 다릅니다')}
  <h2 class="h2">가지고 있는 원판</h2><div class="wrapc" role="group" aria-label="가지고 있는 원판">${PLATES[u].map(x=>`<button class="fc" aria-pressed="${P.own.includes(x)}" ${A('plateOwn',u+','+x)}>${x}${u}</button>`).join('')}</div>
  <p class="muted" style="font-size:.875rem;margin-top:.75rem">같은 원판을 양쪽에 한 장씩 쓸 수 있다고 보고 계산합니다.</p></div>`}
