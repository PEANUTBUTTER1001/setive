package com.setive.feature.exercise

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.EmptyState
import com.setive.core.designsystem.FigureFrame
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.IconButton
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.PictureRow
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SetiveIcon
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.outdent
import com.setive.core.designsystem.rem
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.workout.RecordEditor

/** 직접 만든 종목. 목록에서 숨긴 것까지 모두 보여 줌 */
@Composable
fun MyExercisesScreen(exercises: List<Exercise>, editor: RecordEditor, onNew: () -> Unit, onExercise: (String) -> Unit, onEdit: (String) -> Unit, onBack: () -> Unit) {
    val sheets = LocalSheets.current
    Column(Modifier.fillMaxSize()) {
        TopBar("내 종목", onBack) { IconButton(SetiveIcon.Plus, "새 종목 만들기", onNew) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            if (exercises.isEmpty()) {
                EmptyState("직접 만든 종목이 없습니다", "목록에 없는 기구나 동작을 추가할 수 있습니다.", "새 종목 만들기", onNew)
            } else {
                Rows(exercises) { exercise ->
                    PictureRow(
                        exercise.name, listOfNotNull(exercise.part.label, exercise.equipment.label, "목록에서 숨김".takeIf { exercise.archived }).joinToString(" · "),
                        { onExercise(exercise.id) },
                        picture = { FigureFrame { MotionFigure(exercise.figure()) } },
                        trailing = {
                            if (exercise.archived) {
                                SetiveButton("목록에 되돌리기", { editor.showExercise(exercise.id) }, kind = ButtonKind.Text)
                            } else {
                                val menu = { sheets.show { close -> ExerciseMenuSheet(exercise, editor, close) { onEdit(exercise.id) } } }
                                IconButton(SetiveIcon.More, "${exercise.name} 메뉴", menu, Modifier.outdent(0.6875.rem))
                            }
                        },
                    )
                }
            }
        }
    }
}
