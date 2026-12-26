package com.setive.feature.history

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import com.setive.core.designsystem.ChartPoint
import com.setive.core.designsystem.EmptyState
import com.setive.core.designsystem.FilterChips
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.LineChart
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Stat
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.small
import com.setive.core.domain.health.Activity
import com.setive.core.domain.health.CardioBests
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.health.changeText
import com.setive.core.domain.health.kilometersText
import com.setive.core.domain.health.paceText
import com.setive.core.domain.health.summary
import com.setive.core.domain.health.tenths
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.monthDay
import com.setive.core.domain.workout.trimmed
import java.time.LocalDate

private const val RECENT = 8

/** 워치로 잰 유산소 운동의 종류별 최고 기록과 최근 운동 */
@Composable
fun CardioScreen(
    watch: WatchView,
    /** 처음 고를 종류 */
    start: Activity?,
    /** 연결한 앱의 자료를 이 날부터만 읽음. 연결하지 않았거나 모두 읽으면 null */
    readFrom: LocalDate?,
    onReadAll: () -> Unit,
    onBack: () -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(start) }
    val types = watch.activity.cardioTypes
    val type = chosen?.takeIf { it in types } ?: types.firstOrNull()
    Column(Modifier.fillMaxSize()) {
        TopBar("유산소 기록", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            if (type == null) {
                EmptyState("유산소 기록이 없습니다", "워치에서 달리기나 자전거를 시작하면 표시합니다.", null, {})
            } else {
                val bests = remember(watch.activity, type) { watch.activity.bests(type) }
                LaunchedEffect(bests) { watch.onNeed(bests.workouts) }
                FilterChips(types.map { it.label }, types.indexOf(type), { chosen = types[it] })
                Bests(bests)
                Oxygen(bests.oxygen)
                SectionTitle("최근 ${type.label}")
                Rows(bests.workouts.takeLast(RECENT).asReversed()) { WatchRow(dateText(dayOf(it.startAt)), it.summary()) { watch.onOpen(listOf(it)) } }
                SourceNote(bests.workouts)
            }
            if (readFrom != null) EarlierData(readFrom, onReadAll)
        }
    }
}

@Composable
private fun Bests(bests: CardioBests) {
    val colors = LocalColors.current
    SectionTitle("최고 기록")
    fun cell(label: String, workout: WatchWorkout?, value: String?, color: Color): (@Composable () -> Unit)? {
        if (workout == null || value == null) return null
        return { Stat(label, AnnotatedString(value), color, note = AnnotatedString(dateText(dayOf(workout.startAt)))) }
    }
    val cells = listOfNotNull(
        cell("최장 거리", bests.farthest, bests.farthest?.meters?.let(::kilometersText), colors.ink),
        cell("최장 시간", bests.longest, bests.longest?.durationMs?.let(::lengthText), colors.time),
        cell("가장 빠른 1km 평균", bests.fastest, bests.fastest?.paceText, colors.time),
    )
    Cells(*cells.toTypedArray(), top = 0.25.rem)
}

/** 최대산소섭취량의 변화. 두 번 이상 쟀을 때만 */
@Composable
private fun Oxygen(measured: List<WatchWorkout>) {
    if (measured.size < 2) return
    val colors = LocalColors.current
    val points = remember(measured) { measured.map { ChartPoint(it.startAt, it.oxygen!!) } }
    SectionTitle("최대산소섭취량")
    val value = buildAnnotatedString {
        append(trimmed(tenths(points.last().value)))
        small("ml/kg/분", 600)
    }
    val change = "${monthDay(dayOf(points.first().at))}보다 ${changeText(points.last().value - points.first().value, "")}"
    Stat("최근", value, colors.ink, Modifier.padding(top = 0.25.rem), AnnotatedString(change))
    LineChart(points, colors.steps, "최대산소섭취량 변화", { trimmed(tenths(it)) })
}
