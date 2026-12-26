# Setive — 에이전트 작업 규칙
운동 세트와 휴식 시간을 휴대폰 안에만 기록하는 Android 앱 · 설계 이유와 결정 기록: `Setive_Android_구현명세.md`, 기능 기준: `Setive_Android_최종기획안.md`
Source of Truth: `settings.gradle.kts`, `gradle/libs.versions.toml`, `build-logic/` · 이 문서는 사용자 승인을 받아서만 개정한다.

## 1. 명령
JDK 21로 실행한다. PowerShell에서는 `.\gradlew.bat`을 쓴다. 무엇을 실행할지는 §8에서 고르고, 필요한 작업은 한 명령에 잇는다.
- 설치: 없음. Gradle이 의존성을 받는다
- 실행: `./gradlew :app:assembleDebug`로 만든 APK를 에뮬레이터에 설치
- 프로토타입 점검: `bash prototype/test/all.sh`, 기준 그림: `node prototype/test/ref.mjs prototype/baseline/screens`
- 테스트(고른 것만): `./gradlew :app:testDebugUnitTest --tests "*.SettingsScreensTest"`. 이름이 여러 개면 --tests를 반복
- 테스트(모듈): `./gradlew :core:domain:test`, `./gradlew :core:data:testDebugUnitTest`, `./gradlew :core:designsystem:testDebugUnitTest`
- 정적 검사: `./gradlew :app:lintDebug`. 다른 Android 모듈도 같은 형식이며 `core/domain`에는 없다. 시험 코드도 검사한다
- 전체 시험: `./gradlew test lintDebug :app:assembleDebug --continue`

| 화면·기능 | `:app:testDebugUnitTest`의 시험 이름 |
|---|---|
| 홈 / 휴식 타이머 | HomeScreensTest / TimerScreensTest |
| 운동 기록 | WorkoutScreensTest, WorkoutTypesTest, SheetScreensTest, LateFinishTest |
| 루틴으로 시작, 종목 고르기, 운동 요약 | ListScreensTest, HealthFlowTest(검색 버튼) |
| 시간형 운동 타이머, 준비 시간, `core/timer` | TimedSetScreensTest, PrepareScreensTest, TimedSetFlowTest, TimedSetTimerTest, PrepareTimeTest |
| 루틴 | RoutineScreensTest, EditSheetsTest |
| 종목 | ExerciseScreensTest, ExerciseListsTest, ExerciseFormTest, EditSheetsTest |
| 기록, 통계 | RecordsScreensTest, RecordScreensTest |
| 지난 운동 추가, 날짜·시간 수정 | PastWorkoutScreensTest, PastWorkoutFlowTest |
| 설정, 원판 / 백업 | SettingsScreensTest, EditSheetsTest, PrepareTimeTest / BackupTest |
| 건강 데이터 설정·연결 | HealthSettingsTest, HealthFlowTest |
| 체중, 실제 중량 | WeightScreensTest, ExerciseScreensTest, HealthFlowTest |
| 도움말, 약관, 복원·삭제 창 | DocumentScreensTest |

## 2. 구조 지도
역할 이름으로 판단한다. 폴더 이름으로 역할을 추측하지 않는다.

| 역할 | 경로 | 들어가는 것 |
|---|---|---|
| 진입 | `feature/` | 화면과 ViewModel. 사용자 조작을 받아 유스케이스·포트를 호출 |
| 유스케이스 | `core/domain/src/main/kotlin/com/setive/core/domain/workout/WorkoutSession.kt`, `core/domain/src/main/kotlin/com/setive/core/domain/workout/RecordEditor.kt`, `core/domain/src/main/kotlin/com/setive/core/domain/health/Health.kt` | 진행 중인 운동, 기록·루틴·종목 수정, 건강 데이터 연결·읽기의 흐름 조율 |
| 도메인 | `core/domain/` | 타이머·신기록·원판·통계 계산과 모델. Android 코드 없음 |
| 포트 | `core/domain/` 안의 `RecordStore`, `RecordFormat`, `AutoBackup`, `TimerController`, `TimerStorage`, `HealthSource` | 저장·백업·타이머·건강 데이터 인터페이스 |
| 인프라 | `core/data/`, `core/timer/` | Room·설정 저장·백업 파일·Health Connect 읽기 / 정확한 알람·알림·알림 버튼 수신 |
| 조립 | `app/`, `core/data/src/main/kotlin/com/setive/core/data/DataModule.kt`, `core/timer/src/main/java/com/setive/core/timer/TimerModule.kt` | 앱 시작점, 화면 이동, 작은 창, 불러오는 중 화면, Health Connect가 여는 개인정보 화면, Hilt 연결 |
| 공유 | `core/designsystem/` | 색·글꼴·공통 부품, 사람 모형, 동작 그림 |
| 테스트 | `app/src/test/`, `core/data/src/test/`, `core/designsystem/src/test/`, `core/domain/src/test/` | 화면·흐름은 `app`, 규칙·저장은 `core`. 테스트 대역은 `core/data/src/prototype/` |

## 3. 의존 규칙
규칙은 §2의 역할 이름으로 적는다. 경로는 §2에만 둔다.
- [강제] (R1) 모듈 사이의 의존은 진입 → 유스케이스 → 도메인 방향으로만 흐른다. 인프라는 포트를 구현하고 서로 참조하지 않으며, 도메인·포트는 진입·인프라·조립을 import하지 않는다. 공유는 도메인을 참조할 수 있다. 모듈 의존성에 없는 참조는 컴파일되지 않으므로 `build.gradle.kts`에 이를 어기는 의존성을 추가하지 않는다.
- [목표] (R2) 파일·DB·알람 접근과 현재 시각 읽기는 인프라와 조립에서만 한다. 시각이 필요한 코드는 `Clock`이나 시각 값을 받는다.
- [목표] (R3) 구현체 생성과 연결은 조립에서만 한다. 그 밖의 코드는 협력자를 생성자(또는 DI)로 받는다.
- [목표] (R4) 진입 코드는 입력 검증 → 유스케이스(또는 포트) 호출 → 출력 변환만 한다. 규칙과 계산을 두지 않는다.
- [강제] (R5) 화면 모듈끼리는 참조하지 않는다. 화면 사이의 이동은 조립이 연결한다.

## 4. 무엇을 어디에
| 넣을 것 | 위치 |
|---|---|
| 앱에 들어 있는 종목 | `core/data/src/main/kotlin/com/setive/core/data/Catalog.kt`의 목록 끝. 기존 번호는 바꾸거나 다시 쓰지 않음 |
| DB 구조 변경 | `core/data/src/main/kotlin/com/setive/core/data/db/RecordDatabase.kt`의 버전과 이전 코드, `core/data/schemas/` |
| 백업 항목 | `core/data/src/main/kotlin/com/setive/core/data/BackupJson.kt`. 항목이 없는 예전 백업도 읽게 함. 기록의 형식이 틀리면 파일 전체를 거부하고 `BackupJsonTest`에 잘못된 값 시험을 추가 |
| 건강 데이터 항목 | `core/domain/src/main/kotlin/com/setive/core/domain/health/HealthSource.kt`, `core/data/src/main/kotlin/com/setive/core/data/HealthConnectSource.kt`, `core/data/src/main/AndroidManifest.xml`. 세 곳을 함께 변경 |
| 설정 항목 | `feature/settings/src/main/kotlin/com/setive/feature/settings/SettingsPages.kt`의 해당 하위 화면. 첫 화면에는 지금 값의 요약만 표시 |
| 색·글꼴·공통 부품 | `core/designsystem/` |
| 화면 기준 | `prototype/src/`. 고친 뒤 `outputs/setive-prototype.html`을 다시 만듦 |
| 화면 대조 결과 | `docs/prototype-sync.md` |

## 5. 새 기능 레시피
- [목표] (R8) 작업 전에 관련 코드의 책임·의존성·기존 관례를 확인하고 아래 순서를 따른다. 일반적인 모범 사례를 이유로 현재 구조를 일괄 교체하지 않는다.
1. 화면이 바뀌면 프로토타입을 먼저 고치고 기준 그림을 다시 만듦
2. 도메인 모델과 규칙, 필요한 포트(R7)와 유스케이스
3. 인프라 구현(저장, 백업, 알람·알림)
4. 공통 부품과 화면
5. 조립에서 연결
6. 테스트: 도메인은 I/O 없이, 화면은 기준 그림과 비교
7. 도움말 문구와 구현 명세의 결과 갱신

## 6. 알려진 예외
- [목표] (R9) 아래 예외는 늘리지 않는다. 수정하는 파일에 예외가 있어도 요청 범위 밖이면 고치지 않고 별도 작업으로 제안한다. 예외 추가는 §9에 따라 승인받는다.

| 규칙 | 파일 | 사유 |
|---|---|---|
| R2 | `core/domain/src/main/kotlin/com/setive/core/domain/workout/Workout.kt` | 새 번호를 현재 시각으로 만듦 |
| R2 | `feature/settings/src/main/kotlin/com/setive/feature/settings/BackupViewModel.kt` | 사용자가 고른 백업 파일을 직접 읽고 씀 |

## 7. 하지 말 것
- [목표] (R7) 인터페이스·유스케이스·모듈·공통 컴포넌트는 구현이 2개 이상이거나 테스트 대역이 실제로 필요할 때만 만들고, 추가할 때는 해결할 문제(현재의 결합, 중복, 테스트 어려움, 변경 영향)를 밝힌다.
- [목표] (R11) 요청된 구현에 필요한 변경만 한다. 더 큰 리팩터링이 유익해 보여도 요청 범위 밖이면 같은 변경에 섞지 않고 먼저 제안으로 분리한다.
- 화면 모듈의 `api`/`impl` 분리와 단순 조회·저장용 UseCase를 만들지 않는다. DI는 Hilt만 쓴다.
- 회원가입, 소셜, AI 추천, 식단, 서버, RPE를 만들지 않는다. 인터넷 권한을 추가하지 않는다.
- 앱 문구에 "~요"를 쓰지 않는다. "~니다"로 끝낸다.
- 연결된 휴대폰의 `com.setive.app`과 운동 기록은 시험에 쓰지 않는다. 에뮬레이터나 다른 앱 ID를 쓴다.
- 진행 중인 운동을 바꾸는 조작은 `WorkoutSession`을 거친다. 화면 없이 알람만 울려도 세트를 완료해야 한다.
- `prototype/`은 Git에 없다. 이 폴더가 없으면 화면 비교 시험을 실행할 수 없으므로 통과로 보고하지 않는다.
- 건강 데이터는 읽기만 한다. 쓰기 권한을 추가하지 않고, 읽은 값을 저장·백업하거나 로그에 남기지 않는다. 사용자가 기록에 직접 넣은 워치 운동 값과 다시 알리지 않을 운동의 시작 시각만 저장한다.
- 체중과 워치 운동을 볼륨·신기록 계산에 넣지 않는다. 건강 데이터를 읽지 못해도 기록과 타이머는 동작해야 한다.
- 고유 함정: 건강 데이터 권한을 두 번 거절하면 휴대폰이 권한 창을 다시 열지 않는다. 허용할 곳을 안내한다.
- 프로젝트 고유 함정: (사람이 작성)

## 8. 완료 조건
- 바뀐 부분에 해당하는 검증만 실행해 통과한다. 시험 코드를 고쳤으면 그 모듈의 Lint도 실행한다.
- 공통 부품이나 화면 이동 경로를 바꾸면 그것을 쓰는 화면의 시험을 모두 실행한다.

| 변경 종류 | 실행할 것 |
|---|---|
| 문서 | 없음 |
| 문구, 색, 작은 화면 | 해당 화면 시험 + 바뀐 모듈 Lint |
| 기능 추가, 버그 수정 | 해당 화면·동작 시험 + 바뀐 모듈 시험·Lint. 알림·작은 창은 에뮬레이터 확인 |
| 기록 저장 형식, 백업, 타이머 핵심(`core/timer`, `core/domain`의 타이머 계산) | 위와 같음 + 병합 직전 전체 시험 1회 |
| Play 출시 전 | 전체 시험 + 실기기 확인 |

- 전체 시험이 실패하면 고친 뒤 실패한 시험과 바뀐 모듈만 다시 실행한다. 전체 시험을 실행한 이유를 보고에 적는다.
- 새 도메인 규칙에는 I/O 없는 단위 테스트가 있다.
- §2·§4에 없는 위치에 파일을 만들지 않았다.
- 모듈·의존성·명령·경로를 바꿨다면 AGENTS.md를 직접 고치지 않고 `/agents-md`로 개정을 요청한다.

## 9. 멈추고 물어볼 때
- [목표] (R10) §2에 없는 역할·위치나 새 계층·모듈이 필요하면 구현 전에 멈추고 보고한다.
- [목표] (R12) 설계나 리팩터링을 제안할 때는 어떤 책임·의존성이 어떻게 달라지는지와 어떤 테스트로 동작 보존을 확인할지를 함께 제시한다.
- 새 외부 의존성(라이브러리, 서비스)이나 앱 권한을 추가할 때
- DB 구조, 백업 형식, 저장된 타이머 값을 바꿀 때
- §6 예외를 추가할 때
- 데이터 삭제처럼 되돌릴 수 없는 작업을 할 때
- Play 출시 준비(서명 키, 스토어 등록, 앱 ID 확정)는 사용자가 요청하기 전에 시작하지 않는다
