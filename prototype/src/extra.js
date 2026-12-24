/* ===== I-3. 신기록·늘어난 점·종목 그래프·기본 루틴 (Compose: Composable 단위) ===== */
/* 완료 요약과 기록 상세 위쪽 */
function vPrs(w){
  const P=prsOf(w),G=gains(w,P),by=[...new Set(P.map(p=>p.e))];
  return(P.length?`<h2 class="h2">신기록</h2><ul class="rows">${by.map(e=>`<li class="pr"><span class="cup">${ic('cup')}</span><span class="x"><b>${esc(e.name)}</b>${P.filter(p=>p.e===e).map(p=>`<small>${pName(e,p.m)} ${pTxt(e,p.m,p.s,1)}</small>`).join('')}</span></li>`).join('')}</ul>`:'')
  +(G.length?`<h2 class="h2">지난번보다 늘어난 점</h2><ul class="rows">${G.map(g=>`<li class="pr"><span class="cup up">${ic('up')}</span><span class="x"><b>${gainTxt(g)}</b><small>${gTxt(g.e,g.m,g.a)} → ${C(GC[g.m],gTxt(g.e,g.m,g.b))}</small></span></li>`).join('')}</ul>`:'')}
/* 운동일별 선 그래프. 누른 곳에서 가장 가까운 점을 고르고, 양옆 버튼으로 하루씩 이동 */
function vGraph(p,e){
  const any=S.workouts.some(w=>mainsOf(w,e.id).length);if(ENV.recFail||!any)return'';
  const M=GM[e.type],m=M.includes(p.gm)?p.gm:M[0],rg=p.gr||'3m',D=gSeries(e.id,m,rg),n=D.length,i=Math.min(p.gi??n-1,n-1),c=GC[m];
  const sg=(label,cur,arr,a)=>`<span class="seg sm" role="group" aria-label="${label}">${arr.map(([k,l])=>`<button aria-pressed="${k===cur}" ${A(a,k)}>${l}</button>`).join('')}</span>`;
  const head=`<h2 class="h2">${M.length>1?'변화':pName(e,m)}${sg('기간',rg,[['3m','3개월'],['all','전체']],'gRange')}</h2>${M.length>1?`<div class="gm">${sg('그래프 기준',m,M.map(k=>[k,pName(e,k)]),'gMet')}</div>`:''}`;
  if(!n)return head+'<p class="muted">최근 3개월에는 기록이 없습니다.</p>';
  const read=`<div class="grd">${n>1?ib('back','이전 기록','gMove',i-1,i?'':'disabled'):''}<p aria-live="polite"><b class="num c${c}">${gTxt(e,m,D[i])}</b><small>${dt(D[i].at)}</small></p>${n>1?ib('right','다음 기록','gMove',i+1,i<n-1?'':'disabled'):''}</div>`;
  if(n===1)return head+read;
  const V=D.map(d=>d.v),hi=Math.max(...V),lo=Math.min(...V),t0=D[0].at,t1=D[n-1].at,X=D.map(d=>Math.round((3+94*(d.at-t0)/(t1-t0))*10)/10),Y=V.map(v=>hi===lo?50:Math.round((88-76*(v-lo)/(hi-lo))*10)/10),yl=v=>gTxt({type:'w'},m==='s'?'r':m,{v});
  return`${head}${read}<div class="gc gc${c}"><div class="gy" aria-hidden="true">${hi===lo?`<span style="top:50%">${yl(hi)}</span>`:`<span style="top:12%">${yl(hi)}</span><span style="top:88%">${yl(lo)}</span>`}</div>
  <button class="gt" data-a="gTap" data-x="${X.join()}" tabindex="-1" aria-hidden="true"><svg viewBox="0 0 100 100" preserveAspectRatio="none">${hi===lo?'<path class="gl" d="M0 50H100"/>':'<path class="gl" d="M0 12H100M0 88H100"/>'}<path class="gv" d="M${X[i]} 0V100"/><path class="gp" d="M${X.map((x,k)=>x+' '+Y[k]).join('L')}"/></svg>${n<=40?X.map((x,k)=>k===i?'':`<i style="left:${x}%;top:${Y[k]}%"></i>`).join(''):''}<i class="on" style="left:${X[i]}%;top:${Y[i]}%"></i></button>
  <div class="gx" aria-hidden="true"><span>${md(t0)}</span><span>${md(t1)}</span></div></div>`}
/* 기본 루틴 */
const starterRows=()=>`<ul class="rows">${STARTERS.map(g=>`<li><button class="opt" ${A('starter',g.id)}><span class="tb">${bodyMap(partLoad(g.days.flatMap(d=>d[1]).map(([x,c])=>({exId:exByName(x),sets:Array(c).fill({})}))))}</span><span class="x"><b>${g.name}</b><small>${g.sub}</small></span>${ic('right')}</button></li>`).join('')}</ul>`;
function vStarter(p){
  const g=STARTERS.find(x=>x.id===p.id);
  return`${bar(g.name)}<div class="scroll" data-sk="starter"><p class="muted">${g.sub}<br>세트와 횟수는 예시이며 추가한 뒤 바꿀 수 있습니다. 중량은 직접 입력합니다.</p>${g.days.map(([n,it])=>`<h2 class="h2">${n}<small class="muted">${it.length}종목 · ${it.reduce((a,x)=>a+x[1],0)}세트</small></h2><ul class="rows">${it.map(([x,c,v])=>{const e=ex(exByName(x));return`<li class="rt"><button class="x wf" ${A('exercise',e.id)}><span class="tf">${thumb(e)}</span><span><b>${esc(x)}</b><small>${c}세트 × ${C(e.type==='t'?'t':'r',e.type==='t'?dur(v):v+'회')}</small></span></button>${ic('right')}</li>`}).join('')}</ul>`).join('')}</div><div class="foot">${btn('내 루틴에 추가','starterAdd',g.id)}</div>`}
