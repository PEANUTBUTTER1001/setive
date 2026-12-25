package com.setive.core.designsystem

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.setive.core.domain.settings.Settings
import com.setive.core.domain.settings.TextSize

internal val LocalScale = staticCompositionLocalOf { 1f }

/**
 * 글자를 키우면 간격과 그림도 같은 비율로 커지는 화면.
 * 글자 배율을 화면 배율로 바꿔 넣어, 안쪽에서는 [rem]만 써도 함께 커진다.
 * 글자를 작게 쓰는 설정에서는 글자만 줄여 누르는 영역이 좁아지지 않게 한다.
 */
@Composable
fun SetiveTheme(dark: Boolean = isSystemInDarkTheme(), textSize: TextSize = TextSize.Normal, content: @Composable () -> Unit) {
    val base = LocalDensity.current
    val font = Settings.fontScale(base.fontScale, textSize)
    val scale = font.coerceAtLeast(1f)
    CompositionLocalProvider(
        LocalColors provides if (dark) DarkColors else LightColors,
        LocalScale provides scale,
        LocalIndication provides PressIndication,
        LocalDensity provides Density(base.density * scale, font.coerceAtMost(1f)),
        content = content,
    )
}

/** 프로토타입의 1rem = 16px */
val Number.rem: Dp get() = (toFloat() * 16).dp
val Number.remText: TextUnit get() = (toFloat() * 16).sp

/** 글자 크기와 관계없이 그대로인 길이 */
val Number.fixed: Dp
    @Composable @ReadOnlyComposable get() = (toFloat() / LocalScale.current).dp

/** 화면 폭에 따른 배치. 경계는 프로토타입과 같음 */
enum class Fit {
    Wide,
    /** 22.4rem 이하 */
    Compact,
    /** 18rem 이하 */
    Narrow,
    /** 14rem 이하 */
    Tiny,
}

val LocalFit = compositionLocalOf { Fit.Wide }

/** 화면 바탕. 안쪽 부품이 [LocalFit]으로 폭에 맞는 배치를 고름 */
@Composable
fun Screen(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(modifier.background(LocalColors.current.background)) {
        // 글자 크기를 바꾸면 dp 폭도 달라지므로 현재 배율로 다시 계산
        val width = with(LocalDensity.current) { constraints.maxWidth.toDp() }
        val fit = if (width <= 14.rem) Fit.Tiny else if (width <= 18.rem) Fit.Narrow else if (width <= 22.4.rem) Fit.Compact else Fit.Wide
        CompositionLocalProvider(LocalFit provides fit) { Box(Modifier.fillMaxSize(), content = content) }
    }
}

/** 화면 좌우 여백 */
val Gutter = 1.125.rem

/** 테두리 두께. 계산 오차로 화면에서 한 점 두꺼워지지 않게 아주 조금 줄임 */
val Number.border: Dp
    @Composable get() = with(LocalDensity.current) { (this@border.fixed.toPx() - 0.01f).toDp() }

object Radius {
    val small = 6
    val medium = 10
    val large = 18
}
