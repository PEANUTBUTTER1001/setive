package com.setive.core.designsystem

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.setive.core.designsystem.sample.BarsSample
import com.setive.core.designsystem.sample.ConfirmSample
import com.setive.core.designsystem.sample.HomeSample
import com.setive.core.designsystem.sample.ListsSample
import com.setive.core.designsystem.sample.MenuSample
import com.setive.core.designsystem.sample.PartsSample
import com.setive.core.designsystem.sample.PicturesSample
import com.setive.core.designsystem.sample.SnackSample
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters

@RunWith(ParameterizedRobolectricTestRunner::class)
class HomeScreenTest(case: Case) : ScreenTest("home", case, { HomeSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class PartsScreenTest(case: Case) : ScreenTest("parts", case, { PartsSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ListsScreenTest(case: Case) : ScreenTest("lists", case, { ListsSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class BarsScreenTest(case: Case) : ScreenTest("bars", case, { BarsSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class PicturesScreenTest(case: Case) : ScreenTest("pictures", case, { PicturesSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class ConfirmScreenTest(case: Case) : ScreenTest("confirm", case, { ConfirmSample() }) {
    // 한 줄보다 긴 낱말을 나눌 때 프로토타입은 물음표만 다음 줄에 남기고, 앱은 앞 글자와 함께 내림
    override fun known(case: Case) = if (case.width == 360 && case.font == 200) {
        setOf("글자 없음: \"삭제하시겠습니까\"", "글자 없음: \"?\"", "남는 글자: \"삭제하시겠습니\"", "남는 글자: \"까?\"")
    } else {
        emptySet()
    }

    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class MenuScreenTest(case: Case) : ScreenTest("menu", case, { MenuSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}

@RunWith(ParameterizedRobolectricTestRunner::class)
class SnackScreenTest(case: Case) : ScreenTest("snack", case, { SnackSample() }) {
    companion object { @JvmStatic @Parameters(name = "{0}") fun parameters() = cases() }
}
