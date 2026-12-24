package com.setive.feature.exercise

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.input.ImeAction
import com.setive.core.designsystem.ActionBar
import com.setive.core.designsystem.ChoiceChips
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.LeaveSheet
import com.setive.core.designsystem.LocalColors
import com.setive.core.designsystem.LocalSheets
import com.setive.core.designsystem.PictureCard
import com.setive.core.designsystem.PictureStrip
import com.setive.core.designsystem.PictureTile
import com.setive.core.designsystem.PictureTiles
import com.setive.core.designsystem.RadioMark
import com.setive.core.designsystem.Rows
import com.setive.core.designsystem.SectionTitle
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.TextInput
import com.setive.core.designsystem.TopBar
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.WrapRow
import com.setive.core.designsystem.figure.BodyMap
import com.setive.core.designsystem.figure.EquipmentPicture
import com.setive.core.designsystem.figure.FigureSpec
import com.setive.core.designsystem.figure.MotionFigure
import com.setive.core.designsystem.figure.figure
import com.setive.core.designsystem.figure.loadOf
import com.setive.core.designsystem.figure.sideOf
import com.setive.core.designsystem.grow
import com.setive.core.designsystem.pick
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.styled
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.Messages
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import com.setive.core.domain.exercise.STANDING
import com.setive.core.domain.exercise.motionChoices
import com.setive.core.domain.exercise.suggestedMotion
import com.setive.core.domain.workout.ExerciseDraft
import com.setive.core.domain.workout.RecordEditor
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.WorkoutSet
import com.setive.core.domain.workout.historyOf
import com.setive.core.domain.workout.parts
import com.setive.core.domain.workout.problem
import com.setive.core.domain.workout.settings
import kotlinx.coroutines.launch

/** 새 종목의 첫 내용. 종목을 찾던 부위와 기구, 검색한 이름을 이어받음 */
fun newExerciseDraft(library: List<Exercise>, part: BodyPart?, equipment: Equipment?, name: String): ExerciseDraft {
    val p = part ?: BodyPart.Chest
    val e = equipment ?: Equipment.Machine
    return ExerciseDraft(name.take(NAME_LENGTH), p, e, RecordType.Weight, emptyList(), "", library.suggestedMotion(p, e))
}

fun Exercise.draft() = ExerciseDraft(name, part, equipment, type, helpers, aliases.joinToString(), motion)

private const val NAME_LENGTH = 40

private val draftSaver = listSaver<ExerciseDraft, String>(
    save = { listOf(it.name, it.part.name, it.equipment.name, it.type.name, it.helpers.joinToString(",") { part -> part.name }, it.aliases, it.motion) },
    restore = {
        val (name, part, equipment, type, helpers) = it
        ExerciseDraft(
            name, BodyPart.valueOf(part), Equipment.valueOf(equipment), RecordType.valueOf(type),
            helpers.split(',').filter { helper -> helper.isNotEmpty() }.map(BodyPart::valueOf), it[5], it[6],
        )
    },
)

/** 기록 방식의 예 */
private val examples = RecordType.entries.associateWith {
    when (it) {
        RecordType.Weight -> WorkoutSet("", weight = "60", reps = "12")
        RecordType.Bodyweight -> WorkoutSet("", reps = "12")
        RecordType.AddedWeight -> WorkoutSet("", weight = "10", reps = "8")
        RecordType.AssistedWeight -> WorkoutSet("", weight = "20", reps = "8")
        RecordType.Time -> WorkoutSet("", seconds = "60")
    }
}

/** 내 종목을 만들거나 고치는 화면 */
@Composable
fun ExerciseFormScreen(
    /** 처음 보여 줄 내용 */
    start: ExerciseDraft,
    /** 고치는 종목. 없으면 새 종목 */
    id: String?,
    /** 만든 뒤 바로 운동이나 루틴에 추가 */
    adds: Boolean,
    state: RecordState.Ready,
    editor: RecordEditor,
    messages: Messages,
    onUnsaved: (Boolean) -> Unit,
    onSaved: (String) -> Unit,
    onBack: () -> Unit,
) {
    val colors = LocalColors.current
    val sheets = LocalSheets.current
    val scope = rememberCoroutineScope()
    val unit = state.records.settings.unit
    val library = state.exercises.all
    val locked = remember(id, state.records.workouts) { id != null && historyOf(id, state.records.workouts).isNotEmpty() }
    val original by rememberSaveable(stateSaver = draftSaver) { mutableStateOf(start) }
    var draft by rememberSaveable(stateSaver = draftSaver) { mutableStateOf(start) }
    // 그림을 직접 고르기 전까지는 부위와 기구에 맞춰 자동으로 바뀜
    var ownMotion by rememberSaveable { mutableStateOf(id != null) }
    var problem by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val name = remember { FocusRequester() }
    val unsaved = draft != original
    LaunchedEffect(unsaved) { onUnsaved(unsaved) }
    val back = { if (unsaved) sheets.show { close -> LeaveSheet(close, onBack) } else onBack() }
    BackHandler(unsaved, back)

    fun pickPart(part: BodyPart) {
        if (part == draft.part) return
        draft = draft.copy(part = part, helpers = draft.helpers - part, motion = library.suggestedMotion(part, draft.equipment))
        ownMotion = false
    }

    val save: () -> Unit = {
        problem = editor.problem(draft, id)
        if (problem != null) {
            name.requestFocus()
        } else if (!saving) {
            saving = true
            scope.launch {
                val key = editor.saveExercise(draft, id)
                saving = false
                if (key != null) {
                    if (!adds) messages.show(if (id == null) "종목을 만들었습니다" else "종목을 수정했습니다")
                    onSaved(key)
                }
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (id == null) "새 종목" else "종목 수정", back)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = Gutter, end = Gutter, bottom = 1.5.rem)) {
            ExerciseDemo(FigureSpec(draft.motion, draft.part, draft.helpers, draft.equipment, extraWeight = draft.type == RecordType.AddedWeight))
            FieldLabel("종목 이름", Modifier.padding(top = 1.rem))
            TextInput(
                draft.name, { draft = draft.copy(name = it) }, "종목 이름", Modifier.focusRequester(name),
                placeholder = "예: 랜드마인 프레스", errorText = problem, maxLength = NAME_LENGTH, imeAction = ImeAction.Done,
            )
            problem?.let { ErrorText(it, Modifier.padding(top = 0.375.rem)) }
            SectionTitle("주로 쓰는 부위")
            PictureTiles(BodyPart.entries) { part ->
                PictureTile(part.label, part == draft.part, { pickPart(part) }) { BodyMap(loadOf(part), side = sideOf(part)) }
            }
            SectionTitle("함께 쓰는 부위", note = "선택", noteColor = colors.ink2)
            val others = BodyPart.entries - draft.part
            ChoiceChips(others.map { it.label }, others.indices.filter { others[it] in draft.helpers }.toSet(), {
                val part = others[it]
                draft = draft.copy(helpers = if (part in draft.helpers) draft.helpers - part else draft.helpers + part)
            }, "함께 쓰는 부위")
            SectionTitle("기구")
            PictureTiles(Equipment.entries) { equipment ->
                PictureTile(equipment.label, equipment == draft.equipment, {
                    draft = draft.copy(equipment = equipment, motion = if (ownMotion) draft.motion else library.suggestedMotion(draft.part, equipment))
                }, pictureHeight = 2.5.rem) { EquipmentPicture(equipment) }
            }
            SectionTitle("비슷한 동작", note = "그림에 사용", noteColor = colors.ink2)
            // 부위나 기구를 바꾸면 처음부터 보여 줌
            key(draft.part, draft.equipment) {
                val choices = remember(library) { library.motionChoices(draft.part, draft.equipment) }
                PictureStrip {
                    val pick = { motion: String ->
                        draft = draft.copy(motion = motion)
                        ownMotion = true
                    }
                    PictureCard("기본 자세", { pick(STANDING) }, selected = draft.motion == STANDING) { MotionFigure(FigureSpec(STANDING, draft.part)) }
                    choices.forEach { PictureCard(it.name, { pick(it.motion) }, selected = draft.motion == it.motion) { MotionFigure(it.figure()) } }
                }
            }
            SectionTitle("기록 방식")
            Rows(if (locked) listOf(draft.type) else RecordType.entries) { type ->
                TypeRow(type, unit, selected = if (locked) null else type == draft.type) { draft = draft.copy(type = type) }
            }
            if (locked) Txt("이미 기록이 있어 바꿀 수 없습니다.", textStyle(0.875), Modifier.padding(top = 0.375.rem), color = colors.ink2)
            FieldLabel("다른 이름", Modifier.padding(top = 1.75.rem), note = "선택, 쉼표로 구분")
            TextInput(draft.aliases, { draft = draft.copy(aliases = it) }, "다른 이름", placeholder = "예: 영문 이름, 줄임말", maxLength = 80, imeAction = ImeAction.Done)
        }
        ActionBar { SetiveButton(if (id != null) "저장" else if (adds) "만들고 추가" else "만들기", save, Modifier.weight(1f)) }
    }
}

/** [selected]가 없으면 고를 수 없는 줄 */
@Composable
private fun TypeRow(type: RecordType, unit: WeightUnit, selected: Boolean?, onPick: () -> Unit) {
    val example = examples.getValue(type).copy(unit = unit).parts(type, unit).styled()
    if (selected == null) {
        return Row(Modifier.fillMaxWidth().heightIn(min = 3.5.rem).padding(vertical = 0.5.rem), Arrangement.spacedBy(0.75.rem), Alignment.CenterVertically) {
            Txt(type.label, textStyle(1.0, 700, 1.35), Modifier.weight(1f))
            Txt(example, textStyle(number = true), beside = textStyle())
        }
    }
    WrapRow(Modifier.fillMaxWidth().pick(RectangleShape, selected, onClick = onPick).heightIn(min = 3.5.rem).padding(vertical = 0.5.rem), gap = 0.75.rem) {
        RadioMark(selected)
        Txt(type.label, textStyle(1.0, 700, 1.35), Modifier.grow())
        Txt(example, textStyle(number = true), beside = textStyle())
    }
}
