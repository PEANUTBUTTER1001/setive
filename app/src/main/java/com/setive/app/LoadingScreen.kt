package com.setive.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.setive.core.designsystem.Gutter
import com.setive.core.designsystem.Hero
import com.setive.core.designsystem.MainTopBar
import com.setive.core.designsystem.Skeleton
import com.setive.core.designsystem.rem

/** 기록을 읽는 동안 홈의 자리를 미리 보여 주는 화면 */
@Composable
internal fun LoadingScreen() = Column(Modifier.fillMaxSize()) {
    @Composable
    fun Block(height: Dp, top: Dp = 0.rem, width: Float = 1f) = Skeleton(Modifier.padding(top = top).fillMaxWidth(width).height(height))
    MainTopBar("Setive")
    Column(Modifier.padding(horizontal = Gutter).semantics { contentDescription = "불러오는 중" }) {
        Hero(Modifier.padding(top = 0.25.rem)) {
            Block(2.rem, width = 0.55f)
            repeat(5) { Block(1.125.rem, top = 1.rem) }
            Block(3.rem, top = 1.25.rem)
        }
        Block(3.25.rem, top = 1.25.rem)
        Block(3.25.rem, top = 0.75.rem)
    }
}
