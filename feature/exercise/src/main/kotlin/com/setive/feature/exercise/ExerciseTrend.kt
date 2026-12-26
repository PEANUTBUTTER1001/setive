package com.setive.feature.exercise

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.setive.core.designsystem.ChartPoint
import com.setive.core.designsystem.ChartReading
import com.setive.core.designsystem.LineChart
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.of
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.workout.Metric
import com.setive.core.domain.workout.TrendValue
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.label
import com.setive.core.domain.workout.text
import com.setive.core.domain.workout.tone
import com.setive.core.domain.workout.trendMetrics
import com.setive.core.domain.workout.trendOf
import java.time.LocalDate

/** 기록의 변화 그래프. 점을 누르거나 양옆 버튼으로 하나씩 살펴봄 */
@Composable
internal fun ExerciseTrend(exercise: Exercise, workouts: List<Workout>, unit: WeightUnit, today: LocalDate) {
    val metrics = exercise.type.trendMetrics
    var metricAt by rememberSaveable(exercise.type) { mutableIntStateOf(0) }
    var all by rememberSaveable { mutableStateOf(false) }
    val metric = metrics[metricAt]
    val points = remember(exercise.id, metric, workouts, unit, today, all) { trendOf(exercise.id, metric, workouts, unit, today, recentOnly = !all) }
    var chosen by rememberSaveable(metric, all) { mutableStateOf<Int?>(null) }
    SectionTitle(if (metrics.size > 1) "변화" else metric.label(exercise.type)) {
        Segments(listOf(Segment("3개월"), Segment("전체")), if (all) 1 else 0, { all = it == 1 }, "기간", small = true)
    }
    if (metrics.size > 1) {
        Segments(metrics.map { Segment(it.label(exercise.type)) }, metricAt, { metricAt = it }, "그래프 기준", Modifier.padding(bottom = 0.5.rem), small = true)
    }
    if (points.isEmpty()) return Txt("최근 3개월에는 기록이 없습니다.", textStyle(), color = LocalColors.current.ink2)
    val now = (chosen ?: points.lastIndex).coerceIn(points.indices)
    val color = LocalColors.current.of(metric.tone)
    ChartReading(metric.text(points[now].value, exercise.type, unit), dateText(dayOf(points[now].at)), now, points.size, { chosen = it }, color = color)
    if (points.size > 1) {
        // 세로축에는 더한 중량의 +와 보조 중량을 적지 않음
        val axis = if (metric == Metric.AssistedReps) Metric.TopReps else metric
        val line = remember(points) { points.map { ChartPoint(it.at, it.value.value) } }
        LineChart(line, color, "", { axis.text(TrendValue(it), RecordType.Weight, unit) }, now = now, onPick = { chosen = it }, side = 0.03f)
    }
}
