import sys,re,base64
import os
os.chdir(os.path.dirname(os.path.abspath(__file__)))
out=sys.argv[1] if len(sys.argv)>1 else '../../outputs/setive-prototype.html'
r=lambda n:open(n,encoding='utf-8').read()
# 글꼴 내장. 사용권 전문은 스타일 주석으로 함께 넣음
W={'Regular':400,'Medium':500,'SemiBold':600,'Bold':700,'Heavy':800,'ExtraBold':800}
def face(fam,d,pat,names):
    b=lambda n:base64.b64encode(open(f'../fonts/{d}/{pat.format(n)}','rb').read()).decode()
    return '/*\n'+r(f'../fonts/{d}/OFL.txt').replace('*/','')+'\n*/\n'+''.join(f'@font-face{{font-family:"{fam}";font-weight:{W[n]};font-display:block;src:url(data:font/woff2;base64,{b(n)}) format("woff2")}}\n' for n in names)
fonts=face('DINish','dinish','DINish-{}.woff2',['Regular','Medium','SemiBold','Bold','Heavy'])+face('Pretendard','pretendard','Pretendard-{}.subset.woff2',['Regular','Medium','SemiBold','Bold','ExtraBold'])
h=f'''<!DOCTYPE html>
<html lang="ko">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<title>Setive</title>
<style>
{fonts}{r('style.css')}</style>
</head>
<body>
<div class="stage">
  <main class="device" id="device" data-theme="light" aria-label="Setive">
    <div class="screen">
      <button class="sbar" id="sbar" data-a="shade" aria-label="상태 표시줄, 알림 열기"></button>
      <div class="main" id="main" style="position:static"><div class="main" id="view"></div></div>
      <nav class="nbar" id="nbar" aria-label="휴대폰 버튼"><button data-a="nav" data-p="recents" aria-label="최근 앱"><svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="M7 5v14M12 5v14M17 5v14"/></svg></button><button data-a="nav" data-p="home" aria-label="홈 화면"><svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6h12v12H6z"/></svg></button><button data-a="nav" data-p="back" aria-label="뒤로 가기"><svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="M15 5l-7 7 7 7"/></svg></button></nav>
      <div id="pip"></div><div id="hud"></div><div id="sheet"></div><div id="shade"></div>
    </div>
    <div class="sr" id="live" aria-live="polite"></div>
    <input type="file" id="file" accept=".json,application/json" hidden>
  </main>
  <aside class="tools" id="tools" aria-label="시연 도구"></aside>
  <button class="tgl" id="tgl" aria-expanded="false" aria-controls="tools">시연 도구 (앱에 포함되지 않음)</button>
</div>
<script>
'use strict';
{r('data.js')}
{r('fig.js')}
{r('core.js')}
{r('sets.js')}
{r('plates.js')}
{r('view.js')}
{r('stats.js')}
{r('extra.js')}
{r('act.js')}</script>
</body>
</html>
'''
open(out,'w',encoding='utf-8',newline='\n').write(h);print(len(h))
