package com.setive.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.ButtonKind
import com.setive.core.designsystem.ConfirmSheet
import com.setive.core.designsystem.SheetChoice
import com.setive.core.domain.Backup
import com.setive.core.domain.timer.restore
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf

/** 복원과 전체 삭제를 되묻는 창 */
@Composable
fun BackupSheets(viewModel: BackupViewModel, state: RecordState.Ready, onSave: () -> Unit, onOpen: () -> Unit) {
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val close = { viewModel.sheet.value = null }
    if (sheet != null) BackHandler(onBack = close)
    when (val now = sheet) {
        is BackupSheet.Restore -> RestoreSheet(now.backup, state, close) { viewModel.restore(now.backup) }
        BackupSheet.Unreadable -> UnreadableSheet(close, onOpen)
        BackupSheet.RestoreFailed -> RestoreFailedSheet(close)
        BackupSheet.Wipe -> WipeSheet(state, close, onSave, viewModel::wipe)
        null -> Unit
    }
}

/** 모든 기록을 지우기 전에 되묻는 창 */
@Composable
internal fun WipeSheet(state: RecordState.Ready, close: () -> Unit, onSaveBackup: () -> Unit, onWipe: () -> Unit) {
    val records = state.records
    ConfirmSheet(
        "모든 기록을 삭제하시겠습니까?",
        "운동 ${records.workouts.size}회, 루틴 ${records.routines.size}개, 내가 만든 종목 ${records.customExercises.size}개" + (if (records.weights.isEmpty()) "" else ", 체중 ${records.weights.size}개") +
            "와 설정을 삭제합니다.\n" + (if (records.health.on) "건강 데이터 연결도 꺼집니다.\n" else "") + "백업 파일이 없으면 되돌릴 수 없습니다.",
        close,
        SheetChoice("백업 저장", ButtonKind.Text) {
            close()
            onSaveBackup()
        },
        SheetChoice("모두 삭제", ButtonKind.Danger) {
            close()
            onWipe()
        },
        SheetChoice("취소", ButtonKind.Text, close),
    )
}

/** 백업 내용으로 바꾸기 전에 되묻는 창 */
@Composable
internal fun RestoreSheet(backup: Backup, state: RecordState.Ready, close: () -> Unit, onRestore: () -> Unit) {
    val (now, next) = state.records to backup.records
    ConfirmSheet(
        "이 백업으로 바꾸시겠습니까?",
        "${dateText(dayOf(backup.exportedAt))} 백업 · 운동 ${next.workouts.size}회, 루틴 ${next.routines.size}개, 내 종목 ${next.customExercises.size}개" + (if (backup.hasWeights) ", 체중 ${next.weights.size}개" else "") + "\n" +
            "지금 있는 운동 ${now.workouts.size}회와 루틴 ${now.routines.size}개" + (if (backup.hasWeights && now.weights.isNotEmpty()) ", 체중 ${now.weights.size}개" else "") + "는 사라집니다." +
            (if (!backup.hasWeights && now.weights.isNotEmpty()) "\n이 백업에는 체중이 없어 지금 체중을 그대로 둡니다." else "") + if (now.active != null) "\n진행 중인 운동도 함께 사라집니다." else "",
        close,
        SheetChoice("백업으로 바꾸기", ButtonKind.Danger, onRestore),
        SheetChoice("취소", ButtonKind.Text, close),
    )
}

@Composable
internal fun UnreadableSheet(close: () -> Unit, onOther: () -> Unit) = ConfirmSheet(
    "백업 파일을 읽을 수 없습니다", "손상됐거나 Setive 백업 파일이 아닙니다.\n지금 기록은 그대로 있습니다.", close,
    SheetChoice("다른 파일 고르기", ButtonKind.Primary) {
        close()
        onOther()
    },
    SheetChoice("닫기", ButtonKind.Text, close),
)

@Composable
internal fun RestoreFailedSheet(close: () -> Unit) = ConfirmSheet(
    "복원하지 못했습니다", "저장 공간이 부족합니다.\n지금 기록은 그대로 있습니다.", close,
    SheetChoice("확인", ButtonKind.Primary, close),
)
