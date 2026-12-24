package com.setive.core.data

import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType

/**
 * 앱에 들어 있는 종목. 번호|이름|영문|부위|함께 쓰는 부위|기구|기록 방식|다른 이름|동작 그림
 * 기록 방식: w 중량, b 맨몸, a 추가 중량, s 보조 중량, t 시간
 * 번호는 추가한 순서이며 기록이 이 번호로 종목을 찾으므로 바꾸거나 다시 쓰지 않는다.
 */
private const val CATALOG = """
e0|바벨 벤치프레스|Barbell Bench Press|가슴|삼두,어깨|바벨|w|벤치,평벤치|bench
e1|인클라인 바벨 벤치프레스|Incline Bench Press|가슴|어깨,삼두|바벨|w|인클벤치|incline
e2|디클라인 벤치프레스|Decline Bench Press|가슴|삼두|바벨|w||decline
e3|덤벨 벤치프레스|Dumbbell Bench Press|가슴|삼두,어깨|덤벨|w|덤벤|bench
e4|인클라인 덤벨 프레스|Incline Dumbbell Press|가슴|어깨|덤벨|w|인클덤벨|incline
e5|덤벨 플라이|Dumbbell Fly|가슴||덤벨|w||flyE
e6|체스트 프레스 머신|Chest Press Machine|가슴|삼두|머신|w|체스트프레스|press
e7|인클라인 체스트 프레스 머신|Incline Chest Press|가슴|어깨|머신|w||press
e8|펙덱 플라이|Pec Deck Fly|가슴||머신|w|팩덱,버터플라이|pec
e9|케이블 크로스오버|Cable Crossover|가슴||케이블|w|케이블플라이|cross
e10|스미스 벤치프레스|Smith Bench Press|가슴|삼두|스미스|w||bench
e11|푸시업|Push-up|가슴|삼두|맨몸|b|팔굽혀펴기,푸쉬업|push
e12|딥스|Dips|가슴|삼두|맨몸|b|평행봉|dips
e13|중량 딥스|Weighted Dips|가슴|삼두|맨몸|a|웨이티드딥스|dips
e14|어시스트 딥스|Assisted Dips|가슴|삼두|머신|s||dips
e15|풀업|Pull-up|등|이두|맨몸|b|턱걸이|pull
e16|친업|Chin-up|등|이두|맨몸|b||pull
e17|중량 풀업|Weighted Pull-up|등|이두|맨몸|a|웨이티드풀업|pull
e18|어시스트 풀업|Assisted Pull-up|등|이두|머신|s|보조턱걸이|pull
e19|랫풀다운|Lat Pulldown|등|이두|케이블|w|렛풀다운|lat
e20|클로즈그립 랫풀다운|Close-grip Pulldown|등|이두|케이블|w||lat
e21|시티드 로우|Seated Row|등|이두|케이블|w|시티드케이블로우|srow
e22|바벨 로우|Barbell Row|등|이두|바벨|w|벤트오버로우|brow
e23|펜들레이 로우|Pendlay Row|등||바벨|w||brow
e24|원암 덤벨 로우|One-arm Dumbbell Row|등|이두|덤벨|w||orow
e25|티바 로우|T-bar Row|등|이두|머신|w||csrow
e26|하이 로우 머신|High Row Machine|등||머신|w||hrow
e27|체스트 서포티드 로우|Chest Supported Row|등||머신|w||csrow
e28|암 풀다운|Straight-arm Pulldown|등||케이블|w|스트레이트암|sarm
e29|인버티드 로우|Inverted Row|등|이두|맨몸|b||irow
e30|백 익스텐션|Back Extension|등|둔근|맨몸|b|하이퍼익스텐션|bext
e31|바벨 슈러그|Barbell Shrug|등||바벨|w|승모|shrug
e32|덤벨 슈러그|Dumbbell Shrug|등||덤벨|w||shrug
e33|오버헤드 프레스|Overhead Press|어깨|삼두|바벨|w|밀리터리프레스,OHP|ohp
e34|덤벨 숄더 프레스|Dumbbell Shoulder Press|어깨|삼두|덤벨|w||sohp
e35|숄더 프레스 머신|Shoulder Press Machine|어깨|삼두|머신|w||sohp
e36|아놀드 프레스|Arnold Press|어깨||덤벨|w||ohp
e37|사이드 레터럴 레이즈|Lateral Raise|어깨||덤벨|w|사레레,레터럴레이즈|latr
e38|케이블 레터럴 레이즈|Cable Lateral Raise|어깨||케이블|w||latr
e39|프론트 레이즈|Front Raise|어깨||덤벨|w||frontr
e40|벤트오버 레터럴 레이즈|Rear Delt Raise|어깨|등|덤벨|w|리어델트|rear
e41|리버스 펙덱|Reverse Pec Deck|어깨|등|머신|w||rpec
e42|페이스 풀|Face Pull|어깨|등|케이블|w||facep
e43|업라이트 로우|Upright Row|어깨||바벨|w||upr
e44|파이크 푸시업|Pike Push-up|어깨|삼두|맨몸|b||pike
e45|바벨 컬|Barbell Curl|이두||바벨|w||curl
e46|이지바 컬|EZ-bar Curl|이두||바벨|w||curl
e47|덤벨 컬|Dumbbell Curl|이두||덤벨|w||curl
e48|해머 컬|Hammer Curl|이두||덤벨|w||curl
e49|인클라인 덤벨 컬|Incline Dumbbell Curl|이두||덤벨|w||icurl
e50|프리처 컬|Preacher Curl|이두||머신|w||pcurl
e51|케이블 컬|Cable Curl|이두||케이블|w||curl
e52|컨센트레이션 컬|Concentration Curl|이두||덤벨|w||ccurl
e53|케이블 푸시다운|Cable Pushdown|삼두||케이블|w|트라이셉스푸시다운|down
e54|로프 푸시다운|Rope Pushdown|삼두||케이블|w||down
e55|라잉 트라이셉스 익스텐션|Lying Triceps Extension|삼두||바벨|w|스컬크러셔|skull
e56|오버헤드 익스텐션|Overhead Extension|삼두||덤벨|w||ohext
e57|클로즈그립 벤치프레스|Close-grip Bench Press|삼두|가슴|바벨|w||bench
e58|덤벨 킥백|Dumbbell Kickback|삼두||덤벨|w||kick
e59|벤치 딥스|Bench Dips|삼두||맨몸|b||bdips
e60|바벨 스쿼트|Barbell Squat|하체|둔근|바벨|w|백스쿼트,스쿼트|squat
e61|프론트 스쿼트|Front Squat|하체|둔근|바벨|w||fsquat
e62|고블릿 스쿼트|Goblet Squat|하체|둔근|덤벨|w||fsquat
e63|스미스 스쿼트|Smith Squat|하체|둔근|스미스|w||squat
e64|핵 스쿼트|Hack Squat|하체||머신|w||hack
e65|레그프레스|Leg Press|하체|둔근|머신|w||legp
e66|레그 익스텐션|Leg Extension|하체||머신|w||lext
e67|레그컬|Leg Curl|하체||머신|w|라잉레그컬|lcurl
e68|시티드 레그컬|Seated Leg Curl|하체||머신|w||slcurl
e69|불가리안 스플릿 스쿼트|Bulgarian Split Squat|하체|둔근|덤벨|w||split
e70|덤벨 런지|Dumbbell Lunge|하체|둔근|덤벨|w||lunge
e71|맨몸 스쿼트|Air Squat|하체|둔근|맨몸|b||air
e72|워킹 런지|Walking Lunge|하체|둔근|맨몸|b||lunge
e73|스탠딩 카프 레이즈|Standing Calf Raise|하체||머신|w|종아리|calf
e74|시티드 카프 레이즈|Seated Calf Raise|하체||머신|w||scalf
e75|이너 타이|Hip Adduction|하체||머신|w|어덕션|add
e76|힙쓰러스트|Hip Thrust|둔근|하체|바벨|w|힙스러스트|thrust
e77|힙 어브덕션|Hip Abduction|둔근||머신|w|아웃타이|abd
e78|케이블 킥백|Cable Kickback|둔근||케이블|w||ckick
e79|글루트 브릿지|Glute Bridge|둔근||맨몸|b||bridge
e80|루마니안 데드리프트|Romanian Deadlift|둔근|하체,등|바벨|w|RDL|rdl
e81|크런치|Crunch|복부||맨몸|b||crunch
e82|케이블 크런치|Cable Crunch|복부||케이블|w||ccrunch
e83|레그 레이즈|Leg Raise|복부||맨몸|b||lraise
e84|행잉 레그 레이즈|Hanging Leg Raise|복부||맨몸|b||hlr
e85|러시안 트위스트|Russian Twist|복부||맨몸|b||twist
e86|싯업|Sit-up|복부||맨몸|b|윗몸일으키기|situp
e87|플랭크|Plank|복부||맨몸|t||plank
e88|사이드 플랭크|Side Plank|복부||맨몸|t||splank
e89|할로우 홀드|Hollow Hold|복부||맨몸|t||hollow
e90|행잉 홀드|Dead Hang|등||맨몸|t|데드행|hang
e91|데드리프트|Deadlift|전신|등,둔근|바벨|w|컨벤셔널|dead
e92|스모 데드리프트|Sumo Deadlift|전신|둔근|바벨|w||sumo
e93|파워 클린|Power Clean|전신||바벨|w||clean
e94|케틀벨 스윙|Kettlebell Swing|전신|둔근|케틀벨|w||swing
e95|쓰러스터|Thruster|전신||바벨|w||thr
e96|버피|Burpee|전신||맨몸|b||burpee
e97|마운틴 클라이머|Mountain Climber|전신||맨몸|t||climb
e98|러닝머신|Treadmill|유산소||머신|t|트레드밀,달리기|run
e99|실내 자전거|Stationary Bike|유산소||머신|t|사이클|bike
e100|로잉머신|Rowing Machine|유산소||머신|t||rower
e101|스텝밀|Stair Climber|유산소||머신|t|천국의계단|stair
e102|일립티컬|Elliptical|유산소||머신|t||ellip
e103|인클라인 스미스 프레스|Smith Incline Press|가슴|어깨,삼두|스미스|w|스미스인클라인|incline
e104|디클라인 스미스 프레스|Smith Decline Press|가슴|삼두|스미스|w||decline
e105|디클라인 덤벨 프레스|Decline Dumbbell Press|가슴|삼두|덤벨|w||decline
e106|인클라인 덤벨 플라이|Incline Dumbbell Fly|가슴|어깨|덤벨|w||flyE
e107|덤벨 풀오버|Dumbbell Pullover|가슴|등|덤벨|w||pover
e108|디클라인 체스트 프레스 머신|Decline Chest Press|가슴|삼두|머신|w||press
e109|로우 케이블 플라이|Low Cable Fly|가슴|어깨|케이블|w|로우투하이|lcross
e110|인클라인 푸시업|Incline Push-up|가슴|삼두|맨몸|b||ipush
e111|스미스 바벨 로우|Smith Row|등|이두|스미스|w|스미스로우|brow
e112|시티드 로우 머신|Machine Row|등|이두|머신|w||srow
e113|랫풀다운 머신|Pulldown Machine|등|이두|머신|w||lat
e114|원암 케이블 로우|One-arm Cable Row|등|이두|케이블|w||srow
e115|케틀벨 로우|Kettlebell Row|등|이두|케틀벨|w||orow
e116|랙 풀|Rack Pull|등|둔근|바벨|w||rack
e117|슈퍼맨|Superman|등|둔근|맨몸|b||super
e118|스미스 숄더 프레스|Smith Shoulder Press|어깨|삼두|스미스|w||sohp
e119|시티드 바벨 숄더 프레스|Seated Barbell Press|어깨|삼두|바벨|w||sohp
e120|푸시 프레스|Push Press|어깨|삼두,하체|바벨|w||ohp
e121|케틀벨 프레스|Kettlebell Press|어깨|삼두|케틀벨|w||ohp
e122|레터럴 레이즈 머신|Lateral Raise Machine|어깨||머신|w||latr
e123|케이블 프론트 레이즈|Cable Front Raise|어깨||케이블|w||frontr
e124|케이블 업라이트 로우|Cable Upright Row|어깨||케이블|w||upr
e125|이지바 프리처 컬|EZ-bar Preacher Curl|이두||바벨|w||pcurl
e126|암 컬 머신|Arm Curl Machine|이두||머신|w||pcurl
e127|케이블 해머 컬|Cable Hammer Curl|이두||케이블|w|로프컬|curl
e128|리버스 컬|Reverse Curl|이두||바벨|w||curl
e129|케이블 오버헤드 익스텐션|Cable Overhead Extension|삼두||케이블|w||ohext
e130|다이아몬드 푸시업|Diamond Push-up|삼두|가슴|맨몸|b|클로즈그립푸시업|push
e131|스미스 클로즈그립 프레스|Smith Close-grip Press|삼두|가슴|스미스|w||bench
e132|바벨 런지|Barbell Lunge|하체|둔근|바벨|w||blunge
e133|스미스 런지|Smith Lunge|하체|둔근|스미스|w||blunge
e134|스미스 카프 레이즈|Smith Calf Raise|하체||스미스|w||bcalf
e135|덤벨 스쿼트|Dumbbell Squat|하체|둔근|덤벨|w||dsq
e136|덤벨 스텝업|Dumbbell Step-up|하체|둔근|덤벨|w||step
e137|케틀벨 고블릿 스쿼트|Kettlebell Goblet Squat|하체|둔근|케틀벨|w||fsquat
e138|케틀벨 런지|Kettlebell Lunge|하체|둔근|케틀벨|w||lunge
e139|케틀벨 데드리프트|Kettlebell Deadlift|하체|둔근,등|케틀벨|w||dead
e140|브이 스쿼트|V-squat|하체|둔근|머신|w|파워스쿼트|hack
e141|월 싯|Wall Sit|하체||맨몸|t|벽스쿼트|wall
e142|스미스 힙쓰러스트|Smith Hip Thrust|둔근|하체|스미스|w|스미스힙스러스트|thrust
e143|힙쓰러스트 머신|Hip Thrust Machine|둔근|하체|머신|w|힙스러스트머신|thrust
e144|덤벨 루마니안 데드리프트|Dumbbell Romanian Deadlift|둔근|하체,등|덤벨|w|덤벨RDL|rdl
e145|굿모닝|Good Morning|둔근|하체,등|바벨|w||gm
e146|브이업|V-up|복부||맨몸|b||vup
e147|케이블 우드찹|Cable Woodchop|복부||케이블|w||chop
e148|케틀벨 스내치|Kettlebell Snatch|전신|어깨|케틀벨|w||snatch
e149|점핑 잭|Jumping Jack|유산소||맨몸|t|팔벌려뛰기|jack
"""

/** 화면에 나오는 순서. 부위별로 묶고 그 안에서는 추가한 순서 */
internal fun catalog(): List<Exercise> = CATALOG.trim().lines().map { line ->
    val (id, name, english, part, helpers) = line.split('|')
    val (equipment, type, aliases, motion) = line.split('|').drop(5)
    Exercise(
        id = id,
        name = name,
        english = english,
        part = bodyPart(part),
        helpers = helpers.names().map(::bodyPart),
        equipment = Equipment.entries.first { it.label == equipment },
        type = recordTypes.getValue(type),
        aliases = aliases.names(),
        motion = motion,
    )
}.sortedBy { it.part }

private fun String.names() = split(',').filter { it.isNotEmpty() }

private fun bodyPart(label: String) = BodyPart.entries.first { it.label == label }

private val recordTypes = mapOf(
    "w" to RecordType.Weight,
    "b" to RecordType.Bodyweight,
    "a" to RecordType.AddedWeight,
    "s" to RecordType.AssistedWeight,
    "t" to RecordType.Time,
)
