package com.setive.core.domain

import kotlinx.coroutines.flow.StateFlow

/** 자동 백업의 현재 상태. [folder]는 고른 폴더의 이름이고 꺼져 있으면 null */
data class AutoBackupState(val folder: String? = null, val failed: Boolean = false) {
    val isOn get() = folder != null
}

/** 고른 폴더에 하루 1개씩 저장하는 백업 */
interface AutoBackup {
    val state: StateFlow<AutoBackupState>

    /** [folder]는 시스템 창에서 고른 폴더의 주소. 고르면 바로 한 번 저장 */
    fun turnOn(folder: String)

    /** 새 백업만 멈춤. 저장한 파일은 그대로 둠. [wiped]면 다시 켜도 지우기 전의 파일을 바꾸지 않음 */
    fun turnOff(wiped: Boolean = false)

    /** 마지막 자동 백업 뒤로 바뀐 내용이 있으면 저장 */
    fun save()
}
