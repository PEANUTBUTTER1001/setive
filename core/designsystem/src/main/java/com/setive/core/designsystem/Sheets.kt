package com.setive.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.getOrNull
import com.setive.core.domain.timer.parseDuration
import com.setive.core.domain.workout.SetKind
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.canBeDrop
import com.setive.core.domain.workout.plusDrop
import com.setive.core.domain.workout.slots
import com.setive.core.domain.workout.withKind

/** [ConfirmSheet]의 버튼 하나 */
class SheetChoice(val label: String, val kind: ButtonKind = ButtonKind.Primary, val act: () -> Unit)

/** 되묻는 창 */
@Composable
fun ConfirmSheet(title: String, body: String?, onDismiss: () -> Unit, vararg choices: SheetChoice) {
    BottomSheet(title, onDismiss, body = body) {
        SheetActions(if (body == null) 0.875.rem else 1.25.rem) { choices.forEach { SetiveButton(it.label, it.act, Modifier.fillMaxWidth(), it.kind) } }
    }
}

/** 휴식 시간을 정하는 창. [resetLabel]이 있으면 따로 정한 값을 지우는 버튼을 두고, 누르면 null을 넘김 */
@Composable
fun RestTimeSheet(title: String, current: Int?, close: () -> Unit, resetLabel: String?, onSave: (Int?) -> Unit) {
    var min by rememberSaveable { mutableStateOf(current?.let { "${it / 60}" }.orEmpty()) }
    var sec by rememberSaveable { mutableStateOf(current?.let { "${it % 60}" }.orEmpty()) }
    var error by rememberSaveable { mutableStateOf(false) }
    val save = {
        val value = parseDuration(min, sec)
        error = value == null
        if (value != null) onSave(value)
    }
    BottomSheet(title, close) {
        RestPresets(
            {
                min = "${it / 60}"
                sec = "${it % 60}"
                error = false
            },
            Modifier.padding(top = 0.375.rem),
        )
        DurationFields(min, { min = it }, sec, { sec = it }, error, save)
        SheetActions {
            SetiveButton("저장", save, Modifier.fillMaxWidth())
            if (resetLabel != null) SetiveButton(resetLabel, { onSave(null) }, Modifier.fillMaxWidth(), ButtonKind.Text)
        }
    }
}

/** 분과 초를 직접 쓰는 칸 */
@Composable
fun ColumnScope.DurationFields(min: String, onMin: (String) -> Unit, sec: String, onSec: (String) -> Unit, error: Boolean, onDone: () -> Unit) {
    FieldLabel("직접 입력", Modifier.padding(top = 1.rem))
    val fields = @Composable { input: Modifier ->
        NumberInput(min, onMin, "분", input, onDone = onDone)
        Txt("분", textStyle())
        NumberInput(sec, onSec, "초", input, onDone = onDone)
        Txt("초", textStyle())
    }
    if (LocalFit.current == Fit.Tiny) {
        WrapRow(Modifier.fillMaxWidth(), gap = 0.5.rem) { fields(Modifier) }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) { fields(Modifier.weight(1f, fill = false)) }
    }
    if (error) ErrorText("1초부터 60분까지 입력할 수 있습니다", Modifier.padding(top = 0.5.rem))
}

/** 세트의 종류를 고르는 메뉴의 윗부분 */
@Composable
fun SetKindPicker(sets: List<WorkoutSet>, setId: String, onPick: (SetKind) -> Unit) {
    val set = sets.firstOrNull { it.id == setId } ?: return
    val canDrop = sets.canBeDrop(setId)
    Segments(
        SetKind.entries.map { Segment(it.label, enabled = it != SetKind.Drop || canDrop) }, set.kind.ordinal, { onPick(SetKind.entries[it]) },
        "세트 종류", Modifier.padding(top = 0.125.rem), full = true,
    )
    if (!canDrop) Txt("드롭 세트는 본 세트 바로 뒤에 둘 수 있습니다.", textStyle(0.875), Modifier.padding(top = 0.5.rem), color = LocalColors.current.ink2)
}

/** 저장하지 않은 내용이 있을 때 나가려고 하면 되묻는 창 */
@Composable
fun LeaveSheet(close: () -> Unit, onLeave: () -> Unit) = ConfirmSheet(
    "저장하지 않고 나가시겠습니까?", "바꾼 내용이 사라집니다.", close,
    SheetChoice("저장하지 않고 나가기", ButtonKind.Danger) {
        close()
        onLeave()
    },
    SheetChoice("계속 편집", ButtonKind.Text, close),
)

/** 루틴과 지난 기록에서 세트의 종류를 바꾸는 메뉴 */
@Composable
fun SetKindSheet(exerciseName: String, sets: List<WorkoutSet>, setId: String, close: () -> Unit, onChange: (List<WorkoutSet>) -> Unit) {
    val index = sets.indexOfFirst { it.id == setId }
    val set = sets.getOrNull(index) ?: return
    BottomSheet("$exerciseName ${sets.slots()[index].name}", close) {
        SetKindPicker(sets, setId) {
            close()
            onChange(sets.withKind(setId, it))
        }
        MenuItem(SetiveIcon.DropSet, "드롭 세트 추가", {
            close()
            onChange(sets.plusDrop(setId))
        }, enabled = set.kind != SetKind.Warmup)
    }
}

/** 앱의 맨 위에 하나만 띄우는 아래 창. 창 안에서 다른 창을 열면 바꿔 띄움 */
class SheetHost {
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
        private set

    fun show(sheet: @Composable (close: () -> Unit) -> Unit) {
        content = { sheet(::close) }
    }

    fun close() {
        content = null
    }

    @Composable
    fun Content() {
        val now = content ?: return
        key(now) { now() }
    }
}

val LocalSheets = staticCompositionLocalOf { SheetHost() }
