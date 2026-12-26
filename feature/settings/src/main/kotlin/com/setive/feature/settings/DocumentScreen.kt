package com.setive.feature.settings

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import com.setive.core.designsystem.ActionBar
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.MainTopBar
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import kotlin.math.roundToInt

enum class Document(val title: String) {
    Help("도움말"),
    Privacy("개인정보 처리방침"),
    Licenses("오픈소스 라이선스"),
    Terms("이용 안내"),
    Apache("Apache License 2.0"),
    PretendardFont("Pretendard 라이선스"),
    DinishFont("DINish 라이선스"),
}

/** 도움말과 안내 문서. [startAt]이 있으면 그 제목부터 보여 줌 */
@Composable
fun DocumentScreen(document: Document, onOpen: (Document) -> Unit, onClose: () -> Unit, startAt: String? = null) {
    Column(Modifier.fillMaxSize()) {
        MainTopBar(document.title) { IconButton(SetiveIcon.Close, "닫기", onClose) }
        val body = Modifier.weight(1f)
        val space = PaddingValues(start = Gutter, end = Gutter, bottom = 1.5.rem)
        when (document) {
            Document.Help -> Chapters(HELP, dated = false, body, space, startAt)
            Document.Privacy -> Chapters(PRIVACY, dated = true, body, space)
            Document.Terms -> Chapters(TERMS, dated = true, body, space)
            Document.Licenses -> Column(body.verticalScroll(rememberScrollState()).padding(space)) { Licenses(onOpen) }
            Document.Apache -> LongText(R.raw.apache_2_0, body, space)
            Document.PretendardFont -> LongText(R.raw.ofl_pretendard, body, space)
            Document.DinishFont -> LongText(R.raw.ofl_dinish, body, space)
        }
        ActionBar { SetiveButton("확인", onClose, Modifier.weight(1f)) }
    }
}

private class Chapter(val title: String, vararg val lines: String)

@Composable
private fun Chapters(chapters: List<Chapter>, dated: Boolean, modifier: Modifier, space: PaddingValues, startAt: String? = null) {
    val colors = LocalColors.current
    val scroll = rememberScrollState()
    var top by remember { mutableIntStateOf(0) }
    var moved by rememberSaveable { mutableStateOf(startAt == null) }
    LaunchedEffect(top) {
        if (moved || top == 0) return@LaunchedEffect
        scroll.scrollTo(top)
        moved = true
    }
    Column(modifier.verticalScroll(scroll).padding(space)) {
        chapters.forEachIndexed { i, chapter ->
            Txt(chapter.title, textStyle(1.0625, 700), Modifier.onPlaced { if (chapter.title == startAt) top = it.positionInParent().y.toInt() }.padding(top = if (i == 0) 0.25.rem else 1.5.rem, bottom = 0.375.rem).semantics { heading() })
            val style = textStyle(lineHeight = 1.55)
            if (chapter.lines.size == 1) {
                Txt(chapter.lines.single(), style)
            } else {
                Lines(1.55.rem) {
                    chapter.lines.forEach { line ->
                        val size = 0.3125.rem
                        val left = 0.125.rem
                        val top = 0.65.rem
                        Txt(
                            line, style,
                            Modifier
                                .drawBehind { drawCircle(colors.control, size.toPx() / 2, Offset(left.toPx() + size.toPx() / 2, top.toPx() + size.toPx() / 2)) }
                                .padding(start = 0.875.rem),
                        )
                    }
                }
            }
        }
        if (dated) Txt("시행일 2026년 12월 26일", textStyle(0.875, lineHeight = 1.55), Modifier.padding(top = 1.75.rem), color = colors.ink3)
    }
}

/** 여러 글을 줄 간격에 맞춰 이어 놓음. 글마다 높이를 반올림한 오차가 쌓이지 않게 함 */
@Composable
private fun Lines(line: Dp, content: @Composable () -> Unit) = Layout(content) { items, constraints ->
    val pitch = line.toPx()
    val placed = items.map { it.measure(constraints.copy(minHeight = 0)) }
    val tops = placed.runningFold(0f) { y, item -> y + (item.height / pitch).roundToInt() * pitch }
    layout(constraints.maxWidth, tops.last().roundToInt()) { placed.zip(tops) { item, y -> item.placeRelative(0, y.roundToInt()) } }
}

/** 줄 단위로 나눠 보이는 만큼만 그림 */
@Composable
private fun LongText(@RawRes id: Int, modifier: Modifier, space: PaddingValues) {
    val resources = LocalResources.current
    val blocks = remember(id) { resources.openRawResource(id).bufferedReader().use { it.readText() }.trim().split(Regex("\\n\\s*\\n")).map { it.trimIndent().replace(Regex("\\n\\s*"), " ") } }
    LazyColumn(modifier, contentPadding = space, verticalArrangement = Arrangement.spacedBy(0.75.rem)) {
        items(blocks) { Txt(it, textStyle(0.875, lineHeight = 1.5)) }
    }
}

private class License(val name: String, val owner: String, val use: String, val full: Document = Document.Apache) {
    val label get() = if (full == Document.Apache) "Apache 2.0" else "OFL 1.1"
}

private const val ANDROID = "The Android Open Source Project"
private const val JETBRAINS = "JetBrains s.r.o."

private val LICENSES = listOf(
    License("Kotlin", JETBRAINS, "앱을 만든 언어입니다."),
    License("Jetpack Compose", ANDROID, "화면을 그립니다."),
    License("AndroidX Core · Activity", ANDROID, "알림과 화면을 휴대폰에 맞춥니다."),
    License("AndroidX Room", ANDROID, "운동 기록을 저장합니다."),
    License("AndroidX Lifecycle", ANDROID, "화면 상태를 유지합니다."),
    License("AndroidX Health Connect", ANDROID, "걸음수와 워치 운동을 읽습니다."),
    License("Hilt · Dagger", "Google LLC", "앱의 부품을 연결합니다."),
    License("kotlinx.coroutines", JETBRAINS, "타이머와 저장 작업을 처리합니다."),
    License("Pretendard", "© 2021 Kil Hyung-jin", "글자에 쓰는 글꼴입니다.", Document.PretendardFont),
    License("DINish", "© 2021 The DINish Project Authors", "숫자에 쓰는 글꼴입니다.", Document.DinishFont),
)

@Composable
private fun Licenses(onOpen: (Document) -> Unit) {
    val colors = LocalColors.current
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    Rows(LICENSES) { license ->
        val on = open == license.name
        Column {
            WrapRow(
                Modifier
                    .fillMaxWidth()
                    .press(RectangleShape) { open = license.name.takeUnless { on } }
                    .semantics { stateDescription = if (on) "펼침" else "접힘" }
                    .heightIn(min = 3.5.rem)
                    .padding(vertical = 0.5.rem),
                gap = 0.75.rem, lineGap = 0.rem,
            ) {
                Txt(license.name, textStyle(1.0, 700, 1.35), Modifier.grow())
                Txt(license.label, textStyle(), color = colors.ink2)
                Icon(if (on) SetiveIcon.Down else SetiveIcon.Right, colors.ink, Modifier.outdent())
            }
            if (on) {
                Txt("${license.owner}\n${license.use}", textStyle(lineHeight = 1.55), color = colors.ink2)
                SetiveButton("라이선스 전문 보기", { onOpen(license.full) }, Modifier.outdent(end = 0.rem, start = 0.625.rem).padding(bottom = 0.25.rem), ButtonKind.Text)
            }
        }
    }
}

private val HELP = listOf(
    Chapter(
        "운동 시작",
        "홈에서 운동 시작을 누르면 운동 시간이 바로 올라갑니다.",
        "같은 화면에서 종목을 골라 세트를 기록합니다.",
    ),
    Chapter(
        "세트 기록",
        "중량과 횟수를 확인하고 오른쪽 체크를 누릅니다.",
        "세트는 1세트부터 차례로 완료합니다.",
        "지난 기록이 있으면 값이 미리 채워집니다.",
        "플랭크처럼 시간으로 기록하는 종목은 시작을 누르면 준비 시간이 지난 뒤부터 재고, 목표 시간이 되면 자동으로 완료합니다. 준비 시간은 설정에서 바꿀 수 있습니다.",
        "세트 번호를 누르면 워밍업이나 드롭 세트로 바꾸고 복사하거나 삭제할 수 있습니다.",
        "바벨과 스미스 종목은 원판을 누르면 한쪽에 끼울 원판을 계산합니다.",
    ),
    Chapter(
        "휴식 타이머",
        "세트를 완료하면 자동으로 시작합니다.",
        "휴식 중에 15초씩 줄이거나 늘릴 수 있습니다.",
        "다른 앱에서는 알림이나 작은 창으로 확인합니다.",
    ),
    Chapter(
        "루틴",
        "자주 하는 종목과 목표를 묶어 한 번에 시작합니다.",
        "운동을 끝낸 뒤 그대로 루틴으로 저장할 수 있습니다.",
    ),
    Chapter(
        "기록과 통계",
        "날짜별 기록은 캘린더에, 기간과 부위별 합계는 통계에 있습니다.",
        "워밍업은 세트 수와 볼륨에 넣지 않고, 드롭 세트는 앞 세트와 묶어 1세트로 셉니다.",
        "종목을 누르면 최고 중량과 볼륨의 변화를 그래프로 볼 수 있습니다.",
        "앱을 켜지 못한 날의 운동은 캘린더에서 날짜를 고른 뒤 운동 추가로 기록합니다.",
        "잘못 남은 날짜와 시간은 기록 수정에서 바꿀 수 있습니다.",
    ),
    Chapter(
        "체중",
        "설정의 체중에서 체중 기록을 누르거나 캘린더에서 날짜를 골라 하루에 하나씩 기록합니다.",
        "풀업과 딥스에는 체중을 더한 실제 중량을 함께 표시합니다. 운동한 날과 30일 안에 잰 체중으로 계산하며 볼륨과 신기록은 바뀌지 않습니다.",
        "건강 데이터를 연결하면 Health Connect에 있는 체중도 함께 표시합니다. 같은 날에는 직접 기록한 값을 씁니다.",
    ),
    Chapter(
        "건강 데이터",
        "설정의 건강 데이터에서 워치·걸음수를 켜면 걸음수, 워치에서 한 운동, 심박수, 체중, 수면을 기록에 함께 표시합니다.",
        "갤럭시 워치나 핏의 기록은 Samsung Health를 거쳐 들어옵니다. Samsung Health 설정의 Health Connect에서 표시할 항목을 허용해야 합니다.",
        "새 기록이 보이지 않으면 Samsung Health 홈 화면을 아래로 당겨 워치와 맞춥니다. 처음 연결하면 표시까지 하루쯤 걸릴 수 있습니다.",
        "워치에서 한 운동은 세트, 볼륨, 신기록에 넣지 않고, 같은 시간에 Setive로 기록한 운동은 한 번만 표시합니다.",
        "칼로리는 워치에서도 운동을 시작한 기록에만 표시합니다.",
        "워치에만 있는 근력 운동은 홈에서 기록 추가를 눌러 종목과 세트를 넣을 수 있습니다.",
    ),
    Chapter(
        "백업",
        "설정에서 자동 백업을 켜면 운동을 끝낼 때와 앱을 벗어날 때 고른 폴더에 저장합니다.",
        "폴더는 문서 안에 새로 만들어 고르는 것이 좋습니다. 다운로드 폴더는 고를 수 없는 휴대폰이 있습니다.",
        "자동 백업 파일은 하루에 하나씩, 최근 7개까지 보관합니다.",
        "휴대폰을 바꾸면 백업에서 복원을 눌러 저장한 파일을 고릅니다.",
    ),
)

private val PRIVACY = listOf(
    Chapter(
        "한눈에 보기",
        "회원가입이 없습니다.",
        "기록은 이 휴대폰에만 저장합니다.",
        "기록을 외부로 보내지 않습니다.",
    ),
    Chapter(
        "보관 정보",
        "운동 기록과 메모",
        "직접 기록한 체중",
        "루틴과 직접 만든 종목",
        "앱 설정",
    ),
    Chapter(
        "연결하는 곳",
        "건강 데이터를 켜면 휴대폰의 Health Connect에서 걸음수, 운동, 거리, 속도, 칼로리, 최대산소섭취량, 심박수, 체중, 체지방, 수면 중 허용한 항목을 읽습니다. 기본으로 꺼져 있습니다.",
        "읽은 건강 데이터는 화면에 표시하는 데만 쓰고 저장하거나 외부로 보내지 않습니다. 워치 기록으로 채운 운동 날짜와 시간만 운동 기록에 저장합니다.",
        "안내를 닫거나 기록을 삭제한 워치 운동은 다시 알리지 않도록 시작 시각만 이 휴대폰에 저장합니다. 모든 기록을 삭제하면 함께 지웁니다.",
        "백업 파일은 직접 고른 곳에만 저장합니다. 파일에는 운동 기록, 메모, 직접 기록한 체중이 들어 있습니다.",
        "자동 백업은 기본으로 꺼져 있습니다. 켜면 고른 폴더에 자동으로 저장합니다.",
    ),
    Chapter(
        "사용하는 권한",
        "알림: 남은 휴식 시간과 운동 시간, 종료를 알립니다.",
        "진동: 휴식과 운동 시간의 종료를 알립니다.",
        "알람 및 리마인더: 화면이 꺼져 있어도 제시간에 알립니다.",
        "건강 데이터: 허용한 항목만 읽습니다. 연결하기 30일보다 전의 정보는 따로 허용해야 읽습니다.",
        "허용하지 않아도 기록과 앱 안의 타이머는 쓸 수 있습니다.",
    ),
    Chapter(
        "정보 지우기",
        "설정의 모든 기록에서 삭제를 누르면 기록과 설정을 지웁니다.",
        "앱을 삭제하면 휴대폰에 저장한 정보도 삭제됩니다.",
        "따로 저장한 백업 파일은 자동 백업 파일을 포함해 직접 삭제해야 합니다.",
        "Health Connect에 있는 정보는 지우지 않습니다.",
    ),
)

private val TERMS = listOf(
    Chapter(
        "휴식 시간",
        "기본 휴식 시간은 운동 처방이 아닙니다.",
        "몸 상태에 맞게 바꿀 수 있습니다.",
    ),
    Chapter(
        "동작 그림",
        "동작을 알아보기 위한 단순한 그림입니다.",
        "정확한 자세는 전문가에게 확인해야 합니다.",
    ),
    Chapter(
        "알림",
        "휴대폰의 절전 상태나 무음 설정에 따라 늦거나 들리지 않을 수 있습니다.",
    ),
    Chapter(
        "기록 보관",
        "앱을 삭제하거나 휴대폰을 바꾸면 기록이 옮겨지지 않습니다.",
        "바꾸기 전에 백업 파일을 저장해야 합니다.",
    ),
    Chapter(
        "건강",
        "통증이나 어지러움이 있으면 운동을 멈춰야 합니다.",
        "심박수, 칼로리, 최대산소섭취량은 워치가 잰 참고값입니다.",
    ),
)

