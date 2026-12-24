package com.setive.feature.routine

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import com.setive.core.designsystem.ActionBar
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Icon
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.OptionRow
import com.setive.core.designsystem.PictureRow
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.colored
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.figure.normalizedLoad
import com.setive.core.designsystem.mapPictureWidth
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.timer.durationText
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.Starter
import com.setive.core.domain.workout.partSets

/** 골라서 내 루틴으로 가져오는 기본 루틴 목록 */
@Composable
fun StarterRows(starters: List<Starter>, exercises: Exercises, onOpen: (Starter) -> Unit) {
    Rows(starters) { starter ->
        val load = normalizedLoad(partSets(starter.days.flatMap { it.items }.map { exercises[it.exerciseId] to it.sets }))
        OptionRow(starter.name, note = starter.note, leading = { BodyMap(load, Modifier.width(mapPictureWidth)) }, onClick = { onOpen(starter) })
    }
}

/** 기본 루틴의 내용을 보고 추가하는 화면 */
@Composable
fun StarterScreen(starter: Starter, exercises: Exercises, onBack: () -> Unit, onExercise: (String) -> Unit, onAdd: () -> Unit) {
    val colors = LocalColors.current
    Column(Modifier.fillMaxSize()) {
        TopBar(starter.name, onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            Txt("${starter.note}\n세트와 횟수는 예시이며 추가한 뒤 바꿀 수 있습니다. 중량은 직접 입력합니다.", textStyle(), color = colors.ink2)
            starter.days.forEach { day ->
                SectionTitle(day.name, note = "${day.items.size}종목 · ${day.setCount}세트", noteColor = colors.ink2)
                Rows(day.items) { item ->
                    val exercise = exercises[item.exerciseId]
                    val note = buildAnnotatedString {
                        append("${item.sets}세트 × ")
                        if (exercise.type.hasTime) colored(durationText(item.amount), colors.time) else colored("${item.amount}회", colors.reps)
                    }
                    PictureRow(
                        exercise.name, note, { onExercise(exercise.id) },
                        picture = { FigureFrame { MotionFigure(exercise.figure()) } },
                        trailing = { Icon(SetiveIcon.Right, colors.ink, Modifier.outdent()) },
                    )
                }
            }
        }
        ActionBar { SetiveButton("내 루틴에 추가", onAdd, Modifier.weight(1f)) }
    }
}
