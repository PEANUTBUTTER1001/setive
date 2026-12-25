package com.setive.core.designsystem

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.setive.core.designsystem.sample.BarsSample
import com.setive.core.designsystem.sample.ConfirmSample
import com.setive.core.designsystem.sample.HomeSample
import com.setive.core.designsystem.sample.ListsSample
import com.setive.core.designsystem.sample.MenuSample
import com.setive.core.designsystem.sample.PartsSample
import com.setive.core.designsystem.sample.PicturesSample
import com.setive.core.designsystem.sample.SnackSample

/**
 * 실제 기기에서 견본을 보는 화면. 시험용 설치 파일에만 있음.
 * 여는 방법: am start -n com.setive.core.designsystem.test/com.setive.core.designsystem.SampleActivity --es scene home [--ez dark true] [--ef font 1.3]
 */
class SampleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val scene = intent.getStringExtra("scene")
        val font = if (intent.hasExtra("font")) intent.getFloatExtra("font", 1f) else null
        setContent {
            // 휴대폰 설정을 바꾸지 않고 테마와 글자 크기를 확인
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, font ?: density.fontScale)) {
                SetiveTheme(if (intent.hasExtra("dark")) intent.getBooleanExtra("dark", false) else isSystemInDarkTheme()) {
                    Box(Modifier.fillMaxSize().background(LocalColors.current.background).windowInsetsPadding(WindowInsets.safeDrawing)) {
                        when (scene) {
                            "parts" -> PartsSample()
                            "lists" -> ListsSample()
                            "bars" -> BarsSample()
                            "pictures" -> PicturesSample()
                            "confirm" -> ConfirmSample()
                            "menu" -> MenuSample()
                            "snack" -> SnackSample()
                            else -> HomeSample()
                        }
                    }
                }
            }
        }
    }
}
