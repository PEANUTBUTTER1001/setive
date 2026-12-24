/* 앱 화면 비교용 기준값: 고정본을 폭·글자 크기·테마별로 그려 그림(3배)과 글자 위치(px)를 저장.
   실행: node ref.mjs <저장 폴더> [장면 이름,...] */
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
const here = import.meta.dirname, out = path.resolve(process.argv[2]), only = process.argv[3]?.split(',');
fs.mkdirSync(out, { recursive: true });
const prof = fs.mkdtempSync(path.join(os.tmpdir(), 'setive-ref-')), port = 20000 + (process.pid % 30000);
const p = spawn('C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe', ['--headless=new', `--remote-debugging-port=${port}`, `--user-data-dir=${prof}`, '--no-first-run', '--force-prefers-reduced-motion', '--disable-lcd-text', '--font-render-hinting=none', 'about:blank'], { stdio: 'ignore' });
const fail = m => { console.log('실패', m); p.kill(); process.exit(1); };
process.on('uncaughtException', e => fail(e.stack));
const sleep = ms => new Promise(r => setTimeout(r, ms));
let ws;
for (let i = 0; i < 150 && !ws; i++) { try { const t = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find(x => x.type === 'page'); if (t) ws = new WebSocket(t.webSocketDebuggerUrl); } catch {} if (!ws) await sleep(200); }
await new Promise(r => ws.onopen = r);
let id = 0; const wait = {};
ws.onmessage = m => { const d = JSON.parse(m.data); if (d.id) { wait[d.id](d); delete wait[d.id]; } };
const send = (method, params = {}) => new Promise(r => { wait[++id] = r; ws.send(JSON.stringify({ id, method, params })); });
const ev = async s => { const r = await send('Runtime.evaluate', { expression: s, awaitPromise: true, returnByValue: true }); if (r.result?.exceptionDetails) fail(r.result.exceptionDetails.exception?.description); return r.result?.result?.value; };
await send('Page.enable');
await send('Emulation.setDeviceMetricsOverride', { width: 900, height: 5200, deviceScaleFactor: 3, mobile: false });
await send('Emulation.setEmulatedMedia', { features: [{ name: 'prefers-reduced-motion', value: 'reduce' }] });
/* 날짜와 예시 기록이 실행한 날에 따라 바뀌지 않게 시각을 고정 */
await send('Page.addScriptToEvaluateOnNewDocument', { source: `(()=>{const D=Date,t=new D(2026,11,24,21,0,0).getTime();window.Date=class extends D{constructor(...a){a.length?super(...a):super(t)}static now(){return t}};let s=7;Math.random=()=>(s=s*16807%2147483647)/2147483647})()` });
await send('Page.navigate', { url: pathToFileURL(path.join(here, '../baseline/setive-prototype-v1.2.html')).href });
for (let i = 0; ; i++) { if (i > 100) fail('화면이 열리지 않음'); await sleep(200); if (await ev("document.readyState==='complete'&&typeof S!=='undefined'&&!!document.getElementById('device')")) break; }
await ev("Promise.all([400,500,600,700,800].flatMap(w=>['DINish','Pretendard'].map(f=>document.fonts.load(w+' 16px '+f,'0가'))))");
await ev(fs.readFileSync(path.join(here, 'ref-page.js'), 'utf8'));
await ev("REF.init()");
const scenes = (await ev('Object.keys(REF.scenes)')).filter(s => !only || only.includes(s));
fs.writeFileSync(path.join(out, 'data.json'), JSON.stringify(await ev('REF.data()'), null, 1));
for (const s of scenes) for (const theme of ['light', 'dark']) for (const w of [320, 360, 412]) for (const fs_ of [100, 130, 200]) {
  const r = await ev(`REF.show('${s}','${theme}',${w},${fs_ / 100})`), name = `${s}-${theme}-${w}-${fs_}`;
  const c = await send('Page.captureScreenshot', { format: 'png', clip: { x: r.x, y: r.y, width: r.w, height: r.h, scale: 1 } });
  fs.writeFileSync(path.join(out, name + '.png'), Buffer.from(c.result.data, 'base64'));
  if (theme === 'light') fs.writeFileSync(path.join(out, `${s}-${w}-${fs_}.json`), JSON.stringify({ w: r.w, h: r.h, lines: r.lines }));
}
console.log('저장', scenes.join(', '));
await send('Browser.close').catch(() => {});
setTimeout(() => { p.kill(); try { fs.rmSync(prof, { recursive: true, force: true }); } catch {} process.exit(0); }, 600);
