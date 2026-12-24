import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { pathToFileURL } from 'node:url';
const here = import.meta.dirname, tmp = process.env.OUT || path.join(here, '.out'), shots = path.join(tmp, 'shots'); fs.mkdirSync(shots, { recursive: true });
const [, , mode, ...rest] = process.argv;
const port = 20000 + (process.pid % 30000);
const p = spawn('C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe', ['--headless=new', `--remote-debugging-port=${port}`, `--user-data-dir=${path.join(tmp, 'prof' + port)}`, '--no-first-run', '--autoplay-policy=no-user-gesture-required', 'about:blank'], { stdio: 'ignore' });
process.on('uncaughtException', e => { console.log('CRASH', e.message); p.kill(); process.exit(1); });
const sleep = ms => new Promise(r => setTimeout(r, ms));
let ws;
for (let i = 0; i < 150; i++) { try { const l = await (await fetch(`http://127.0.0.1:${port}/json`)).json(); const t = l.find(x => x.type === 'page'); if (t) { ws = new WebSocket(t.webSocketDebuggerUrl); break; } } catch {} await sleep(200); }
await new Promise(r => ws.onopen = r);
let id = 0; const wait = {}, errs = [];
ws.onmessage = m => { const d = JSON.parse(m.data); if (d.id) { wait[d.id](d); delete wait[d.id]; } else if (d.method === 'Runtime.exceptionThrown') errs.push(d.params.exceptionDetails.exception?.description || d.params.exceptionDetails.text); };
const send = (method, params = {}) => new Promise(r => { const i = ++id; wait[i] = r; ws.send(JSON.stringify({ id: i, method, params })); });
const ev = async s => { const r = await send('Runtime.evaluate', { expression: s, awaitPromise: true, returnByValue: true }); if (r.result.exceptionDetails) errs.push('EVAL ' + (r.result.exceptionDetails.exception?.description || '')); return r.result.result?.value; };
const size = (w, h) => send('Emulation.setDeviceMetricsOverride', { width: w, height: h, deviceScaleFactor: 1, mobile: false });
await send('Runtime.enable'); await send('Page.enable');
await size(1000, 960);
await send('Page.navigate', { url: pathToFileURL(path.join(here, '../../outputs/setive-prototype.html')).href });
let ready = false;
for (let i = 0; i < 150 && !ready; i++) { await sleep(200); const r = await send('Runtime.evaluate', { expression: "document.readyState==='complete'&&typeof TL!=='undefined'&&typeof S!=='undefined'&&!!document.getElementById('device')", returnByValue: true }); ready = r.result?.result?.value === true; }
if (!ready) { console.log('NOT READY', errs.join(' ')); p.kill(); process.exit(1); }
await ev("Promise.all([400,500,600,700,800].flatMap(w=>['DINish','Pretendard'].map(f=>document.fonts.load(w+' 16px '+f,'0가'))))"); await sleep(300);
if (mode === 'test') console.log((await ev(fs.readFileSync(path.join(here, 'test.js'), 'utf8')) || []).join('\n'));
else {
  const list = JSON.parse(fs.readFileSync(path.join(here, rest[0]), 'utf8'));
  for (const s of list) {
    if (s.size) await size(...s.size);
    const v = s.js ? await ev(s.js) : null; await sleep(s.wait || 350);
    if (v !== undefined && v !== null) console.log(s.name + ': ' + JSON.stringify(v));
    if (!s.noshot) { const b = await ev(`(()=>{const r=document.getElementById('${s.el || 'device'}').getBoundingClientRect();return[r.x,r.y,r.width,r.height]})()`);
      const r = await send('Page.captureScreenshot', { format: 'png', clip: { x: b[0], y: b[1], width: b[2], height: b[3], scale: s.scale || 1 } }); fs.writeFileSync(path.join(shots, s.name + '.png'), Buffer.from(r.result.data, 'base64')); }
  }
}
console.log('errors:', errs.length ? errs.join('\n') : 'none');
await send('Browser.close').catch(() => {}); setTimeout(() => { p.kill(); process.exit(0); }, 500);
