package com.setive.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.setive.core.domain.workout.Tone

/** 프로토타입 `style.css`의 색 */
@Immutable
data class SetiveColors(
    val background: Color,
    val surface: Color,
    /** 움푹한 홈 */
    val sunken: Color,
    /** 그림을 올리는 바탕 */
    val tile: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    /** 항목 사이 */
    val line: Color,
    /** 목록의 위아래 경계 */
    val edge: Color,
    val control: Color,
    val cta: Color,
    val onCta: Color,
    /** 파란 면 위에서 비어 있는 막대 */
    val ctaOff: Color,
    val soft: Color,
    /** 지금 할 세트 */
    val now: Color,
    val selected: Color,
    val rest: Color,
    val onRest: Color,
    val restDim: Color,
    val restOff: Color,
    val restSoft: Color,
    /** 운동 시간을 재기 전의 준비 */
    val prepare: Color,
    val onPrepare: Color,
    val prepareOff: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerSoft: Color,
    val done: Color,
    val doneSoft: Color,
    /** 숫자 색: 시간, 중량, 횟수 */
    val time: Color,
    val weight: Color,
    val reps: Color,
    /** 건강 데이터의 걸음수와 심박 */
    val steps: Color,
    val heart: Color,
    val sun: Color,
    val moon: Color,
    val focus: Color,
    val snackIcon: Color,
    /** 동작 그림: 주 부위, 함께 쓰는 부위 */
    val muscle: Color,
    val muscleHelper: Color,
    val figure: Color,
    val figureFar: Color,
    val figureNear: Color,
    val prop: Color,
    val gear: Color,
    /** 근육 지도의 네 단계 */
    val map1: Color,
    val map2: Color,
    val map3: Color,
    val map4: Color,
    val scrim: Color,
)

val LightColors = SetiveColors(
    background = Color(0xFFEEF1F6),
    surface = Color(0xFFFFFFFF),
    sunken = Color(0xFFE9EDF5),
    tile = Color(0xFFE2E8F3),
    ink = Color(0xFF14181D),
    ink2 = Color(0xFF4D5762),
    ink3 = Color(0xFF5F6A76),
    line = Color(0xFFCED5DC),
    edge = Color(0xFF8F9BA8),
    control = Color(0xFF7D8894),
    cta = Color(0xFF2350E8),
    onCta = Color(0xFFFFFFFF),
    ctaOff = Color(0x47FFFFFF),
    soft = Color(0xFFDFE7FC),
    now = Color(0xFFE3EAFD),
    selected = Color(0xFFDBE5FB),
    rest = Color(0xFFFFC51F),
    onRest = Color(0xFF1A1400),
    restDim = Color(0xFFD99E00),
    restOff = Color(0x261A1400),
    restSoft = Color(0xFFFFF1C4),
    prepare = Color(0xFFC2410C),
    onPrepare = Color(0xFFFFFFFF),
    prepareOff = Color(0x47FFFFFF),
    danger = Color(0xFFB8242A),
    onDanger = Color(0xFFFFFFFF),
    dangerSoft = Color(0xFFF8DFDE),
    done = Color(0xFF0B6E46),
    doneSoft = Color(0xFFD3EADD),
    time = Color(0xFF2350E8),
    weight = Color(0xFFB04500),
    reps = Color(0xFF9A1FA8),
    steps = Color(0xFF00707F),
    heart = Color(0xFFC0175A),
    sun = Color(0xFFA86400),
    moon = Color(0xFF5A4BC4),
    focus = Color(0xFF1B52CF),
    snackIcon = Color(0xFFFFC51F),
    muscle = Color(0xFF2350E8),
    muscleHelper = Color(0xFF9BB1FB),
    figure = Color(0xFFAEB8C6),
    figureFar = Color(0xFF8390A2),
    figureNear = Color(0xFF95A1B2),
    prop = Color(0xFFD3DAE4),
    gear = Color(0xFF1B2230),
    map1 = Color(0xFFC3D0FB),
    map2 = Color(0xFF8FA7F8),
    map3 = Color(0xFF547AF3),
    map4 = Color(0xFF1F49D8),
    scrim = Color(0xA0000000),
)

val DarkColors = SetiveColors(
    background = Color(0xFF0C0F15),
    surface = Color(0xFF181D26),
    sunken = Color(0xFF242B37),
    tile = Color(0xFF222937),
    ink = Color(0xFFF0F3F5),
    ink2 = Color(0xFFA9B4BE),
    ink3 = Color(0xFF97A3AF),
    line = Color(0xFF343C45),
    edge = Color(0xFF5A6673),
    control = Color(0xFF7F8B97),
    cta = Color(0xFF8BA4FF),
    onCta = Color(0xFF0B1230),
    ctaOff = Color(0x380B1230),
    soft = Color(0xFF22335A),
    now = Color(0xFF202C4B),
    selected = Color(0xFF22335A),
    rest = Color(0xFFFFC51F),
    onRest = Color(0xFF1A1400),
    restDim = Color(0xFFD99E00),
    restOff = Color(0x301A1400),
    restSoft = Color(0xFF3B3012),
    prepare = Color(0xFFC2410C),
    onPrepare = Color(0xFFFFFFFF),
    prepareOff = Color(0x47FFFFFF),
    danger = Color(0xFFFF938C),
    onDanger = Color(0xFF2B0605),
    dangerSoft = Color(0xFF46201F),
    done = Color(0xFF5FD39B),
    doneSoft = Color(0xFF173A2A),
    time = Color(0xFF8BA4FF),
    weight = Color(0xFFE77412),
    reps = Color(0xFFEE6BD3),
    steps = Color(0xFF4CC4D6),
    heart = Color(0xFFFF8FB0),
    sun = Color(0xFFFFC51F),
    moon = Color(0xFFB5ABFF),
    focus = Color(0xFF91B4FF),
    snackIcon = Color(0xFF8A5600),
    muscle = Color(0xFF7D9AFF),
    muscleHelper = Color(0xFF41569F),
    figure = Color(0xFF667283),
    figureFar = Color(0xFF475263),
    figureNear = Color(0xFF7C899B),
    prop = Color(0xFF333C4A),
    gear = Color(0xFFE6EBF3),
    map1 = Color(0xFF2F3F78),
    map2 = Color(0xFF4A62B8),
    map3 = Color(0xFF6F8DF5),
    map4 = Color(0xFFA9BCFF),
    scrim = Color(0xA0000000),
)

val LocalColors = staticCompositionLocalOf { LightColors }

/** 다음 루틴, 진행 중 운동, 끝낸 운동을 알리는 진한 영역의 색. 라이트와 다크에서 바탕만 다름 */
internal fun SetiveColors.onHero() = copy(
    background = if (this == DarkColors) Color(0xFF1A2236) else Color(0xFF121826),
    ink = Color(0xFFF3F6FB),
    tile = Color(0xFF1E2637),
    ink2 = Color(0xFFB2BDCF),
    control = Color(0xFF7F8BA0),
    cta = Color(0xFF2F5CF5),
    onCta = Color(0xFFFFFFFF),
    done = Color(0xFF5FD39B),
    time = Color(0xFF9DB2FF),
    weight = Color(0xFFF08A35),
    reps = Color(0xFFEE6BD3),
    muscle = Color(0xFF7D9AFF),
    muscleHelper = Color(0xFF4A62B8),
    figure = Color(0xFF72809A),
    figureFar = Color(0xFF4C5A72),
    figureNear = Color(0xFF8A98B1),
    prop = Color(0xFF2F394C),
    gear = Color(0xFFE6EBF3),
    map1 = Color(0xFF33457F),
    map2 = Color(0xFF4A66C8),
    map3 = Color(0xFF6F8DF5),
    map4 = Color(0xFFA9BCFF),
)

/** 강조하지 않는 막대의 색 */
fun SetiveColors.softened(color: Color): Color {
    fun mix(a: Float, b: Float) = a * 0.72f + b * 0.28f
    return Color(mix(color.red, background.red), mix(color.green, background.green), mix(color.blue, background.blue))
}

fun SetiveColors.of(tone: Tone): Color = when (tone) {
    Tone.Plain -> ink
    Tone.Weight -> weight
    Tone.Reps -> reps
    Tone.Time -> time
    Tone.Done -> done
    Tone.Heart -> heart
}
