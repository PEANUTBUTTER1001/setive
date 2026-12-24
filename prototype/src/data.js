/* ===== A. 도메인 데이터 (Compose: Room Entity + 초기 데이터) =====
   기록 유형 w 중량×횟수 / b 맨몸×횟수 / a 추가 중량×횟수 / s 보조 중량×횟수 / t 시간 */
const CATALOG=`바벨 벤치프레스|Barbell Bench Press|가슴|삼두,어깨|바벨|w|벤치,평벤치
인클라인 바벨 벤치프레스|Incline Bench Press|가슴|어깨,삼두|바벨|w|인클벤치
디클라인 벤치프레스|Decline Bench Press|가슴|삼두|바벨|w|
덤벨 벤치프레스|Dumbbell Bench Press|가슴|삼두,어깨|덤벨|w|덤벤
인클라인 덤벨 프레스|Incline Dumbbell Press|가슴|어깨|덤벨|w|인클덤벨
덤벨 플라이|Dumbbell Fly|가슴||덤벨|w|
체스트 프레스 머신|Chest Press Machine|가슴|삼두|머신|w|체스트프레스
인클라인 체스트 프레스 머신|Incline Chest Press|가슴|어깨|머신|w|
펙덱 플라이|Pec Deck Fly|가슴||머신|w|팩덱,버터플라이
케이블 크로스오버|Cable Crossover|가슴||케이블|w|케이블플라이
스미스 벤치프레스|Smith Bench Press|가슴|삼두|스미스|w|
푸시업|Push-up|가슴|삼두|맨몸|b|팔굽혀펴기,푸쉬업
딥스|Dips|가슴|삼두|맨몸|b|평행봉
중량 딥스|Weighted Dips|가슴|삼두|맨몸|a|웨이티드딥스
어시스트 딥스|Assisted Dips|가슴|삼두|머신|s|
풀업|Pull-up|등|이두|맨몸|b|턱걸이
친업|Chin-up|등|이두|맨몸|b|
중량 풀업|Weighted Pull-up|등|이두|맨몸|a|웨이티드풀업
어시스트 풀업|Assisted Pull-up|등|이두|머신|s|보조턱걸이
랫풀다운|Lat Pulldown|등|이두|케이블|w|렛풀다운
클로즈그립 랫풀다운|Close-grip Pulldown|등|이두|케이블|w|
시티드 로우|Seated Row|등|이두|케이블|w|시티드케이블로우
바벨 로우|Barbell Row|등|이두|바벨|w|벤트오버로우
펜들레이 로우|Pendlay Row|등||바벨|w|
원암 덤벨 로우|One-arm Dumbbell Row|등|이두|덤벨|w|
티바 로우|T-bar Row|등|이두|머신|w|
하이 로우 머신|High Row Machine|등||머신|w|
체스트 서포티드 로우|Chest Supported Row|등||머신|w|
암 풀다운|Straight-arm Pulldown|등||케이블|w|스트레이트암
인버티드 로우|Inverted Row|등|이두|맨몸|b|
백 익스텐션|Back Extension|등|둔근|맨몸|b|하이퍼익스텐션
바벨 슈러그|Barbell Shrug|등||바벨|w|승모
덤벨 슈러그|Dumbbell Shrug|등||덤벨|w|
오버헤드 프레스|Overhead Press|어깨|삼두|바벨|w|밀리터리프레스,OHP
덤벨 숄더 프레스|Dumbbell Shoulder Press|어깨|삼두|덤벨|w|
숄더 프레스 머신|Shoulder Press Machine|어깨|삼두|머신|w|
아놀드 프레스|Arnold Press|어깨||덤벨|w|
사이드 레터럴 레이즈|Lateral Raise|어깨||덤벨|w|사레레,레터럴레이즈
케이블 레터럴 레이즈|Cable Lateral Raise|어깨||케이블|w|
프론트 레이즈|Front Raise|어깨||덤벨|w|
벤트오버 레터럴 레이즈|Rear Delt Raise|어깨|등|덤벨|w|리어델트
리버스 펙덱|Reverse Pec Deck|어깨|등|머신|w|
페이스 풀|Face Pull|어깨|등|케이블|w|
업라이트 로우|Upright Row|어깨||바벨|w|
파이크 푸시업|Pike Push-up|어깨|삼두|맨몸|b|
바벨 컬|Barbell Curl|이두||바벨|w|
이지바 컬|EZ-bar Curl|이두||바벨|w|
덤벨 컬|Dumbbell Curl|이두||덤벨|w|
해머 컬|Hammer Curl|이두||덤벨|w|
인클라인 덤벨 컬|Incline Dumbbell Curl|이두||덤벨|w|
프리처 컬|Preacher Curl|이두||머신|w|
케이블 컬|Cable Curl|이두||케이블|w|
컨센트레이션 컬|Concentration Curl|이두||덤벨|w|
케이블 푸시다운|Cable Pushdown|삼두||케이블|w|트라이셉스푸시다운
로프 푸시다운|Rope Pushdown|삼두||케이블|w|
라잉 트라이셉스 익스텐션|Lying Triceps Extension|삼두||바벨|w|스컬크러셔
오버헤드 익스텐션|Overhead Extension|삼두||덤벨|w|
클로즈그립 벤치프레스|Close-grip Bench Press|삼두|가슴|바벨|w|
덤벨 킥백|Dumbbell Kickback|삼두||덤벨|w|
벤치 딥스|Bench Dips|삼두||맨몸|b|
바벨 스쿼트|Barbell Squat|하체|둔근|바벨|w|백스쿼트,스쿼트
프론트 스쿼트|Front Squat|하체|둔근|바벨|w|
고블릿 스쿼트|Goblet Squat|하체|둔근|덤벨|w|
스미스 스쿼트|Smith Squat|하체|둔근|스미스|w|
핵 스쿼트|Hack Squat|하체||머신|w|
레그프레스|Leg Press|하체|둔근|머신|w|
레그 익스텐션|Leg Extension|하체||머신|w|
레그컬|Leg Curl|하체||머신|w|라잉레그컬
시티드 레그컬|Seated Leg Curl|하체||머신|w|
불가리안 스플릿 스쿼트|Bulgarian Split Squat|하체|둔근|덤벨|w|
덤벨 런지|Dumbbell Lunge|하체|둔근|덤벨|w|
맨몸 스쿼트|Air Squat|하체|둔근|맨몸|b|
워킹 런지|Walking Lunge|하체|둔근|맨몸|b|
스탠딩 카프 레이즈|Standing Calf Raise|하체||머신|w|종아리
시티드 카프 레이즈|Seated Calf Raise|하체||머신|w|
이너 타이|Hip Adduction|하체||머신|w|어덕션
힙쓰러스트|Hip Thrust|둔근|하체|바벨|w|힙스러스트
힙 어브덕션|Hip Abduction|둔근||머신|w|아웃타이
케이블 킥백|Cable Kickback|둔근||케이블|w|
글루트 브릿지|Glute Bridge|둔근||맨몸|b|
루마니안 데드리프트|Romanian Deadlift|둔근|하체,등|바벨|w|RDL
크런치|Crunch|복부||맨몸|b|
케이블 크런치|Cable Crunch|복부||케이블|w|
레그 레이즈|Leg Raise|복부||맨몸|b|
행잉 레그 레이즈|Hanging Leg Raise|복부||맨몸|b|
러시안 트위스트|Russian Twist|복부||맨몸|b|
싯업|Sit-up|복부||맨몸|b|윗몸일으키기
플랭크|Plank|복부||맨몸|t|
사이드 플랭크|Side Plank|복부||맨몸|t|
할로우 홀드|Hollow Hold|복부||맨몸|t|
행잉 홀드|Dead Hang|등||맨몸|t|데드행
데드리프트|Deadlift|전신|등,둔근|바벨|w|컨벤셔널
스모 데드리프트|Sumo Deadlift|전신|둔근|바벨|w|
파워 클린|Power Clean|전신||바벨|w|
케틀벨 스윙|Kettlebell Swing|전신|둔근|케틀벨|w|
쓰러스터|Thruster|전신||바벨|w|
버피|Burpee|전신||맨몸|b|
마운틴 클라이머|Mountain Climber|전신||맨몸|t|
러닝머신|Treadmill|유산소||머신|t|트레드밀,달리기
실내 자전거|Stationary Bike|유산소||머신|t|사이클
로잉머신|Rowing Machine|유산소||머신|t|
스텝밀|Stair Climber|유산소||머신|t|천국의계단
일립티컬|Elliptical|유산소||머신|t|
인클라인 스미스 프레스|Smith Incline Press|가슴|어깨,삼두|스미스|w|스미스인클라인
디클라인 스미스 프레스|Smith Decline Press|가슴|삼두|스미스|w|
디클라인 덤벨 프레스|Decline Dumbbell Press|가슴|삼두|덤벨|w|
인클라인 덤벨 플라이|Incline Dumbbell Fly|가슴|어깨|덤벨|w|
덤벨 풀오버|Dumbbell Pullover|가슴|등|덤벨|w|
디클라인 체스트 프레스 머신|Decline Chest Press|가슴|삼두|머신|w|
로우 케이블 플라이|Low Cable Fly|가슴|어깨|케이블|w|로우투하이
인클라인 푸시업|Incline Push-up|가슴|삼두|맨몸|b|
스미스 바벨 로우|Smith Row|등|이두|스미스|w|스미스로우
시티드 로우 머신|Machine Row|등|이두|머신|w|
랫풀다운 머신|Pulldown Machine|등|이두|머신|w|
원암 케이블 로우|One-arm Cable Row|등|이두|케이블|w|
케틀벨 로우|Kettlebell Row|등|이두|케틀벨|w|
랙 풀|Rack Pull|등|둔근|바벨|w|
슈퍼맨|Superman|등|둔근|맨몸|b|
스미스 숄더 프레스|Smith Shoulder Press|어깨|삼두|스미스|w|
시티드 바벨 숄더 프레스|Seated Barbell Press|어깨|삼두|바벨|w|
푸시 프레스|Push Press|어깨|삼두,하체|바벨|w|
케틀벨 프레스|Kettlebell Press|어깨|삼두|케틀벨|w|
레터럴 레이즈 머신|Lateral Raise Machine|어깨||머신|w|
케이블 프론트 레이즈|Cable Front Raise|어깨||케이블|w|
케이블 업라이트 로우|Cable Upright Row|어깨||케이블|w|
이지바 프리처 컬|EZ-bar Preacher Curl|이두||바벨|w|
암 컬 머신|Arm Curl Machine|이두||머신|w|
케이블 해머 컬|Cable Hammer Curl|이두||케이블|w|로프컬
리버스 컬|Reverse Curl|이두||바벨|w|
케이블 오버헤드 익스텐션|Cable Overhead Extension|삼두||케이블|w|
다이아몬드 푸시업|Diamond Push-up|삼두|가슴|맨몸|b|클로즈그립푸시업
스미스 클로즈그립 프레스|Smith Close-grip Press|삼두|가슴|스미스|w|
바벨 런지|Barbell Lunge|하체|둔근|바벨|w|
스미스 런지|Smith Lunge|하체|둔근|스미스|w|
스미스 카프 레이즈|Smith Calf Raise|하체||스미스|w|
덤벨 스쿼트|Dumbbell Squat|하체|둔근|덤벨|w|
덤벨 스텝업|Dumbbell Step-up|하체|둔근|덤벨|w|
케틀벨 고블릿 스쿼트|Kettlebell Goblet Squat|하체|둔근|케틀벨|w|
케틀벨 런지|Kettlebell Lunge|하체|둔근|케틀벨|w|
케틀벨 데드리프트|Kettlebell Deadlift|하체|둔근,등|케틀벨|w|
브이 스쿼트|V-squat|하체|둔근|머신|w|파워스쿼트
월 싯|Wall Sit|하체||맨몸|t|벽스쿼트
스미스 힙쓰러스트|Smith Hip Thrust|둔근|하체|스미스|w|스미스힙스러스트
힙쓰러스트 머신|Hip Thrust Machine|둔근|하체|머신|w|힙스러스트머신
덤벨 루마니안 데드리프트|Dumbbell Romanian Deadlift|둔근|하체,등|덤벨|w|덤벨RDL
굿모닝|Good Morning|둔근|하체,등|바벨|w|
브이업|V-up|복부||맨몸|b|
케이블 우드찹|Cable Woodchop|복부||케이블|w|
케틀벨 스내치|Kettlebell Snatch|전신|어깨|케틀벨|w|
점핑 잭|Jumping Jack|유산소||맨몸|t|팔벌려뛰기`.split('\n').map((l,i)=>{const [name,en,part,sub,eq,type,al]=l.split('|');return{id:'e'+i,name,en,part,sub:sub?sub.split(','):[],eq,type,alias:al?al.split(','):[],rest:null,custom:false,archived:false}});
/* 기본 루틴 예시: 종목, 세트 수, 횟수(시간 종목은 초). 추가하면 내 루틴으로 복사됨 */
const STARTERS=[
  {id:'full',name:'무분할',sub:'하루에 전신을 합니다.',days:[['전신',[['바벨 스쿼트',3,10],['바벨 벤치프레스',3,10],['랫풀다운',3,12],['오버헤드 프레스',3,10],['레그컬',3,12],['플랭크',3,40]]]]},
  {id:'split2',name:'상체·하체 2분할',sub:'이틀에 나눠 합니다.',days:[['상체',[['바벨 벤치프레스',3,10],['시티드 로우',3,12],['덤벨 숄더 프레스',3,10],['랫풀다운',3,12],['덤벨 컬',3,12],['케이블 푸시다운',3,12]]],['하체',[['바벨 스쿼트',3,10],['루마니안 데드리프트',3,10],['레그프레스',3,12],['레그컬',3,12],['스탠딩 카프 레이즈',3,15],['크런치',3,15]]]]},
  {id:'split3',name:'밀기·당기기·하체 3분할',sub:'사흘에 나눠 합니다.',days:[['밀기',[['바벨 벤치프레스',3,10],['인클라인 덤벨 프레스',3,10],['덤벨 숄더 프레스',3,10],['사이드 레터럴 레이즈',3,15],['케이블 푸시다운',3,12]]],['당기기',[['랫풀다운',3,12],['바벨 로우',3,10],['시티드 로우',3,12],['페이스 풀',3,15],['바벨 컬',3,12]]],['하체',[['바벨 스쿼트',3,10],['레그프레스',3,12],['루마니안 데드리프트',3,10],['레그 익스텐션',3,12],['레그컬',3,12],['스탠딩 카프 레이즈',3,15]]]]}];
const PARTS=['가슴','등','어깨','이두','삼두','하체','둔근','복부','전신','유산소'];
/* 번호는 추가한 순서로 고정하고, 보이는 순서만 부위별로 묶음 */
CATALOG.sort((a,b)=>PARTS.indexOf(a.part)-PARTS.indexOf(b.part));
const EQS=['바벨','덤벨','머신','케이블','스미스','케틀벨','맨몸'];
const TYPES={w:'중량 × 횟수',b:'맨몸 × 횟수',a:'추가 중량 × 횟수',s:'보조 중량 × 횟수',t:'시간'};
const DAY=864e5;
let _id=0;const uid=()=>'x'+Date.now().toString(36)+(_id++).toString(36);
const exByName=n=>CATALOG.find(e=>e.name===n).id;
function seed(kind){
  const base={exercises:[],exRest:{},routines:[],workouts:[],active:null,timer:null,ended:null,lastBackup:null,
    settings:{unit:'kg',rest:90,auto:true,pip:false,pipHint:false,sound:true,vib:true,theme:'sys',text:0,pr:true,plate:plateSet()}};
  if(kind==='empty')return base;
  const now=Date.now();
  const P=(n,sets,rest)=>({n,sets,rest:rest||null});
  const plan=[
    ['가슴·삼두',[P('바벨 벤치프레스',[[60,12],[60,10],[60,9]]),P('인클라인 덤벨 프레스',[[22,10],[22,10],[22,8]]),P('중량 딥스',[[10,8],[10,8],[10,6]]),P('케이블 푸시다운',[[25,15],[25,12],[25,12],[15,12,'d']],60),P('플랭크',[[0,60],[0,45]],60)]],
    ['등·이두',[P('데드리프트',[[60,8,'u'],[100,5],[100,5],[100,5]],180),P('어시스트 풀업',[[20,10],[20,8],[20,8]]),P('랫풀다운',[[50,12],[50,10],[50,10]]),P('시티드 로우',[[45,12],[45,12],[45,10]]),P('덤벨 컬',[[12,12],[12,10]],60)]],
    ['하체·어깨',[P('바벨 스쿼트',[[40,10,'u'],[80,8],[80,8],[80,6]],120),P('레그프레스',[[140,12],[140,12],[140,10]]),P('레그컬',[[35,12],[35,12]]),P('오버헤드 프레스',[[35,8],[35,8],[35,6]]),P('사이드 레터럴 레이즈',[[8,15],[8,15],[8,12]],60)]]
  ];
  const mk=(id,[w,r,k])=>({...(CATALOG.find(e=>e.id===id).type==='t'?{id:uid(),t:r}:CATALOG.find(e=>e.id===id).type==='b'?{id:uid(),r}:{id:uid(),w,u:'kg',r}),...(k?{k}:{})});
  base.routines=plan.map(([name,it])=>({id:uid(),name,items:it.map(p=>({id:uid(),exId:exByName(p.n),rest:p.rest,targetAt:now-60*DAY,sets:p.sets.map(s=>mk(exByName(p.n),s))}))}));
  const order=[[2,2],[4,1],[6,0],[9,2],[11,1],[13,0],[16,2],[18,1],[20,0],[23,2],[25,1],[27,0],[30,2],[32,1]];
  order.forEach(([ago,ri],k)=>{
    const cyc=Math.floor(k/3),d=new Date(now-ago*DAY);d.setHours(19,12+(k*7)%40,0,0);
    const drop=cyc>1?1:0,rt=base.routines[ri];
    base.workouts.push({id:uid(),name:rt.name,routineId:rt.id,startAt:+d,endAt:+d+(52+(k*5)%17)*6e4,note:k===2?'어깨 풀고 시작하니 훨씬 편했음':'',
      items:rt.items.map((it,j)=>({id:uid(),exId:it.exId,rest:it.rest,note:'',sets:it.sets.map((s,x)=>{const c={...s,id:uid(),done:true};if(c.r&&cyc)c.r=Math.max(1,c.r-((k+j+x)%3?drop:cyc>0?1:0));if(c.w&&cyc>2)c.w=Math.max(2,c.w-(c.w>30?5:2));return c})}))});
  });
  /* 지난 몇 달: 주 2~3회, 가끔 쉬거나 세트를 줄인 기록 */
  for(let ago=35,k=0;ago<172;k++){const ri=(k*2)%3,rt=base.routines[ri],d=new Date(now-ago*DAY),mo=ago/30;d.setHours(18,30+(k*11)%50,0,0);
    base.workouts.push({id:uid(),name:rt.name,routineId:rt.id,startAt:+d,endAt:+d+(41+(k*7)%25)*6e4,note:'',items:rt.items.slice(0,k%4===1?4:5).map((it,j)=>({id:uid(),exId:it.exId,rest:it.rest,note:'',sets:it.sets.slice(0,((k+j)%5===0?2:3)+(it.sets[0].k?1:0)).map(s=>{const c={...s,id:uid(),done:true},q=c.w>30?2.5:1;if(c.w)c.w=Math.max(2,Math.round(c.w*(1-.045*mo)/q)*q);return c})}))});
    ago+=[2,3,2,4,3,2,9][k%7]}
  const d=new Date(now-20*DAY);d.setHours(7,20,0,0);
  base.workouts.push({id:uid(),name:'아침 유산소',routineId:null,startAt:+d,endAt:+d+31*6e4,note:'',items:[{id:uid(),exId:exByName('러닝머신'),rest:null,note:'',sets:[{id:uid(),t:1500,done:true}]},{id:uid(),exId:exByName('푸시업'),rest:null,note:'',sets:[{id:uid(),r:20,done:true},{id:uid(),r:16,done:true}]}]});
  base.workouts.sort((a,b)=>b.startAt-a.startAt);
  if(kind==='long'){
    const id='c'+uid();
    base.exercises.push({id,name:'원암 케이블 크로스오버 하이투로우 싱글 스탠딩 얼터네이트',en:'',part:'가슴',sub:[],eq:'케이블',type:'w',alias:[],rest:null,custom:true,archived:false});
    base.routines[0].name='월요일 저녁 가슴·삼두 집중 루틴 (어깨 불편한 날 대체 버전)';
    base.routines[0].items.unshift({id:uid(),exId:id,rest:null,targetAt:now-60*DAY,sets:[{id:uid(),w:1112.25,u:'kg',r:100},{id:uid(),w:1112.25,u:'kg',r:100}]});
  }
  return base;
}
