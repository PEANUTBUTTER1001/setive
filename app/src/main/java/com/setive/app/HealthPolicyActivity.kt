package com.setive.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.setive.core.designsystem.Screen
import com.setive.core.designsystem.SetiveTheme
import com.setive.core.domain.settings.TextSize
import com.setive.core.domain.workout.RecordState
import com.setive.core.domain.workout.RecordStore
import com.setive.feature.settings.Document
import com.setive.feature.settings.DocumentScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** Health Connect의 권한 화면에서 여는 개인정보 처리방침 */
@AndroidEntryPoint
class HealthPolicyActivity : ComponentActivity() {
    @Inject lateinit var store: RecordStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by store.state.collectAsStateWithLifecycle()
            val settings = (state as? RecordState.Ready)?.records?.settings
            SetiveTheme(settings?.theme?.isDark ?: isSystemInDarkTheme(), settings?.textSize ?: TextSize.Normal) {
                Screen(Modifier.fillMaxSize()) {
                    Box(Modifier.safeDrawingPadding()) { DocumentScreen(Document.Privacy, onOpen = {}, onClose = ::finish) }
                }
            }
        }
    }
}
