/* ===== A-2. 동작 그림 (Compose: Canvas + rememberInfiniteTransition). 관절 좌표로 그리고 두 자세 사이를 움직임 =====
   자세 = 엉덩이 어깨 손 발 [팔꿈치] [무릎], v:'F' 정면(좌우 대칭, x는 중심에서 거리) */
const BENCH=[['r',22,67,50,5],['l',30,72,30,92],['l',64,72,64,92]],SEAT=[['r',26,76,24,5],['l',38,81,38,92]],BACK=[['l',29,40,31,74,5]];
const LIE='62,62 34,60',SIT='38,70 36,40',STD='48,52 49,22';
const FIG={
 lcross:{v:'F',a:'5,54 10,24 34,46 8,91',b:'5,54 10,24 4,24 8,91 19,36',an:[90,88]},
 pover:{a:LIE+' 34,30 82,91',b:LIE+' 9,44 82,91',p:BENCH},
 ipush:{a:'50,62 30,42 47,65 78,91',b:'56,68 38,50 47,65 78,91 30,64',f:-1,toe:1,p:[['r',38,67,20,5],['l',42,72,42,92],['l',54,72,54,92]]},
 rack:{a:STD+' 52,52 48,91',b:'38,58 57,36 57,60 47,91',st:'b',p:[['l',66,64,66,92],['l',58,66,74,66,3]]},
 super:{a:'52,87 26,86 -2,88 92,88',b:'52,87 27,79 0,68 91,78',f:-1},
 blunge:{a:'46,53 46,23 43,25 62,91 38,35',b:'44,69 44,39 41,41 64,91 36,51',f2a:'28,90 38,72',f2b:'24,89 44,88',toe2:1,at:'sh'},
 bcalf:{a:STD+' 46,23 48,92 42,34',b:'48,46 49,16 46,17 48,85 42,28',m:'sh',p:[['r',42,94,22,5]],toe:'54,93',fl:99,at:'sh'},
 dsq:{a:STD+' 50,52 48,91',b:'34,70 49,44 49,74 48,91'},
 step:{a:'42,54 44,24 45,54 62,79',b:'61,40 62,10 63,40 62,79',f2a:'40,91',f2b:'57,79',p:[['r',50,81,28,11]]},
 wall:{a:'38,69 35,39 48,64 60,91',b:'38,70 35,40 48,65 60,91',p:[['l',28,16,28,92,4]]},
 gm:{a:STD+' 46,23 48,91 42,34',b:'34,53 58,36 55,37 46,91 52,48',at:'sh'},
 vup:{a:'54,86 25,87 -3,87 94,86',b:'54,87 40,61 66,50 78,56'},
 chop:{a:STD+' 72,14 48,91',b:'46,54 50,25 66,50 48,91',an:[94,4]},
 snatch:{a:'33,55 57,39 40,62 46,91',b:STD+' 50,-8 48,91'},
 jack:{v:'F',a:'5,54 10,24 13,54 7,91 12,39',b:'5,52 10,22 14,-7 24,89 24,8'},
 stand:{a:STD+' 50,52 48,91',b:STD+' 50,52 48,91'},
 bench:{a:LIE+' 38,49 82,91 43,71',b:LIE+' 36,30 82,91 36,45',p:BENCH},
 incline:{a:'56,70 37,47 46,38 78,91 44,56',b:'56,70 37,47 44,18 78,91 41,32',p:[['l',29,43,52,74,5],['r',50,75,16,5],['l',58,80,58,92],['l',36,56,36,92]]},
 decline:{a:'60,56 33,68 39,55 86,76 42,76',b:'60,56 33,68 35,38 86,76 34,53',p:[['l',24,77,66,60,5],['l',34,76,34,92],['l',60,66,60,92],['c',82,82,3]]},
 flyE:{v:'F',a:'0,86 10,62 36,54 -',b:'0,86 10,62 5,33 - 15,47',p:[['r',34,72,32,6],['l',50,78,50,92]],nl:1,hd:'50,58'},
 pec:{v:'F',a:'5,72 10,42 34,30 9,92 32,46 13,76',b:'5,72 10,42 6,31 9,92 9,47 13,76',p:[['r',36,74,28,5],['l',50,79,50,92]]},
 rpec:{v:'F',a:'5,72 10,42 5,44 9,92 13,52 13,76',b:'5,72 10,42 38,42 9,92 24,45 13,76',p:[['r',36,74,28,5],['l',50,79,50,92]]},
 cross:{v:'F',a:'5,54 10,24 35,18 8,91',b:'5,54 10,24 4,46 8,91 16,39',an:[88,4]},
 press:{a:SIT+' 47,46 60,91 34,56',b:SIT+' 66,42 60,91',p:[...SEAT,...BACK]},
 push:{a:'54,71 26,61 27,91 91,87',b:'55,83 27,79 27,91 91,87 42,77',f:-1,toe:1},
 dips:{a:'46,51 48,22 50,51 32,82',b:'44,66 52,38 50,51 28,94 38,43',k:1,p:[['l',42,54,62,54,3],['l',58,55,58,96]],fl:96},
 bdips:{a:'42,56 36,28 28,58 76,91',b:'40,76 34,49 28,58 72,91 20,46',e:-1,p:[['r',12,60,24,5],['l',18,65,18,92],['l',30,65,30,92]]},
 pull:{a:'46,67 48,38 50,9 32,90',b:'42,48 45,19 50,9 28,72 56,24',p:[['c',50,8,2.6],['l',50,0,50,6]],nf:1},
 lat:{a:SIT+' 46,12 60,91',b:'37,70 34,41 46,42 60,91 40,56',p:[...SEAT,['r',46,62,12,4]],an:[48,0]},
 hrow:{a:SIT+' 60,22 60,91',b:SIT+' 46,43 60,91 33,54',p:[...SEAT,['r',46,62,12,4]],an:[84,4]},
 srow:{a:'32,74 37,45 64,55 70,78',b:'32,74 30,44 42,58 70,78 24,57',p:[['r',20,80,28,5],['l',34,85,34,92],['l',73,68,73,88,4]],an:[94,55]},
 brow:{a:'36,52 60,34 60,64 44,91',b:'36,52 60,34 48,54 44,91 46,41'},
 orow:{a:'36,50 63,39 62,68 38,91',b:'36,50 63,39 50,55 38,91 47,43',p:[['r',54,70,34,5],['l',60,75,60,92],['l',82,75,82,92]],h2:'76,69'},
 csrow:{a:'40,66 60,43 62,72 38,91',b:'40,66 60,43 50,60 38,91 47,49',p:[['l',47,73,68,48,5],['l',58,62,58,92]]},
 sarm:{a:'42,54 50,25 78,16 46,91',b:'42,54 50,25 54,55 46,91',an:[82,4]},
 irow:{a:'56,78 28,68 30,39 94,89',b:'56,67 29,55 31,39 94,89 20,46',p:[['c',31,38,2.6],['l',31,40,31,92,2]]},
 bext:{a:'46,56 66,78 60,72 22,84 56,84',b:'46,56 68,36 63,44 22,84 56,47',p:[['l',38,64,52,68,6],['l',46,68,46,92],['c',20,79,3]],f:1},
 shrug:{a:'48,52 49,24 50,54 48,91',b:'48,52 49,19 50,49 48,91'},
 ohp:{a:STD+' 56,20 48,91 55,35',b:STD+' 50,-8 48,91'},
 sohp:{a:SIT+' 44,37 60,91 45,53',b:SIT+' 39,10 60,91',p:[...SEAT,...BACK]},
 latr:{v:'F',a:'5,54 10,24 13,54 8,91 12,39',b:'5,54 10,24 39,21 8,91 24.5,21'},
 rear:{v:'F',a:'6,56 11,44 9,73 9,91 10,58',b:'6,56 11,44 39,38 9,91 25,41',hd:'50,43'},
 frontr:{a:STD+' 52,52 48,91',b:STD+' 79,20 48,91'},
 facep:{a:'44,53 45,24 74,20 46,91',b:'42,53 42,24 52,17 46,91 38,16',an:[94,18]},
 upr:{v:'F',a:'5,54 10,24 6,53 8,91',b:'5,54 10,24 5,30 8,91 25,20'},
 pike:{a:'52,44 36,69 27,91 78,89',b:'53,48 32,73 27,91 78,89 46,86',f:-1,toe:1},
 curl:{a:STD+' 52,52 48,91',b:STD+' 58,28 48,91 50,38'},
 icurl:{a:'46,72 32,46 32,76 68,91',b:'46,72 32,46 44,51 68,91 33,62',p:[['l',24,44,42,76,5],['r',40,77,16,5],['l',46,82,46,92],['l',30,60,30,92]]},
 pcurl:{a:'34,68 38,39 64,57 52,91 51,48',b:'34,68 38,39 57,35 52,91 51,48',p:[['r',24,74,18,5],['l',33,79,33,92],['l',46,47,62,62,5],['l',56,58,56,92]]},
 ccurl:{a:'34,68 50,46 53,76 52,91 54,61',b:'34,68 50,46 52,46 52,91 54,61',p:[['r',20,74,30,5],['l',26,79,26,92],['l',44,79,44,92]]},
 down:{a:'46,52 50,23 62,32 48,91 50,38',b:'46,52 50,23 54,52 48,91 50,38',an:[64,0]},
 skull:{a:LIE+' 19,46 82,91 32,45',b:LIE+' 33,30 82,91 33,45',p:BENCH},
 ohext:{a:STD+' 38,16 48,91 47,7',b:STD+' 49,-8 48,91 47,7'},
 kick:{a:'36,50 60,33 50,54 42,91 46,38',b:'36,50 60,33 31,38 42,91 46,38'},
 squat:{a:STD+' 46,23 48,91 42,34',b:'34,70 49,44 45,46 48,91 42,57',at:'sh'},
 fsquat:{a:STD+' 55,24 48,91 60,33',b:'35,71 45,42 52,44 48,91 57,54'},
 air:{a:STD+' 53,52 48,91',b:'34,71 48,45 77,43 48,91'},
 hack:{a:'46,54 36,26 41,30 62,88 44,40',b:'38,70 28,42 33,46 62,88 36,56',p:[['l',18,20,40,78,5],['l',56,92,72,86,4]],at:'sh'},
 legp:{a:'36,76 18,53 32,72 62,56',b:'36,76 18,53 32,72 70,46',p:[['l',12,52,32,86,5],['r',30,84,16,5],['l',36,88,36,92]],plate:1},
 lext:{a:SIT+' 34,68 56,90 - 58,71',b:SIT+' 34,68 78,71 - 58,71',p:[...SEAT,...BACK],roll:1,m:'th'},
 lcurl:{a:'50,60 22,60 14,74 90,62 26,74 70,60',b:'50,60 22,60 14,74 74,41 26,74 70,60',p:[['r',14,65,54,5],['l',24,70,24,92],['l',58,70,58,92]],f:-1,roll:1},
 slcurl:{a:SIT+' 34,68 78,71 - 58,71',b:SIT+' 34,68 52,90 - 58,71',p:[...SEAT,...BACK],roll:1},
 split:{a:'46,54 47,24 48,54 56,91',b:'42,70 45,41 46,71 56,91',f2a:'22,74 34,74',f2b:'22,76 36,89',p:[['r',10,79,20,5],['l',16,84,16,92],['l',25,84,25,92]]},
 lunge:{a:'46,53 46,23 48,53 62,91',b:'44,69 44,39 46,69 64,91',f2a:'28,90 38,72',f2b:'24,89 44,88',toe2:1},
 calf:{a:'48,53 49,23 51,53 48,92',b:'48,46 49,16 51,46 48,85',m:'sh',p:[['r',42,94,22,5]],toe:'54,93',fl:99},
 scalf:{a:'34,64 34,35 50,60 54,92 - 54,65',b:'34,62 34,33 50,55 54,85 - 54,59',m:'sh',p:[['r',22,70,22,5],['l',32,75,32,99],['r',48,94,20,5]],toe:'60,93',fl:99,pad:1},
 add:{v:'F',a:'5,68 10,38 14,66 30,90 17,54 28,70',b:'5,68 10,38 14,66 6,90 17,54 7,70',p:[['r',34,72,32,5],['l',50,77,50,92]]},
 abd:{v:'F',a:'5,68 10,38 14,66 6,90 17,54 7,70',b:'5,68 10,38 14,66 30,90 17,54 28,70',p:[['r',34,72,32,5],['l',50,77,50,92]]},
 thrust:{a:'50,80 26,62 48,72 78,91',b:'55,62 26,60 50,56 78,91 38,70',p:[['r',10,66,20,6],['l',14,72,14,92],['l',26,72,26,92]],at:'hip'},
 bridge:{a:'52,86 23,87 48,90 76,91 35,90',b:'50,70 23,86 48,90 76,91 35,90'},
 ckick:{a:'46,53 52,24 74,40 47,91',b:'46,53 54,24 74,40 47,91',f2a:'50,90',f2b:'14,72',p:[['l',76,20,76,92,3]],an2:[94,90]},
 rdl:{a:STD+' 52,52 48,91',b:'34,53 58,36 56,66 46,91'},
 dead:{a:STD+' 52,52 48,91',b:'33,65 53,43 53,73 46,91',st:'b'},
 sumo:{v:'F',a:'6,54 10,24 6,54 20,91',b:'7,68 11,42 6,72 22,91 9,58 27,72',st:'b'},
 crunch:{a:'56,87 27,87 20,79 80,91 32,76',b:'56,87 31,75 24,67 80,91 36,64'},
 situp:{a:'56,87 27,87 20,79 80,91 32,76',b:'56,87 49,58 42,51 80,91 56,48'},
 ccrunch:{a:'38,64 46,36 50,26 26,89 56,40 46,87',b:'38,66 60,49 66,46 26,89 66,60 46,88',an:[66,0]},
 lraise:{a:'54,86 25,87 50,90 94,86 37,90',b:'54,86 25,87 50,90 58,46 37,90'},
 hlr:{a:'48,67 48,38 50,9 46,107',b:'46,66 49,38 50,9 84,54',p:[['c',50,8,2.6],['l',50,0,50,6]],nf:1},
 twist:{a:'44,85 32,58 44,74 80,76',b:'44,85 34,57 60,64 80,76'},
 plank:{a:'58,73 30,66 46,89 95,87 31,86',b:'58,71 30,66 46,89 95,87 31,86',f:-1,toe:1},
 splank:{a:'58,74 30,64 46,89 94,87 31,86',b:'58,68 30,62 46,89 94,87 31,84',f:-1,h2:'30,32'},
 hollow:{a:'50,87 24,82 -4,76 88,80',b:'50,87 26,76 0,66 87,72'},
 hang:{a:'48,67 48,38 50,9 47,107',b:'49,66 48,37 50,9 50,106',p:[['c',50,8,2.6],['l',50,0,50,6]],nf:1},
 clean:{a:'33,65 53,43 53,73 46,91',b:'44,58 48,29 55,31 48,91 62,38'},
 thr:{a:'35,71 45,42 52,44 48,91 57,54',b:STD+' 50,-8 48,91 56,8'},
 swing:{a:'33,55 57,39 40,62 46,91',b:STD+' 79,24 48,91'},
 burpee:{a:'36,72 52,50 58,82 48,91',b:'48,42 49,12 54,-17 46,82'},
 climb:{a:'54,66 27,60 28,90 92,87',b:'54,66 27,60 28,90 92,87',f2a:'88,87',f2b:'58,84 40,70',f:-1,toe:1},
 run:{a:'48,51 52,22 64,42 68,86 50,40',b:'48,51 52,22 42,46 30,78 42,36',f2a:'30,78',f2b:'68,86',p:[['r',14,93,70,4],['l',84,93,88,44,3],['l',78,46,90,44,3]],nf:1},
 bike:{a:'36,50 52,26 72,42 54,86',b:'36,50 52,26 72,42 50,68',f2a:'50,68',f2b:'54,86',p:[['l',30,54,42,54,5],['l',37,56,44,90,3],['l',74,44,70,90,3],['w',52,77,14],['l',28,92,80,92,4]],nf:1},
 rower:{a:'46,76 58,49 80,60 78,80',b:'28,76 20,48 38,60 68,82 22,62',p:[['l',12,84,92,84,4],['l',18,86,18,93],['l',86,86,86,93],['l',80,66,86,82,4]],an:[92,60],fixf:'78,80'},
 stair:{a:'46,50 52,21 66,44 60,78',b:'46,46 52,17 66,42 60,78',f2a:'40,90',f2b:'52,70',p:[['r',30,92,18,6],['r',48,80,22,18],['l',74,98,72,40,3]],fl:99,nf:1},
 ellip:{a:'48,48 50,19 72,30 60,84',b:'48,48 50,19 60,34 34,80',f2a:'34,80',f2b:'60,84',p:[['l',22,92,84,92,4],['l',80,92,72,22,3],['w',30,82,8]],nf:1}
};
/* 종목 → 동작 */
const FMAP={};`bench:바벨 벤치프레스,덤벨 벤치프레스,스미스 벤치프레스,클로즈그립 벤치프레스
incline:인클라인 바벨 벤치프레스,인클라인 덤벨 프레스
decline:디클라인 벤치프레스
press:체스트 프레스 머신,인클라인 체스트 프레스 머신
flyE:덤벨 플라이
pec:펙덱 플라이
rpec:리버스 펙덱
cross:케이블 크로스오버
push:푸시업
dips:딥스,중량 딥스,어시스트 딥스
bdips:벤치 딥스
pull:풀업,친업,중량 풀업,어시스트 풀업
lat:랫풀다운,클로즈그립 랫풀다운
hrow:하이 로우 머신
srow:시티드 로우
brow:바벨 로우,펜들레이 로우
orow:원암 덤벨 로우
csrow:티바 로우,체스트 서포티드 로우
sarm:암 풀다운
irow:인버티드 로우
bext:백 익스텐션
shrug:바벨 슈러그,덤벨 슈러그
ohp:오버헤드 프레스,아놀드 프레스
sohp:덤벨 숄더 프레스,숄더 프레스 머신
latr:사이드 레터럴 레이즈,케이블 레터럴 레이즈
rear:벤트오버 레터럴 레이즈
frontr:프론트 레이즈
facep:페이스 풀
upr:업라이트 로우
pike:파이크 푸시업
curl:바벨 컬,이지바 컬,덤벨 컬,해머 컬,케이블 컬
icurl:인클라인 덤벨 컬
pcurl:프리처 컬
ccurl:컨센트레이션 컬
down:케이블 푸시다운,로프 푸시다운
skull:라잉 트라이셉스 익스텐션
ohext:오버헤드 익스텐션
kick:덤벨 킥백
squat:바벨 스쿼트,스미스 스쿼트
fsquat:프론트 스쿼트,고블릿 스쿼트
air:맨몸 스쿼트
hack:핵 스쿼트
legp:레그프레스
lext:레그 익스텐션
lcurl:레그컬
slcurl:시티드 레그컬
split:불가리안 스플릿 스쿼트
lunge:덤벨 런지,워킹 런지
calf:스탠딩 카프 레이즈
scalf:시티드 카프 레이즈
add:이너 타이
abd:힙 어브덕션
thrust:힙쓰러스트
ckick:케이블 킥백
bridge:글루트 브릿지
rdl:루마니안 데드리프트
dead:데드리프트
sumo:스모 데드리프트
crunch:크런치
ccrunch:케이블 크런치
lraise:레그 레이즈
hlr:행잉 레그 레이즈
twist:러시안 트위스트
situp:싯업
plank:플랭크
splank:사이드 플랭크
hollow:할로우 홀드
hang:행잉 홀드
clean:파워 클린
swing:케틀벨 스윙
thr:쓰러스터
burpee:버피
climb:마운틴 클라이머
run:러닝머신
bike:실내 자전거
rower:로잉머신
stair:스텝밀
ellip:일립티컬
incline:인클라인 스미스 프레스
decline:디클라인 스미스 프레스,디클라인 덤벨 프레스
flyE:인클라인 덤벨 플라이
pover:덤벨 풀오버
press:디클라인 체스트 프레스 머신
lcross:로우 케이블 플라이
ipush:인클라인 푸시업
brow:스미스 바벨 로우
srow:시티드 로우 머신,원암 케이블 로우
lat:랫풀다운 머신
orow:케틀벨 로우
rack:랙 풀
super:슈퍼맨
sohp:스미스 숄더 프레스,시티드 바벨 숄더 프레스
ohp:푸시 프레스,케틀벨 프레스
latr:레터럴 레이즈 머신
frontr:케이블 프론트 레이즈
upr:케이블 업라이트 로우
pcurl:이지바 프리처 컬,암 컬 머신
curl:케이블 해머 컬,리버스 컬
ohext:케이블 오버헤드 익스텐션
push:다이아몬드 푸시업
bench:스미스 클로즈그립 프레스
blunge:바벨 런지,스미스 런지
bcalf:스미스 카프 레이즈
dsq:덤벨 스쿼트
step:덤벨 스텝업
fsquat:케틀벨 고블릿 스쿼트
lunge:케틀벨 런지
dead:케틀벨 데드리프트
hack:브이 스쿼트
wall:월 싯
thrust:스미스 힙쓰러스트,힙쓰러스트 머신
rdl:덤벨 루마니안 데드리프트
gm:굿모닝
vup:브이업
chop:케이블 우드찹
snatch:케틀벨 스내치
jack:점핑 잭`.split('\n').forEach(l=>{const[k,v]=l.split(':');v.split(',').forEach(n=>FMAP[n]=k)});
const V2=(a,b,t)=>[a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t];
/* 두 마디 관절: 끝점이 닿지 않으면 뻗을 수 있는 만큼만 */
function ik(a,b,l1,l2,s,fix){let dx=b[0]-a[0],dy=b[1]-a[1],d=Math.hypot(dx,dy)||.01;
  if(fix)return[fix,b];
  if(d>l1+l2){const k=(l1+l2)/d;b=[a[0]+dx*k,a[1]+dy*k];dx*=k;dy*=k;d=l1+l2}
  const c=(d*d+l1*l1-l2*l2)/(2*d),h=Math.sqrt(Math.max(0,l1*l1-c*c)),ux=dx/d,uy=dy/d;
  return[[a[0]+ux*c+uy*h*s,a[1]+uy*c-ux*h*s],b]}
const pt=s=>s&&s!=='-'?s.split(',').map(Number):null;
function pose(f,t){
  const A_=f.a.split(' ').map(pt),B_=f.b.split(' ').map(pt),g=i=>A_[i]&&B_[i]?V2(A_[i],B_[i],t):null,o={hip:g(0),sh:g(1)};
  const F=f.v==='F',hand=g(2),foot=g(3);
  if(F){const m=p=>[50+p[0],p[1]];o.hip=m(o.hip);o.sh=m(o.sh);[o.el,o.ha]=ik(o.sh,m(hand),15,15,1,g(4)&&m(g(4)));if(A_[4]||B_[4]){const q=A_[4]&&B_[4]?g(4):null;if(!q){const E=(P,H,X)=>P[4]?m(P[4]):ik(m(P[1]),m(P[2]),15,15,1)[0];o.el=V2(E(A_),E(B_),t);o.ha=m(hand)}}
    if(foot)[o.kn,o.fo]=ik(o.hip,m(foot),20,20,1,g(5)?m(g(5)):V2(o.hip,m(foot),.5));
    if(A_[5]!==B_[5]&&(!A_[5]||!B_[5])&&foot){const K=P=>P[5]?m(P[5]):V2(m(P[0]),m(P[3]),.5);o.kn=V2(K(A_),K(B_),t)}
    o.hd=f.hd?pt(f.hd):[50,o.sh[1]-13];return o}
  const two=(P,s)=>P[4]?P[4]:ik(P[1],P[2],15,15,s)[0],e=f.e||-1;
  if(A_[4]||B_[4]){o.el=V2(two(A_,e),two(B_,e),t);const la=Math.hypot(o.el[0]-o.sh[0],o.el[1]-o.sh[1]);const k=la>16?16/la:1;o.el=V2(o.sh,o.el,k);o.ha=hand;const d=Math.hypot(hand[0]-o.el[0],hand[1]-o.el[1]);if(d>17)o.ha=V2(o.el,hand,17/d)}
  else[o.el,o.ha]=ik(o.sh,hand,15,15,e);
  [o.kn,o.fo]=ik(o.hip,foot,20,20,f.k||1,g(5));
  const dx=o.sh[0]-o.hip[0],dy=o.sh[1]-o.hip[1],d=Math.hypot(dx,dy);o.hd=[o.sh[0]+dx/d*12+(f.f===-1?-1:1)*(-dy/d)*2,o.sh[1]+dy/d*12+(f.f===-1?-1:1)*(dx/d)*2];
  if(f.f2a){const a=f.f2a.split(' ').map(pt),b=f.f2b.split(' ').map(pt);const K=(P,q)=>q[1]||ik(P[0],q[0],20,20,f.k||1)[0],R=(P,q)=>q[1]?q[0]:ik(P[0],q[0],20,20,1)[1];o.kn2=V2(K(A_,a),K(B_,b),t);o.fo2=V2(R(A_,a),R(B_,b),t)}
  if(f.h2){const h=pt(f.h2);[o.el2,o.ha2]=ik(o.sh,h,15,15,-1)}
  return o}
const r1=v=>Math.round(v*10)/10,pp=a=>a.map(p=>r1(p[0])+' '+r1(p[1])).join('L');
/* 근육: 부위 → 그릴 선 */
function mus(k,o,f){
  const F=f.v==='F',m=p=>[100-p[0],p[1]];
  if(F){const u=(a,b,s,e)=>[V2(a,b,s),V2(a,b,e)],t=(x,y0,y1)=>{const h=o.hip[1]-o.sh[1];return[[50+x,o.sh[1]+h*y0],[50+x,o.sh[1]+h*y1]]},two=l=>[l,l.map(m)];
    return{가슴:[7.5,two(t(5,.14,.3))],등:[6,two(t(6,.15,.6))],어깨:[8.5,two([o.sh,[o.sh[0]+.1,o.sh[1]]])],이두:[5,two(u(o.sh,o.el,.3,.85))],삼두:[5,two(u(o.sh,o.el,.3,.85))],하체:[7,o.kn?two(u(o.hip,o.kn,.15,.9)):[]],둔근:[8,two([[o.hip[0]+1,o.hip[1]-1],[o.hip[0]+1.1,o.hip[1]]])],복부:[8,[t(0,.45,.8)]]}[k]}
  const s=f.f||1,dx=o.hip[0]-o.sh[0],dy=o.hip[1]-o.sh[1],d=Math.hypot(dx,dy),n=[dy/d*s,-dx/d*s],T_=(a,b,w)=>[V2(o.sh,o.hip,a),V2(o.sh,o.hip,b)].map(p=>[p[0]+n[0]*w,p[1]+n[1]*w]),sg=(a,b,x,y)=>[V2(a,b,x),V2(a,b,y)];
  return{가슴:[6.5,[T_(.12,.34,3.6)]],등:[6,[T_(.1,.6,-3.8)]],어깨:[9,[[o.sh,[o.sh[0]+.1,o.sh[1]]]]],이두:[5,[sg(o.sh,o.el,.35,.85)]],삼두:[5,[sg(o.sh,o.el,.35,.85)]],하체:[7,[f.m==='sh'?sg(o.kn,o.fo,.12,.55):sg(o.hip,o.kn,.2,.88)]],둔근:[9,[[[o.hip[0]-n[0]*3,o.hip[1]-n[1]*3],[o.hip[0]-n[0]*3+.1,o.hip[1]-n[1]*3]]]],복부:[6,[T_(.46,.84,3.2)]]}[k]}
const RM=()=>matchMedia('(prefers-reduced-motion:reduce)').matches;
/* e: 종목, big: 움직이는 큰 그림 */
function figure(e,big){
  const key=e.custom?(Object.hasOwn(FIG,e.fig||'')?e.fig:'stand'):FMAP[e.name]||'stand',f=FIG[key],F=f.v==='F',N_=big?7:1,ts=big?Array.from({length:N_},(_,i)=>i/(N_-1)):[f.st==='b'?1:key==='bench'||key==='squat'?.75:.8];
  const O=ts.map(t=>pose(f,t)),E=[pose(f,0),pose(f,1),...O],xs=[],ys=[];
  E.forEach(o=>Object.values(o).forEach(p=>{if(!p)return;xs.push(p[0]);ys.push(p[1]);if(F)xs.push(100-p[0])}));
  const fl=f.fl||93;(f.p||[]).forEach(p=>{if(p[0]==='r'){xs.push(p[1],p[1]+p[3]);ys.push(p[2])}else if(p[0]==='l'){xs.push(p[1],p[3]);ys.push(p[2],p[4])}});
  const an=e.eq==='케이블'||key==='rower'||key==='ccrunch'||key==='ckick'?f.an||({curl:[84,90],latr:[8,90],frontr:[22,90],upr:[44,90],ohext:[22,90]}[key]||null):e.eq==='머신'&&['hrow'].includes(key)?f.an:null;
  const heavy=['바벨','스미스'].includes(e.eq)?9:4,x0=Math.min(...xs)-9-(heavy>4?3:0),x1=Math.max(...xs)+9+(heavy>4?3:0),y0=Math.min(...ys)-8-(heavy>4&&!F?4:0),y1=fl+3,sz=Math.max(x1-x0,y1-y0,78),vx=(x0+x1)/2-sz/2,vy=y1-sz;
  const an_=v=>big&&!RM()&&new Set(v).size>1?v.concat(v.slice(0,-1).reverse()):null,DU='2.8s';
  const path=(fn,cls,w)=>{const v=O.map(o=>{const a=fn(o);return a&&a.length?'M'+(Array.isArray(a[0][0])?a.map(pp).join('M'):pp(a)):null});if(!v[0])return'';const q=an_(v);return`<path class="${cls}" d="${v[v.length>1?0:0]}"${w?` stroke-width="${w}"`:''}>${q?`<animate attributeName="d" dur="${DU}" repeatCount="indefinite" values="${q.join(';')}"/>`:''}</path>`};
  const dot=(fn,cls,r)=>{const a=O.map(fn);if(!a[0])return'';const x=a.map(p=>r1(p[0])),y=a.map(p=>r1(p[1])),qx=an_(x),qy=an_(y),am=(k,q)=>q?`<animate attributeName="${k}" dur="${DU}" repeatCount="indefinite" values="${q.join(';')}"/>`:'';return`<circle class="${cls}" cx="${x[0]}" cy="${y[0]}" r="${r}">${am('cx',qx)}${am('cy',qy)}</circle>`};
  const M=p=>[100-p[0],p[1]],props=(f.p||[]).map(p=>p[0]==='r'?`<rect class="fp" x="${p[1]}" y="${p[2]}" width="${p[3]}" height="${p[4]}" rx="2"/>`:p[0]==='l'?`<path class="fl" d="M${p[1]} ${p[2]}L${p[3]} ${p[4]}" stroke-width="${p[5]||2.4}"/>`:p[0]==='w'?`<circle class="fl" cx="${p[1]}" cy="${p[2]}" r="${p[3]}" stroke-width="3"/>`:`<circle class="fe" cx="${p[1]}" cy="${p[2]}" r="${p[3]}"/>`).join('');
  const ft=o=>{const t=f.toe;if(typeof t==='string')return[o.fo,pt(t)];if(t)return[o.fo,[o.fo[0]-2,o.fo[1]+4]];const sx=o.fo[0]-o.kn[0],sy=o.fo[1]-o.kn[1],d=Math.hypot(sx,sy)||1,up=f.f===-1&&key==='lcurl'?-1:1;return[o.fo,[o.fo[0]+sy/d*6*up+sx/d*1.5,o.fo[1]-sx/d*6*up+sy/d*1.5]]};
  let g='',eq='',eb='';
  const at=o=>f.at==='sh'?[o.sh[0]-3,o.sh[1]-2]:f.at==='hip'?[o.hip[0]+1,o.hip[1]-9]:o.ha;
  const none=e.eq==='맨몸'||['유산소'].includes(e.part)||key==='stand';
  if(!none){
    if(an)eb+=path(o=>F?[[o.ha,[an[0],an[1]]],[M(o.ha),[100-an[0],an[1]]]]:[key==='ckick'?o.fo2:o.ha,an],'fc')+(F?[an[0],100-an[0]]:[an[0]]).map(x=>`<circle class="fw" cx="${x}" cy="${an[1]}" r="2.6"/>`).join('');
    if(key==='ckick'&&f.an2)eb=path(o=>[o.fo2,f.an2],'fc');
    if(['바벨','스미스'].includes(e.eq)){
      if(e.eq==='스미스')eb+=`<path class="fl" d="M${key==='squat'?46:36} ${r1(vy+3)}L${key==='squat'?46:36} ${fl}" stroke-width="2.4"/>`;
      eq=F?path(o=>[[8,o.ha[1]],[92,o.ha[1]]],'fb',2.4)+path(o=>[[[14,o.ha[1]-9],[14,o.ha[1]+9]],[[86,o.ha[1]-9],[86,o.ha[1]+9]]],'fb',5):dot(at,'fw',9)+dot(at,'fh',2.6)}
    else if(e.eq==='덤벨')eq=F?path(o=>[[[o.ha[0],o.ha[1]-4],[o.ha[0],o.ha[1]+4]],[[100-o.ha[0],o.ha[1]-4],[100-o.ha[0],o.ha[1]+4]]],'fb',6):path(o=>[[o.ha[0]-5,o.ha[1]],[o.ha[0]+5,o.ha[1]]],'fb',2.6)+path(o=>[[[o.ha[0]-5,o.ha[1]-2.6],[o.ha[0]-5,o.ha[1]+2.6]],[[o.ha[0]+5,o.ha[1]-2.6],[o.ha[0]+5,o.ha[1]+2.6]]],'fb',4);
    else if(e.eq==='케틀벨')eq=dot(o=>{const d=[o.ha[0]-o.sh[0],o.ha[1]-o.sh[1]],l=Math.hypot(...d);return[o.ha[0]+d[0]/l*6,o.ha[1]+d[1]/l*6]},'fw',6);
    else if(e.eq==='케이블'||key==='hrow'){if(key!=='ckick')eq=F?dot(o=>o.ha,'fw',3)+dot(o=>M(o.ha),'fw',3):dot(o=>o.ha,'fw',3.4)}
    else if(e.eq==='머신'){
      if(f.plate)eq=path(o=>[[o.fo[0]-5+4,o.fo[1]-9],[o.fo[0]+13,o.fo[1]+8]],'fb',4);
      else if(f.roll)eq=dot(o=>key==='lcurl'?[o.fo[0]+1,o.fo[1]-6]:key==='slcurl'?[o.fo[0]-3,o.fo[1]+6]:[o.fo[0]+4,o.fo[1]-5],'fw',3.4);
      else if(f.pad)eq=path(o=>[[o.kn[0]-6,o.kn[1]-6],[o.kn[0]+4,o.kn[1]-6]],'fb',4);
      else if(F&&key!=='add'&&key!=='abd')eq=path(o=>[[[o.ha[0],o.ha[1]-6],[o.ha[0],o.ha[1]+4]],[[100-o.ha[0],o.ha[1]-6],[100-o.ha[0],o.ha[1]+4]]],'fb',3);
      else if(F)eq=dot(o=>[o.kn[0]+(key==='add'?-5:5),o.kn[1]],'fw',3)+dot(o=>M([o.kn[0]+(key==='add'?-5:5),o.kn[1]]),'fw',3);
      else if(['press','sohp','csrow','pcurl','srow','lat'].includes(key))eq=path(o=>[[o.ha[0]+1,o.ha[1]-5],[o.ha[0]+1,o.ha[1]+5]],'fb',3);
      else if(['pull','dips'].includes(key))eb+=path(o=>[[o.fo[0]-8,o.fo[1]+5],[o.kn[0]+4,o.kn[1]+(key==='pull'?16:18)]],'fb',4);
      else if(key==='hack'||key==='calf')eq=path(o=>[[o.sh[0]-5,o.sh[1]-3],[o.sh[0]+5,o.sh[1]-3]],'fb',4)}
  }
  if(['pull','hang'].includes(key))eb+='<path class="fb" d="M36 13L64 4" stroke-width="3.2"/>';
  if(e.type==='a')eq+=path(o=>[o.hip,[o.hip[0]+3,o.hip[1]+13]],'fc')+dot(o=>[o.hip[0]+3,o.hip[1]+17],'fw',6);
  const parts=e.part==='전신'?['하체','둔근','등','어깨']:e.part==='유산소'?['하체','둔근']:[e.part],ml=(k,c)=>{return path(o=>{const r=mus(k,o,f);return r&&r[1].length?r[1]:null},c,(mus(k,O[0],f)||[4])[0])};
  const subs=e.sub.filter(k=>!parts.includes(k)&&PARTS.indexOf(k)<8),arm=['이두','삼두','어깨'],mk=(ks,c,armOnly)=>ks.filter(k=>arm.includes(k)===armOnly).map(k=>ml(k,c)).join('');
  if(F){
    g+=(f.nl||!O[0].fo?'':path(o=>[[o.hip,o.kn,o.fo],[M(o.hip),M(o.kn),M(o.fo)]],'fg leg')+path(o=>[[o.fo,[o.fo[0]+4,o.fo[1]+1]],[M(o.fo),[96-o.fo[0],o.fo[1]+1]]],'fg foot'));
    const tor=path(o=>[[o.sh[0]-2,o.sh[1]+2],[o.hip[0],o.hip[1]],[100-o.hip[0],o.hip[1]],[102-o.sh[0],o.sh[1]+2],[o.sh[0]-2,o.sh[1]+2]],'fg tor');
    g+=(f.nl?'':tor)+mk(subs,'fm s',false)+mk(parts,'fm',false)+(key==='flyE'?path(o=>[[40,64],[60,64]],'fg tor2'):'')+(f.nl?ml('가슴','fm'):'')+dot(o=>o.hd,'fhd',7)+eb+eq+path(o=>[[o.sh,o.el,o.ha],[M(o.sh),M(o.el),M(o.ha)]],'fg arm')+mk(subs,'fm s',true)+mk(parts,'fm',true)
  }else{
    const leg2=O[0].fo2?path(o=>[o.hip,o.kn2,o.fo2],'fg leg far')+path(o=>[o.fo2,f.toe2||f.toe?[o.fo2[0]+1,o.fo2[1]+3]:[o.fo2[0]+5,o.fo2[1]+1]],'fg foot far'):'',arm2=O[0].ha2?path(o=>[o.sh,o.el2,o.ha2],'fg arm far'):'';
    g+=leg2+arm2+eb+dot(o=>o.hd,'fhd',7)+path(o=>[o.sh,o.hip],'fg tor')+path(o=>[o.hip,o.kn,o.fo],'fg leg')+path(ft,'fg foot')+mk(subs,'fm s',false)+mk(parts,'fm',false)+eq+path(o=>[o.sh,o.el,o.ha],'fg arm')+mk(subs,'fm s',true)+mk(parts,'fm',true)
  }
  return`<svg class="fig ${big?'big':''}" viewBox="${r1(vx)} ${r1(vy)} ${r1(sz)} ${r1(sz)}" aria-hidden="true">${f.nf&&!f.fl?'':`<path class="fl" d="M${r1(vx+4)} ${fl}L${r1(vx+sz-4)} ${fl}" stroke-width="1.6"/>`}${props}${g}</svg>`}
/* 직접 만든 종목의 그림: 같은 부위의 기본 종목 동작에서 고름. 같은 기구의 종목을 먼저 보여 줌 */
function figOpts(part,eq){const o={};[...CATALOG].sort((a,b)=>(b.eq===eq)-(a.eq===eq)).forEach(e=>{const k=FMAP[e.name];if(e.part===part&&k&&!o[k])o[k]=e});return o}
const autoFig=(part,eq)=>Object.keys(figOpts(part,eq))[0]||'stand';
/* 부위 하나만 보여 주는 한 사람 */
const partMan=k=>bodyMap(k==='전신'||k==='유산소'?{[k]:0,...(k==='전신'?PALL:{하체:1,둔근:1})}:{[k]:1},'',['등','삼두','둔근'].includes(k)?2:1);
/* 기구 그림 */
const EQI={바벨:'<path class="g2" d="M4 18H44"/><path class="g6" d="M11 8V28M37 8V28"/><path class="g4" d="M17 12V24M31 12V24"/><path class="ga" d="M21 18H27"/>',
덤벨:'<path class="g2" d="M14 18H34"/><path class="g6" d="M12 9V27M36 9V27"/><path class="g4" d="M6 13V23M42 13V23"/><path class="ga" d="M20 18H28"/>',
머신:'<path class="p3" d="M9 33V4H25V33M4 33H44"/><path class="g4" d="M12 20H22M12 25H22M12 30H22"/><path class="p3" d="M17 4V17M38 33V22"/><path class="g6" d="M31 21H43"/><path class="ga" d="M25 11H37V15"/>',
케이블:'<path class="p3" d="M9 33V4M4 33H15M9 6H16"/><circle class="gf" cx="18" cy="8" r="4"/><path class="g1" d="M21 10L37 24"/><path class="ga" d="M33 28L41 20"/>',
스미스:'<path class="p3" d="M13 33V3M35 33V3M8 33H18M30 33H40"/><path class="g2" d="M3 16H45"/><path class="g6" d="M6 8V24M42 8V24"/><path class="ga" d="M20 16H28"/>',
케틀벨:'<path class="ga" d="M17 17Q14 5 24 5Q34 5 31 17"/><circle class="gf" cx="24" cy="23" r="10.5"/><path class="p3" d="M18 33H30"/>',
맨몸:'<circle class="gf" cx="24" cy="6" r="4"/><path class="g4" d="M24 13V22M24 22L18 33M24 22L30 33"/><path class="ga" d="M24 14L12 7M24 14L36 7"/>'};
const eqIcon=k=>`<svg class="eqi" viewBox="0 0 48 36" aria-hidden="true">${EQI[k]}</svg>`;
const figCache={};const thumb=e=>e.custom?figure(e):figCache[e.id]=figCache[e.id]||figure(e);

/* 근육 지도: v = {부위: 0~1}. 앞·뒤를 나란히 그리고 많이 쓴 부위일수록 진하게 */
const BODY='M50 24L55 25L57 31Q66 33 73 37Q79 41 79 50L82 70L86 92L88 104L83 106L79 94L74 74L70 58Q68 70 66 80L70 100Q72 116 68 132L66 146Q70 158 67 170L62 188L66 196L54 197L54 186Q51 170 54 150L53 128L50 108Z';
const MF={가슴:['M51.5 42Q60 37 68 42Q71 51 65 56Q57 60 51.5 56Z'],어깨:['M69.5 38Q78 40 78.5 52Q74.5 53 71.5 48Q70 43 67.5 41Z'],이두:['M73 55Q79 53 80 64Q80.5 72 77.5 73Q73.5 69 72.5 61Z'],복부:['M51.5 61L59 62L60 70L51.5 70Z','M51.5 72L60 72L60 81L51.5 81Z','M51.5 83L60 83Q60 94 51.5 102Z'],하체:['M54.5 110Q66 104 68.5 116Q69 134 63 143Q57.5 143 55.5 134Z','M57.5 152Q66 150 66.5 162Q64 176 60 181Q57 170 57.5 152Z']};
const MB={등:['M51.5 29L56 32Q64 37 63 43L51.5 60Z','M52 64L65 46Q70 53 67 66Q63 80 52 90Z'],어깨:['M69.5 38Q78 40 78.5 52Q74.5 53 71.5 48Q70 43 67.5 41Z'],삼두:['M73 55Q79 53 80 64Q80.5 72 77.5 73Q73.5 69 72.5 61Z'],둔근:['M51.5 95Q66 91 69 105Q65 117 51.5 114Z'],하체:['M54.5 119Q67 116 67.5 126Q66 140 62.5 145Q57 145 55.5 136Z','M56 151Q67 148 67.5 160Q64 174 60 180Q56 168 56 151Z']};
function bodyMap(v,cls='',one=0){
  const lv=x=>!x?0:x>.75?4:x>.45?3:x>.2?2:1,side=(M_,dx)=>{const half=`<path class="bd" d="${BODY}"/>`+Object.entries(M_).map(([k,a])=>`<path class="m${lv(v[k])}" d="${a.join('')}"/>`).join('');return`<g transform="translate(${dx} 0)"><ellipse class="bh" cx="50" cy="13" rx="8.5" ry="10.5"/>${half}<g transform="matrix(-1 0 0 1 100 0)">${half}</g></g>`};
  return`<svg class="bmap ${cls}" viewBox="8 0 ${one?84:184} 200" aria-hidden="true">${one?side(one>1?MB:MF,0):side(MF,0)+side(MB,100)}</svg>`}
/* 세트 수 → 부위별 0~1. 함께 쓴 부위는 절반으로 셈 */
function partLoad(items){const p={};items.forEach(i=>{const e=ex(i.exId),n=mainN(i.sets);if(!n)return;p[e.part]=(p[e.part]||0)+n;e.sub.forEach(k=>p[k]=(p[k]||0)+n/2)});return norm1(p)}
/* 저장 전 종목 한 개의 부위 */
const partLoad_=d=>norm1({[d.part]:1,...Object.fromEntries(d.sub.map(k=>[k,.5]))});
function norm1(p){const m=Math.max(...Object.entries(p).filter(([k])=>MF[k]||MB[k]).map(x=>x[1]),0);return m?Object.fromEntries(Object.entries(p).map(([k,x])=>[k,x/m])):{}}
