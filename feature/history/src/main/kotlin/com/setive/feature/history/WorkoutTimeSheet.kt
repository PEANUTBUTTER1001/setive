package com.setive.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.Fit
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalFit
import com.setive.core.designsystem.MenuItem
import com.setive.core.designsystem.NumberInput
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.styled
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.workout.Routine
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.Tone
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.WorkoutTime
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.endDayText
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.timeInput
import com.setive.core.domain.workout.timeOf
import java.time.LocalDate
import java.time.YearMonth

/** [day]에 한 운동을 무엇으로 채울지 고르는 창. 직접 고르면 null을 넘김 */
@Composable
fun NewRecordSheet(day: LocalDate, routines: List<Routine>, close: () -> Unit, onPick: (Routine?) -> Unit) = PickRoutineSheet("${dateText(day)} 운동 추가", routines, close, onPick)

@Composable
internal fun PickRoutineSheet(title: String, routines: List<Routine>, close: () -> Unit, onPick: (Routine?) -> Unit) = BottomSheet(title, close) {
    fun pick(routine: Routine?) {
        close()
        onPick(routine)
    }
    MenuItem(SetiveIcon.Plus, "종목 직접 고르기", { pick(null) })
    routines.forEach { key(it.id) { MenuItem(SetiveIcon.List, it.name, { pick(it) }) } }
}

/** 끝낸 운동의 날짜와 시작·종료 시각을 고치는 창. 오늘까지만 고를 수 있음 */
@Composable
fun WorkoutTimeSheet(workout: Workout, clock: () -> Long, close: () -> Unit, onSave: (startAt: Long, endAt: Long) -> Unit) {
    val first = remember { workout.timeInput() }
    var day by rememberSaveable { mutableStateOf(first.day) }
    var month by rememberSaveable { mutableStateOf(YearMonth.from(first.day)) }
    var startHour by rememberSaveable { mutableStateOf(first.startHour) }
    var startMinute by rememberSaveable { mutableStateOf(first.startMinute) }
    var endHour by rememberSaveable { mutableStateOf(first.endHour) }
    var endMinute by rememberSaveable { mutableStateOf(first.endMinute) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    val time = workout.timeOf(first.copy(day = day, startHour = startHour, startMinute = startMinute, endHour = endHour, endMinute = endMinute), clock())
    val save = {
        when (time) {
            is WorkoutTime.Invalid -> error = time.message
            is WorkoutTime.Valid -> {
                close()
                onSave(time.startAt, time.endAt)
            }
        }
    }
    BottomSheet("날짜와 시간", close) {
        val today = dayOf(clock())
        MonthBar(month, today) { month = it }
        MonthGrid(month) { date ->
            Day(date, null, selected = date == day, today = date == today, enabled = date <= today) {
                day = date
                error = null
            }
        }
        TimeFields("시작", startHour, { startHour = it }, startMinute, { startMinute = it }, save)
        TimeFields("종료", endHour, { endHour = it }, endMinute, { endMinute = it }, save)
        val length = if (time is WorkoutTime.Valid) {
            val later = endDayText(time.startAt, time.endAt)
            listOf(TextPart("운동 시간 "), TextPart(lengthText(time.endAt - time.startAt), Tone.Time), TextPart(if (later.isEmpty()) "" else " · ${later}종료"))
        } else {
            listOf(TextPart("운동 시간 –"))
        }
        Txt(length.styled(), textStyle(), Modifier.padding(top = 0.75.rem), color = LocalColors.current.ink2)
        error?.let { ErrorText(it, Modifier.padding(top = 0.375.rem)) }
        SheetActions { SetiveButton("적용", save, Modifier.fillMaxWidth()) }
    }
}

/** 시와 분을 쓰는 한 줄 */
@Composable
private fun TimeFields(label: String, hour: String, onHour: (String) -> Unit, minute: String, onMinute: (String) -> Unit, onDone: () -> Unit) {
    val fields = @Composable { input: Modifier ->
        Txt(label, textStyle(weight = 700), Modifier.width(2.5.rem))
        NumberInput(hour, onHour, "$label 시", input, onDone = onDone)
        Txt("시", textStyle())
        NumberInput(minute, onMinute, "$label 분", input, onDone = onDone)
        Txt("분", textStyle())
    }
    if (LocalFit.current == Fit.Tiny) {
        WrapRow(Modifier.fillMaxWidth().padding(top = 0.5.rem), gap = 0.5.rem) { fields(Modifier) }
    } else {
        Row(Modifier.padding(top = 0.5.rem), Arrangement.spacedBy(0.5.rem), Alignment.CenterVertically) { fields(Modifier.weight(1f, fill = false)) }
    }
}
