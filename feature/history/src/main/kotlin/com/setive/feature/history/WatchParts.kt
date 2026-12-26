package com.setive.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.semantics
import com.setive.core.designsystem.AddButton
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.press
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.styled
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.health.HealthItem
import com.setive.core.domain.health.WatchActivity
import com.setive.core.domain.health.WatchWorkout
import com.setive.core.domain.health.sourceText
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.monthDay
import java.time.LocalDate

/** 기록 탭에 함께 표시하는 걸음수와 워치 운동, 그 조작 */
class WatchView(
    val activity: WatchActivity,
    /** 읽도록 허용한 정보. 연결하지 않았으면 비어 있음 */
    val items: Set<HealthItem>,
    /** 화면에 나온 운동의 거리, 칼로리, 심박을 읽음 */
    val onNeed: (List<WatchWorkout>) -> Unit,
    /** 워치 운동을 창으로 엶. 하루의 걷기는 함께 */
    val onOpen: (List<WatchWorkout>) -> Unit,
    /** 유산소 기록 */
    val onCardio: () -> Unit,
)

/** 워치로 잰 운동 한 줄. 누를 수 있으면 화살표를 둠 */
@Composable
internal fun WatchRow(title: String, note: List<TextPart>, onClick: (() -> Unit)?) {
    val colors = LocalColors.current
    Row(
        (if (onClick != null) Modifier.press(RectangleShape, onClick = onClick) else Modifier.semantics(mergeDescendants = true) { })
            .fillMaxWidth()
            .heightIn(min = 3.5.rem)
            .padding(vertical = 0.5.rem),
        horizontalArrangement = Arrangement.spacedBy(0.75.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Txt(title, textStyle(1.0, 700, 1.35))
            Txt(note.styled(), textStyle(0.875, lineHeight = 1.35), color = colors.ink2)
        }
        if (onClick != null) Icon(SetiveIcon.Right, colors.ink, Modifier.outdent())
    }
}

/** 자료를 남긴 앱 */
@Composable
internal fun SourceNote(workouts: List<WatchWorkout>) = SmallNote(workouts.sourceText())

@Composable
internal fun SmallNote(text: String) = Txt(text, textStyle(0.8125), Modifier.padding(top = 0.5.rem), color = LocalColors.current.ink2)

/** 읽을 수 있는 기간이 짧을 때 넓히는 방법을 함께 표시 */
@Composable
internal fun EarlierData(readFrom: LocalDate, onReadAll: () -> Unit) {
    SmallNote("${monthDay(readFrom)}부터 표시합니다.")
    AddButton("이전 기록도 보기", onReadAll, icon = null)
}

/** 목표를 채웠다는 표시. 글자 크기는 옆의 글을 따름 */
@Composable
internal fun GoalReached(text: String, size: Double) = Row(horizontalArrangement = Arrangement.spacedBy(0.25.rem), verticalAlignment = Alignment.CenterVertically) {
    val done = LocalColors.current.done
    Icon(SetiveIcon.Check, done, size = 1.125.rem)
    Txt(text, textStyle(size, 600), color = done)
}
