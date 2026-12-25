package com.setive.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.setive.core.designsystem.BottomSheet
import com.setive.core.designsystem.ErrorText
import com.setive.core.designsystem.FieldLabel
import com.setive.core.designsystem.NumberInput
import com.setive.core.designsystem.Segment
import com.setive.core.designsystem.Segments
import com.setive.core.designsystem.SetiveButton
import com.setive.core.designsystem.SheetActions
import com.setive.core.designsystem.Txt
import com.setive.core.designsystem.rem
import com.setive.core.designsystem.textStyle
import com.setive.core.domain.timer.parsePrepare
import com.setive.core.domain.timer.prepareText

private val choices = listOf(0, 3, 5, 10)

/** 운동 시간을 재기 전의 준비 시간을 정하는 창 */
@Composable
fun PrepareTimeSheet(current: Int, close: () -> Unit, onSave: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf("$current") }
    var error by rememberSaveable { mutableStateOf(false) }
    val save = {
        val sec = parsePrepare(text)
        error = sec == null
        if (sec != null) onSave(sec)
    }
    BottomSheet("준비 시간", close, body = "플랭크처럼 시간으로 기록하는 종목에서 시작을 누른 뒤 자세를 잡는 시간입니다.") {
        Segments(
            choices.map { Segment(prepareText(it)) },
            choices.indexOf(parsePrepare(text)),
            {
                text = "${choices[it]}"
                error = false
            },
            "준비 시간", Modifier.padding(top = 0.75.rem), full = true,
        )
        FieldLabel("직접 입력", Modifier.padding(top = 1.rem))
        Row(horizontalArrangement = Arrangement.spacedBy(0.5.rem), verticalAlignment = Alignment.CenterVertically) {
            NumberInput(text, { text = it }, "초", onDone = save)
            Txt("초", textStyle())
        }
        if (error) ErrorText("0초부터 60초까지 입력할 수 있습니다", Modifier.padding(top = 0.5.rem))
        SheetActions { SetiveButton("저장", save, Modifier.fillMaxWidth()) }
    }
}
