package com.setive.core.designsystem.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.buildAnnotatedString
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Hero
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.MainTopBar
import com.setive.core.designsystem.PictureRow
import com.setive.core.designsystem.RecordRow
import com.setive.core.designsystem.RestPresets
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.Screen
import com.setive.core.designsystem.SectionLink
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.StartButton
import com.setive.core.designsystem.TabBar
import com.setive.core.designsystem.TabItem
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.fixed
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.mapPictureWidth
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.BodyPart.Abs
import com.setive.core.domain.exercise.BodyPart.Back
import com.setive.core.domain.exercise.BodyPart.Biceps
import com.setive.core.domain.exercise.BodyPart.Chest
import com.setive.core.domain.exercise.BodyPart.Glutes
import com.setive.core.domain.exercise.BodyPart.Legs
import com.setive.core.domain.exercise.BodyPart.Shoulders
import com.setive.core.domain.exercise.BodyPart.Triceps

private class Routine(val name: String, val note: String, val load: Map<BodyPart, Double>)
private class Record(val name: String, val date: String, val time: String, val sets: String, val bars: List<List<Int>>)

/* 프로토타입의 예시 기록을 2026년 12월 24일 21시에 열었을 때의 값 */
private val trained = setOf(0, 2)
private const val TODAY = 4
private val next = Routine("가슴·삼두", "6일 전\n5종목 · 14세트", mapOf(Chest to 1.0, Triceps to 0.667, Shoulders to 0.333, Abs to 0.222))
private val others = listOf(
    Routine("등·이두", "4일 전 · 5종목 · 14세트", mapOf(Back to 1.0, Glutes to 0.143, Biceps to 0.619)),
    Routine("하체·어깨", "2일 전 · 5종목 · 14세트", mapOf(Legs to 1.0, Glutes to 0.375, Shoulders to 0.75, Triceps to 0.1875)),
)
private val records = listOf(
    Record("하체·어깨", "12월 22일 화", "52분", "14세트", listOf(listOf(100, 100, 75), listOf(100, 100, 83), listOf(100, 100), listOf(100, 100, 75), listOf(100, 100, 80))),
    Record("등·이두", "12월 20일 일", "57분", "14세트", listOf(listOf(100, 100, 100), listOf(100, 80, 80), listOf(100, 83, 83), listOf(100, 100, 83), listOf(100, 83))),
    Record("가슴·삼두", "12월 18일 금", "1시간 2분", "14세트", listOf(listOf(100, 83, 75), listOf(100, 100, 80), listOf(100, 100, 75), listOf(100, 80, 80, 48), listOf(100, 75))),
    Record("하체·어깨", "12월 15일 화", "1시간 7분", "14세트", listOf(listOf(100, 100, 63), listOf(100, 100, 75), listOf(100, 92), listOf(88, 100, 75), listOf(100, 100, 73))),
)
internal val mainTabs = listOf(
    TabItem(SetiveIcon.Home, "홈"), TabItem(SetiveIcon.List, "루틴"), TabItem(SetiveIcon.Calendar, "기록"), TabItem(SetiveIcon.Settings, "설정"),
)

/** 공통 부품으로 조립한 홈 화면 견본 */
@Composable
fun HomeSample() {
    val colors = LocalColors.current
    Screen(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            MainTopBar("Setive") {
                Txt("12월 24일 목", textStyle(), Modifier.padding(end = 0.25.rem), color = colors.ink2)
                IconButton(SetiveIcon.Help, "도움말", {})
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
                Week()
                NextRoutine()
                SectionTitle("다른 루틴")
                Rows(others) { routine ->
                    PictureRow(
                        routine.name, routine.note, {},
                        picture = { BodyMap(routine.load, Modifier.width(mapPictureWidth)) },
                        trailing = { StartButton("${routine.name} 시작", {}) },
                    )
                }
                SectionLink("휴식 타이머", "시간 직접 입력", {})
                RestPresets({})
                SectionLink("최근 운동", "전체 기록", {})
                Rows(records) { record ->
                    val note = buildAnnotatedString {
                        append("${record.date} · ")
                        colored(record.time, colors.time)
                        append(" · ")
                        colored(record.sets, colors.done)
                    }
                    RecordRow(record.name, note, record.bars.map { group -> group.map { it / 100f } }, {})
                }
            }
            TabBar(mainTabs, 0, {})
        }
    }
}

@Composable
private fun Week() {
    val fit = LocalFit.current
    val modifier = Modifier.fillMaxWidth().press(RectangleShape) { }.heightIn(min = 3.75.rem).padding(top = 0.25.rem, bottom = 0.75.rem)
    val arrow = @Composable { Icon(SetiveIcon.Right, LocalColors.current.ink, Modifier.outdent()) }
    if (fit == Fit.Narrow || fit == Fit.Tiny) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(0.625.rem, Alignment.CenterVertically)) {
            Days(Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(0.625.rem), verticalAlignment = Alignment.CenterVertically) {
                WeekTotal(Modifier.weight(1f), Alignment.Start)
                arrow()
            }
        }
    } else {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(0.625.rem), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Days(Modifier.widthIn(max = 17.rem).fillMaxWidth()) }
            WeekTotal(Modifier, Alignment.End)
            arrow()
        }
    }
}

@Composable
private fun WeekTotal(modifier: Modifier, align: Alignment.Horizontal) {
    val colors = LocalColors.current
    Column(modifier, horizontalAlignment = align) {
        Txt("2회", textStyle(1.125, 700, 1.2, number = true), color = colors.done, beside = textStyle(lineHeight = 1.2))
        Txt("1시간 49분", textStyle(0.75, 700, 1.2), color = colors.time)
    }
}

@Composable
private fun Days(modifier: Modifier) {
    val colors = LocalColors.current
    val size = if (LocalFit.current == Fit.Tiny) 1.rem else 1.625.rem
    val gap = 2.fixed
    Row(modifier) {
        "일월화수목금토".forEachIndexed { i, day ->
            val on = i in trained
            val today = i == TODAY
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.25.rem)) {
                Box(
                    Modifier
                        .size(size)
                        .then(
                            if (!today) Modifier else Modifier.drawBehind {
                                // 바탕색으로 2px 띄우고 두른 2px 테두리
                                listOf(2 to colors.ink, 1 to colors.background).forEach { (n, color) ->
                                    val out = gap.toPx() * n
                                    drawRoundRect(color, Offset(-out, -out), Size(this.size.width + out * 2, this.size.height + out * 2), CornerRadius(0.5.rem.toPx() + out))
                                }
                            },
                        )
                        .background(if (on) colors.done else colors.tile, RoundedCornerShape(0.5.rem)),
                    contentAlignment = Alignment.Center,
                ) { if (on) Icon(SetiveIcon.Check, colors.surface, size = 1.rem, thickness = 3f) }
                Txt("$day", textStyle(0.75, if (today) 800 else 400, 1.0), color = colors.ink2)
            }
        }
    }
}

@Composable
private fun NextRoutine() {
    Hero(Modifier.padding(top = 0.25.rem)) {
        val colors = LocalColors.current
        WrapRow(Modifier.fillMaxWidth(), gap = 1.rem, lineGap = 0.5.rem, vertical = Alignment.Top) {
            Column(Modifier.grow(basis = 9.rem)) {
                Txt("다음 루틴", textStyle(1.0, 600, 1.15), color = colors.ink2)
                Txt(next.name, textStyle(1.75, 800, 1.2, spacing = -0.02), Modifier.padding(top = 0.25.rem, bottom = 0.5.rem))
                Txt(next.note, textStyle(0.9375), color = colors.ink2)
            }
            BodyMap(next.load, Modifier.width(7.rem))
        }
        SetiveButton(
            "루틴 시작", {}, Modifier.padding(top = 1.rem).fillMaxWidth(),
            icon = SetiveIcon.Play, filledIcon = true, size = 1.125, minHeight = 3.5.rem,
        )
        SetiveButton("자유 운동 시작", {}, Modifier.padding(top = 0.25.rem).fillMaxWidth(), ButtonKind.Text)
    }
}
