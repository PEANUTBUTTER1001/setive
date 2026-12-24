package com.setive.core.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** 화면 아래에 잠깐 나오는 안내. [undo]가 있으면 되돌리기 버튼을 함께 표시 */
class Message(val text: String, val isBest: Boolean = false, val undo: (() -> Unit)? = null) {
    val shownMs get() = if (undo != null) 7000L else 3200L
}

/** 화면을 옮겨도 이어지는 안내 하나 */
class Messages {
    private val shown = MutableStateFlow<Message?>(null)
    val current: StateFlow<Message?> = shown

    fun show(text: String, isBest: Boolean = false, undo: (() -> Unit)? = null) {
        shown.value = Message(text, isBest, undo)
    }

    fun notReady() = show("준비 중입니다")

    fun dismiss(message: Message? = null) {
        if (message == null || shown.value === message) shown.value = null
    }

    /** 다음 조작을 했으면 앞 조작은 되돌릴 수 없음. 나중에 바꾼 내용까지 사라지는 일을 막음 */
    fun dropUndo() {
        if (shown.value?.undo != null) shown.value = null
    }

    fun undo() {
        val message = shown.value ?: return
        shown.value = null
        message.undo?.invoke()
    }
}
