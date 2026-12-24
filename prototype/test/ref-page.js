/* ref.mjs가 프로토타입 안에서 실행. 장면 = 비교할 화면 하나 */
globalThis.REF = (() => {
  const $ = q => document.querySelector(q), sec = (id, h) => `<section data-ref="${id}" style="padding:.5rem 0">${h}</section>`;
  const exN = n => CATALOG.find(e => e.name === n), F = ['바벨 벤치프레스', '덤벨 플라이', '랫풀다운', '바벨 스쿼트', '케이블 크로스오버', '러닝머신'];
  /* 공통 부품을 네 화면에 모은 견본. 앱의 PartsSample.kt와 같은 순서 */
  const parts = () => `${bar('종목 추가', ib('plus', '추가', 'x'))}<div class="scroll">
  ${sec('buttons', `<div class="wrapc" style="align-items:flex-start">${btn('저장', 'x')}${btn('취소', 'x', undefined, 's')}${btn('삭제', 'x', undefined, 'd')}${btn('기록 삭제', 'x', undefined, 'do')}${btn('나중에', 'x', undefined, 't')}${btn('버리기', 'x', undefined, 't dx')}${btn('저장', 'x', undefined, 's sm')}${btn('삭제', 'x', undefined, 'do sm')}${btn('복원', 'x', undefined, 'p sm', 'disabled')}</div>${btn(ic('play', 'f') + '루틴 시작', 'x', undefined, 'p w')}`)}
  ${sec('icons', `<div class="wrapc">${Object.keys(IC).filter(k => !['lock', 'msg', 'vid', 'file', 'bat', 'wifi', 'sq', 'ci'].includes(k)).map(k => ic(k)).join('')}</div>`)}
  ${sec('fields', `<label class="fld"><span>종목 이름</span><input class="in" placeholder="예: 랜드마인 프레스"></label><label class="fld"><span>루틴 이름</span><input class="in bad" value="가슴·삼두"></label><p class="err" style="margin-top:.375rem">${ic('alert')}같은 이름의 종목이 이미 있습니다</p><div class="qr" style="margin-top:.5rem"><input class="in" type="search" value="벤치" placeholder="종목 이름, 영문, 줄임말">${ib('x', '검색어 지우기', 'x')}</div>`)}
  </div>`;
  const lists = () => `<div class="scroll">
  ${sec('choices', `${chips([['a', '전체'], ['b', '가슴'], ['c', '등'], ['d', '하체']], 'b', 'x')}${seg('테마', 'light', [['sys', '시스템'], ['light', '라이트', ic('sun', 'sun')], ['dark', '다크', ic('moon', 'moon')]], 'x')}<div class="seg w"><button aria-pressed="true">본 세트</button><button aria-pressed="false">워밍업</button><button aria-pressed="false" disabled>드롭 세트</button></div><div class="wrapc" style="align-items:center;margin-top:.5rem">${sw(true, '켜짐', 'x')}${sw(false, '꺼짐', 'x')}${sw(false, '사용 불가', 'x').replace('<button', '<button disabled')}<span aria-checked="true"><i class="rd" style="display:block"></i></span><i class="rd"></i></div>`)}
  ${sec('notices', `<div class="notice"><button class="np"><b>알림이 꺼져 있습니다</b>다른 앱에서 남은 시간을 볼 수 없습니다.</button>${btn('허용', 'x', undefined, 't')}${ib('x', '안내 닫기', 'x')}</div><div style="height:.5rem"></div><div class="notice bad"><p><b>기록을 불러오지 못했습니다</b>다른 기능은 그대로 쓸 수 있습니다.</p>${btn('다시 시도', 'x', undefined, 't')}</div><div class="empty"><b>아직 루틴이 없습니다</b><p class="muted">자주 하는 종목을 묶어 한 번에 시작합니다.</p>${btn('루틴 만들기', 'x')}</div>`)}
  ${sec('rows', `${hgo('최근 운동', 'x', undefined, '전체')}<ul class="rows"><li><button class="opt"><span class="x"><b>내 종목</b></span><span class="muted">3개</span>${ic('right')}</button></li><li class="opt"><span class="x"><b>자동 휴식</b><small>세트를 완료하면 휴식을 시작합니다.</small></span>${sw(true, '자동 휴식', 'x')}</li></ul><h2 class="h2">부위<small>최대 3개</small></h2>${presets('pick', 90)}`)}
  </div>`;
  const bars = () => `<div class="scroll">
  ${sec('bars', `${setBars(exN(F[0]), [{ w: '40', r: '10', u: 'kg', k: 'u' }, { w: '60', r: '10', u: 'kg' }, { w: '70', r: '8', u: 'kg' }, { w: '80', r: '5', u: 'kg' }].map((s, i) => ({ id: 's' + i, done: true, ...s })), [{ w: '60', r: '8', u: 'kg' }, { w: '65', r: '8', u: 'kg' }].map((s, i) => ({ id: 'p' + i, done: true, ...s })))}`)}
  </div>`;
  const pictures = () => `<div class="scroll">
  ${sec('figures', `<div class="demo">${figure(exN(F[0]), true)}${bodyMap(partLoad([{ exId: exN(F[0]).id, sets: [1] }]))}</div><div class="wrapc" style="margin-top:.5rem">${F.map(n => `<span class="tf">${thumb(exN(n))}</span>`).join('')}</div><div class="tls eq">${Object.keys(EQI).map((k, i) => `<button class="tl" aria-pressed="${i === 1}"><span>${eqIcon(k)}</span><b>${k}</b></button>`).join('')}</div><div class="tls">${PARTS.slice(0, 4).map((k, i) => `<button class="tl" aria-pressed="${i === 0}"><span>${partMan(k)}</span><b>${k}</b></button>`).join('')}</div>`)}
  </div>`;
  const scenes = {
    home: () => vApp(),
    parts, lists, bars, pictures,
    confirm: () => { UI.sheet = { k: 'confirm', title: '이 기록을 삭제하시겠습니까?', body: '12월 24일 가슴·삼두 · 12세트', acts: [['삭제', 'd'], ['취소', 's']] }; return vApp(); },
    menu: () => { UI.sheet = { k: 'menu', title: '바벨 벤치프레스', items: [['timer', '휴식 시간'], ['edit', '메모'], ['up', '위로 이동', , , true], ['trash', '종목 삭제', , 'd']] }; return vApp(); },
    snack: () => { UI.snack = { msg: '기록을 삭제했습니다', undo: 1 }; return vApp(); },
  };
  /* 글자 상자 위에서 글자 밑줄까지의 거리. 브라우저가 반올림한 값을 직접 잼 */
  const asc_ = {}, ascent = cs => asc_[cs.fontFamily + cs.fontSize] ??= (() => {
    const d = document.createElement('div'); d.style.cssText = `position:absolute;top:0;left:0;line-height:3;font-family:${cs.fontFamily};font-size:${cs.fontSize}`;
    d.innerHTML = '0<i style="display:inline-block;width:0;height:0"></i>'; document.body.append(d);
    const g = document.createRange(); g.selectNodeContents(d.firstChild);
    const v = d.lastChild.getBoundingClientRect().bottom - g.getClientRects()[0].top; d.remove(); return v;
  })();
  /* 화면에 보이는 글자를 줄 단위로. b는 글자 밑줄 높이 */
  function lines(root) {
    const R = root.getBoundingClientRect(), W = document.createTreeWalker(root, NodeFilter.SHOW_TEXT), out = [], rg = document.createRange();
    for (let n; n = W.nextNode();) {
      const e = n.parentElement; if (!n.data.trim() || e.closest('.sr,style,script')) continue;
      let box = e; while (getComputedStyle(box).display === 'inline') box = box.parentElement;
      const cs = getComputedStyle(e), asc = ascent(cs), ls = parseFloat(cs.letterSpacing) || 0, col = cs.color.match(/[\d.]+/g).slice(0, 3).map(v => (+v).toString(16).padStart(2, '0')).join('');
      for (let i = 0; i < n.data.length; i++) {
        rg.setStart(n, i); rg.setEnd(n, i + 1); const q = rg.getClientRects()[0]; if (!q || !q.width) continue;
        const b = q.top - R.top + asc, x = q.left - R.left, r = q.right - R.left - ls, L = out.at(-1);
        if (L && L.box === box && Math.abs(L.b - b) < 3) { L.t += n.data[i]; L.r = Math.max(L.r, r); L.x = Math.min(L.x, x); if (n.data[i].trim() && L.c.at(-1) !== col) L.c.push(col); } else out.push({ box, t: n.data[i], x, r, b, c: n.data[i].trim() ? [col] : [] });
      }
    }
    root.querySelectorAll('input').forEach(i => { const v = i.value || i.placeholder, r = i.getBoundingClientRect(), c = getComputedStyle(i); out.push({ t: v, x: r.left - R.left + parseFloat(c.paddingLeft) + 1.5, input: 1, b: null }); });
    const f = v => v == null ? null : Math.round(v * 100) / 100;
    return out.filter(l => l.t.trim()).map(l => { const t = l.t.replace(/\s+$/, ''); return { t: t.trim(), x: f(l.x), r: f(l.r), b: f(l.b), c: l.c, ...(l.input ? { input: 1 } : {}) }; });
  }
  return {
    scenes,
    init() { document.head.insertAdjacentHTML('beforeend', '<style>.device{height:auto!important;border-radius:0!important}.screen{position:relative!important;inset:auto!important}.main{min-height:640px}.sbar,.nbar,.tools{display:none!important}.scroll{overflow:visible!important}*::-webkit-scrollbar{display:none}*{animation:none!important;transition:none!important}</style>'); },
    show(k, theme, w, fs) {
      S = seed('base'); UI = uiInit(); ENV.theme = theme; ENV.fs = fs; ENV.w = w; S.settings.theme = 'sys';
      render();
      const D = document.getElementById('device'), M = document.getElementById('main'); D.dataset.theme = theme; D.style.setProperty('--dw', w + 'px');
      const v = document.getElementById('view'); v.innerHTML = scenes[k]();
      document.querySelectorAll('.ref-sheet').forEach(e => e.remove());
      let root = M;
      if (UI.sheet) { v.innerHTML = ''; M.insertAdjacentHTML('beforeend', `<div class="ref-sheet" style="position:absolute;inset:0">${vSheet()}</div>`); }
      if (k === 'snack') { v.innerHTML = '<div style="flex:1"></div>' + v.innerHTML.slice(v.innerHTML.indexOf('<div class="btm">')); }
      scrollTo(0, 0); const r = root.getBoundingClientRect();
      return { x: r.x, y: r.y, w: r.width, h: r.height, lines: lines(root) };
    },
    /* 견본 화면에 넣을 값과, 계산이 같은지 확인할 그림 자료 */
    data() {
      this.show('home', 'light', 412, 1);
      const rs = byOld(), nx = rs.find(x => x.r.items.length), q = s => document.querySelector(s), T = e => e ? e.textContent : '';
      const bars = w => w.items.map(i => { const e = ex(i.exId), Z = i.sets.filter(s => s.k !== 'u'), m = Math.max(...Z.map(s => mag(e, s) || 0), 1); return Z.map(s => Math.max(12, Math.round(mag(e, s) / m * 100))); }).filter(a => a.length);
      const load = r => partLoad(r.items);
      return {
        date: dt(Date.now()), week: [...document.querySelectorAll('.wk7 .ds>span')].map(e => ({ d: e.lastChild.data, on: e.classList.contains('on'), today: e.classList.contains('td') })), weekCount: T(q('.wk7 .wt b')), weekTime: T(q('.wk7 .wt small')),
        next: { name: nx.r.name, ago: nx.l ? ago(nx.l.startAt) : '아직 하지 않음', sub: `${nx.r.items.length}종목 · ${setsN(nx.r)}세트`, load: load(nx.r) },
        others: rs.filter(x => x !== nx).map(({ r, l }) => ({ name: r.name, sub: `${l ? ago(l.startAt) + ' · ' : ''}${r.items.length}종목 · ${setsN(r)}세트`, load: load(r) })),
        recent: S.workouts.slice(0, 4).map(w => ({ name: w.name, date: dt(w.startAt), time: elK(w.endAt - w.startAt), sets: totals(w).sets + '세트', bars: bars(w) })),
        colors: Object.fromEntries(['light', 'dark'].map(t => { const d = document.getElementById('device'); d.dataset.theme = t; const g = (e) => Object.fromEntries([...document.styleSheets].flatMap(s => [...s.cssRules]).filter(r => r.selectorText === '.device').flatMap(r => [...r.style]).filter(k => k.startsWith('--') && !['--shadow', '--dw'].includes(k)).map(k => [k.slice(2), getComputedStyle(e).getPropertyValue(k).trim()])); const o = { base: g(d) }; d.insertAdjacentHTML('beforeend', '<div class="hero" id="_h"></div>'); o.hero = g(document.getElementById('_h')); o.heroBg = getComputedStyle(document.getElementById('_h')).backgroundColor; document.getElementById('_h').remove(); return [t, o]; })),
        icons: IC,
        figures: CATALOG.map(e => { const f = b => { const t = figure(e, b); return t; }; return { name: e.name, key: FMAP[e.name] || 'stand', part: e.part, sub: e.sub, eq: e.eq, type: e.type, small: f(false), big: this.moving(e) }; }),
      };
    },
    moving(e) { const m = window.matchMedia; window.matchMedia = () => ({ matches: false }); const r = figure(e, true); window.matchMedia = m; return r; },
  };
})(); 0
