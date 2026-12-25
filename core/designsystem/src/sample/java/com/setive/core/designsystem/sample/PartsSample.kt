package com.setive.core.designsystem.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.EmptyState
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.FilterChips
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.MenuItem
import com.setive.core.designsystem.Notice
import com.setive.core.designsystem.OptionRow
import com.setive.core.designsystem.PictureTile
import com.setive.core.designsystem.PictureTiles
import com.setive.core.designsystem.Radius
import com.setive.core.designsystem.RadioMark
import com.setive.core.designsystem.RestPresets
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.Screen
import com.setive.core.designsystem.SearchInput
import com.setive.core.designsystem.SectionLink
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetBar
import com.setive.core.designsystem.SetBars
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Snackbar
import com.setive.core.designsystem.Switch
import com.setive.core.designsystem.TabBar
import com.setive.core.designsystem.TextInput
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.figure.EquipmentPicture
import com.setive.core.designsystem.figure.FigureSpec
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.loadOf
import com.setive.core.designsystem.figure.sideOf
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.rem
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment

private val bench = FigureSpec("bench", BodyPart.Chest, listOf(BodyPart.Triceps, BodyPart.Shoulders), Equipment.Barbell)
private val figures = listOf(
    bench,
    FigureSpec("flyE", BodyPart.Chest, equipment = Equipment.Dumbbell),
    FigureSpec("lat", BodyPart.Back, listOf(BodyPart.Biceps), Equipment.Cable),
    FigureSpec("squat", BodyPart.Legs, listOf(BodyPart.Glutes), Equipment.Barbell),
    FigureSpec("cross", BodyPart.Chest, equipment = Equipment.Cable),
    FigureSpec("run", BodyPart.Cardio, equipment = Equipment.Machine),
)

@Composable
private fun Section(content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().padding(vertical = 0.5.rem), content = content)

@Composable
private fun Wrap(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    WrapRow(modifier.fillMaxWidth().padding(vertical = 0.25.rem), gap = 0.375.rem, lineGap = 0.875.rem, vertical = Alignment.Top, content = content)

@Composable
private fun Sample(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem), content = content)

/** 버튼, 아이콘, 입력 칸의 견본. 견본의 순서는 프로토타입 쪽(prototype/test/ref-page.js)과 같음 */
@Composable
fun PartsSample() {
    val colors = LocalColors.current
    Screen(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar("종목 추가", {}) { IconButton(SetiveIcon.Plus, "추가", {}) }
            Sample {
                Section {
                    Wrap {
                        SetiveButton("저장", {})
                        SetiveButton("취소", {}, kind = ButtonKind.Secondary)
                        SetiveButton("삭제", {}, kind = ButtonKind.Danger)
                        SetiveButton("기록 삭제", {}, kind = ButtonKind.DangerOutline)
                        SetiveButton("나중에", {}, kind = ButtonKind.Text)
                        SetiveButton("버리기", {}, kind = ButtonKind.DangerText)
                        SetiveButton("저장", {}, kind = ButtonKind.Secondary, small = true)
                        SetiveButton("삭제", {}, kind = ButtonKind.DangerOutline, small = true)
                        SetiveButton("복원", {}, small = true, enabled = false)
                    }
                    SetiveButton("루틴 시작", {}, Modifier.fillMaxWidth(), icon = SetiveIcon.Play, filledIcon = true)
                }
                Section { Wrap { SetiveIcon.entries.forEach { Icon(it, colors.ink) } } }
                Section {
                    Spacer(Modifier.height(1.rem))
                    FieldLabel("종목 이름")
                    TextInput("", {}, "종목 이름", placeholder = "예: 랜드마인 프레스")
                    Spacer(Modifier.height(1.rem))
                    FieldLabel("루틴 이름")
                    TextInput("가슴·삼두", {}, "루틴 이름", errorText = "같은 이름의 종목이 이미 있습니다")
                    ErrorText("같은 이름의 종목이 이미 있습니다", Modifier.padding(top = 0.375.rem))
                    SearchInput("벤치", {}, "종목 이름, 영문, 줄임말", Modifier.padding(top = 0.5.rem))
                }
            }
        }
    }
}

/** 고르기, 안내, 목록의 견본 */
@Composable
fun ListsSample() {
    val colors = LocalColors.current
    Screen(Modifier.fillMaxSize()) {
        Sample {
            Section {
                FilterChips(listOf("전체", "가슴", "등", "하체"), 1, {})
                Segments(
                    listOf(Segment("시스템"), Segment("라이트", SetiveIcon.Sun, colors.sun), Segment("다크", SetiveIcon.Moon, colors.moon)),
                    1, {}, "테마",
                )
                Segments(listOf(Segment("본 세트"), Segment("워밍업"), Segment("드롭 세트", enabled = false)), 0, {}, "세트 종류", Modifier.padding(top = 0.5.rem), full = true)
                WrapRow(Modifier.padding(top = 0.5.rem).fillMaxWidth().padding(vertical = 0.25.rem), gap = 0.375.rem, lineGap = 0.875.rem) {
                    Switch(true, {}, "켜짐")
                    Switch(false, {}, "꺼짐")
                    Switch(false, {}, "사용 불가", enabled = false)
                    RadioMark(true)
                    RadioMark(false)
                }
            }
            Section {
                Notice("알림이 꺼져 있습니다", "다른 앱에서 남은 시간을 볼 수 없습니다.", "허용", {}, onClose = {})
                Spacer(Modifier.height(0.5.rem))
                Notice("기록을 불러오지 못했습니다", "다른 기능은 그대로 쓸 수 있습니다.", "다시 시도", {}, bad = true)
                EmptyState("아직 루틴이 없습니다", "자주 하는 종목을 묶어 한 번에 시작합니다.", "루틴 만들기", {})
            }
            Section {
                SectionLink("최근 운동", "전체", {})
                Rows(listOf(0, 1)) {
                    if (it == 0) {
                        OptionRow("내 종목", value = "3개", onClick = {})
                    } else {
                        OptionRow("자동 휴식", note = "세트를 완료하면 휴식을 시작합니다.") { Switch(true, {}, "자동 휴식") }
                    }
                }
                SectionTitle("부위", note = "최대 3개")
                RestPresets({}, selected = 90)
            }
        }
    }
}

/** 세트 막대의 견본 */
@Composable
fun BarsSample() = Screen(Modifier.fillMaxSize()) { Sample { Section { Bars() } } }

/** 동작 그림, 근육 지도, 기구 그림의 견본 */
@Composable
fun PicturesSample() = Screen(Modifier.fillMaxSize()) { Sample { Section { Pictures() } } }

@Composable
private fun Bars() {
    val colors = LocalColors.current
    fun label(weight: Int, reps: Int) = buildAnnotatedString {
        colored("${weight}kg", colors.weight)
        append(" × ")
        colored("$reps", colors.reps)
    }
    SetBars(
        listOf(
            SetBar(label(40, 10), 400 / 600f, kind = "워밍업"),
            SetBar(label(60, 10), 1f, 480 / 600f),
            SetBar(label(70, 8), 560 / 600f, 520 / 600f),
            SetBar(label(80, 5), 400 / 600f),
        ),
    )
}

@Composable
private fun Pictures() {
    val box = Modifier.fillMaxWidth().background(LocalColors.current.tile, RoundedCornerShape(Radius.large.fixed)).padding(1.25.rem, 1.rem)
    val load = mapOf(BodyPart.Chest to 1.0, BodyPart.Triceps to 0.5, BodyPart.Shoulders to 0.5)
    if (LocalFit.current == Fit.Tiny) {
        Column(box, verticalArrangement = Arrangement.spacedBy(1.rem)) {
            MotionFigure(bench, Modifier.fillMaxWidth().aspectRatio(1f), moving = true)
            BodyMap(load, Modifier.fillMaxWidth())
        }
    } else {
        Row(box, horizontalArrangement = Arrangement.spacedBy(1.rem), verticalAlignment = Alignment.CenterVertically) {
            MotionFigure(bench, Modifier.weight(1.5f).aspectRatio(1f), moving = true)
            BodyMap(load, Modifier.weight(1f))
        }
    }
    Wrap(Modifier.padding(top = 0.5.rem)) { figures.forEach { FigureFrame { MotionFigure(it) } } }
    PictureTiles(Equipment.entries) { item ->
        PictureTile(item.label, item == Equipment.Dumbbell, {}, pictureHeight = 2.5.rem) { EquipmentPicture(item) }
    }
    PictureTiles(BodyPart.entries.take(4)) { part ->
        PictureTile(part.label, part == BodyPart.Chest, {}) { BodyMap(loadOf(part), side = sideOf(part)) }
    }
}

private val systemBar @Composable get() = WindowInsets(bottom = 44.fixed)

@Composable
fun ConfirmSample() = Screen(Modifier.fillMaxSize()) {
    BottomSheet("이 기록을 삭제하시겠습니까?", {}, body = "12월 24일 가슴·삼두 · 12세트", insets = systemBar) {
        SheetActions {
            SetiveButton("삭제", {}, Modifier.fillMaxWidth(), ButtonKind.Danger)
            SetiveButton("취소", {}, Modifier.fillMaxWidth(), ButtonKind.Text)
        }
    }
}

@Composable
fun MenuSample() = Screen(Modifier.fillMaxSize()) {
    BottomSheet("바벨 벤치프레스", {}, insets = systemBar) {
        MenuItem(SetiveIcon.Timer, "휴식 시간", {})
        MenuItem(SetiveIcon.Edit, "메모", {})
        MenuItem(SetiveIcon.Up, "위로 이동", {}, enabled = false)
        MenuItem(SetiveIcon.Delete, "종목 삭제", {}, danger = true)
    }
}

@Composable
fun SnackSample() = Screen(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
        Box(Modifier.zIndex(1f).padding(0.75.rem)) { Snackbar("기록을 삭제했습니다", action = "되돌리기") }
        TabBar(mainTabs, 0, {}, insets = WindowInsets(0.dp))
    }
}
