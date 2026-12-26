package com.setive.core.designsystem

import android.os.Build
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.isUnspecified
import com.setive.core.domain.workout.TextPart
import com.setive.core.domain.workout.Tone
import com.setive.core.domain.workout.next
import com.setive.core.domain.workout.tone
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.roundToInt

private val weights = listOf(400, 500, 600, 700, 800)

@OptIn(ExperimentalTextApi::class)
private fun variable(res: Int) = FontFamily(
    weights.map { Font(res, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it))) },
)

/** 본문 글꼴 */
val Pretendard = variable(R.font.pretendard)

/** 숫자 글꼴. 한글과 일부 기호가 없어 [numberText]로 나눠 씀 */
val Dinish = variable(R.font.dinish)

/** 글자 크기에 대한 글꼴의 밑줄 위·아래 높이. 글꼴 파일의 hhea 값 */
private class FontHeight(val ascent: Float, val descent: Float)
private val PretendardHeight = FontHeight(1950 / 2048f, 494 / 2048f)
private val DinishHeight = FontHeight(1050 / 1024f, 248 / 1024f)

/** 프로토타입의 글자 모양. [size]와 [lineHeight]는 rem과 글자 크기에 대한 배수 */
fun textStyle(
    size: Double = 1.0,
    weight: Int = 400,
    lineHeight: Double = 1.4,
    number: Boolean = false,
    spacing: Double = 0.0,
    /** 숫자마다 같은 폭 */
    tabular: Boolean = number,
) = TextStyle(
    fontFamily = if (number) Dinish else Pretendard,
    fontSize = size.remText,
    fontWeight = FontWeight(weight),
    lineHeight = (size * lineHeight).remText,
    letterSpacing = spacing.em,
    // 숫자 폭이 같으면 시간이 바뀌어도 자리가 흔들리지 않음
    fontFeatureSettings = if (tabular) "tnum" else null,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    // 낱말 단위 줄바꿈은 글의 언어를 알아야 동작
    localeList = LocaleList("ko-KR"),
    // 글자 폭을 정수로 맞추지 않아, 화면 밀도와 관계없이 프로토타입과 같은 폭이 됨
    textMotion = TextMotion.Animated,
    lineBreak = LineBreak(LineBreak.Strategy.Simple, LineBreak.Strictness.Default, LineBreak.WordBreak.Phrase),
)

/** 숫자 글꼴에 없는 글자만 본문 글꼴로 표시 */
fun numberText(text: String) = numberText(AnnotatedString(text))

private fun numberText(text: AnnotatedString): AnnotatedString = buildAnnotatedString {
    append(text)
    text.forEachIndexed { i, c ->
        if (c in '가'..'힣' || c in "▲▼→") addStyle(SpanStyle(fontFamily = Pretendard), i, i + 1)
    }
}

/** 뜻이 있는 숫자를 색으로 구분한 글 */
fun AnnotatedString.Builder.colored(text: String, color: Color) {
    pushStyle(SpanStyle(color = color, fontWeight = FontWeight(700)))
    append(text)
    pop()
}

/** 계산 결과의 뜻을 색으로 표시 */
@Composable
fun List<TextPart>.styled(): AnnotatedString {
    val colors = LocalColors.current
    return buildAnnotatedString {
        this@styled.forEach { part ->
            when (part.tone) {
                Tone.Plain -> append(part.text)
                Tone.Weight -> colored(part.text, colors.weight)
                Tone.Reps -> colored(part.text, colors.reps)
                Tone.Time -> colored(part.text, colors.time)
                Tone.Done -> colored(part.text, colors.done)
                Tone.Heart -> colored(part.text, colors.heart)
            }
        }
    }
}

private const val JOIN = '\u2060'
private const val SPLIT = '\u200B'
private val Char.isHangul get() = this in '가'..'힣'

/**
 * 낱말 단위로 줄을 바꾸도록 보이지 않는 표시를 넣음.
 * 가운뎃점으로 이은 이름과 줄표로 이은 시각은 그 뒤에서 나눌 수 있게 하고, 낱말 단위 줄바꿈이 없는 Android 12 이하에서는 낱말 안을 붙임
 */
internal fun AnnotatedString.keepWords(join: Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU): AnnotatedString {
    val source = this
    fun mark(i: Int): Char? {
        val next = source.text.getOrNull(i + 1) ?: return null
        return when {
            source.text[i] == '·' && next.isHangul || source.text[i].isHangul && next == '·' || source.text[i] == '–' && next.isDigit() -> SPLIT
            join && source.text[i].isHangul && !next.isWhitespace() -> JOIN
            else -> null
        }
    }
    if (source.text.indices.none { mark(it) != null }) return this
    return buildAnnotatedString {
        var from = 0
        source.text.indices.forEach { i ->
            val sign = mark(i) ?: return@forEach
            append(source.subSequence(from, i + 1))
            append(sign)
            from = i + 1
        }
        append(source.subSequence(from, source.length))
    }
}

@Composable
fun Txt(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = LocalColors.current.ink,
    align: TextAlign = TextAlign.Start,
    underline: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    beside: TextStyle? = null,
    dots: Dp? = null,
    dotColor: Color = color,
) {
    Txt(remember(text) { AnnotatedString(text) }, style, modifier, color, align, underline, maxLines, beside, dots, dotColor)
}

/**
 * 줄 높이와 글자 자리를 프로토타입과 같은 방식으로 계산하는 글.
 * [beside]는 같은 줄에 놓이는 다른 크기의 글자. 두 글자가 모두 들어가도록 줄 높이를 늘림.
 * [dots]는 고칠 수 있는 값을 뜻하는 점선 밑줄까지의 거리
 */
@Composable
fun Txt(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = LocalColors.current.ink,
    align: TextAlign = TextAlign.Start,
    underline: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    beside: TextStyle? = null,
    dots: Dp? = null,
    dotColor: Color = color,
) {
    val number = style.fontFamily == Dinish
    val marked = remember(text, number) { (if (number) numberText(text) else text).keepWords() }
    var lone by remember(marked) { mutableStateOf(LoneSpaces()) }
    val content = remember(marked, lone) { marked.withoutSpaces(lone.at) }
    val lines = remember { Lines() }
    // Compose는 줄 높이를 점 단위로 올림. 줄이 많을 때 조금씩 늘어나지 않도록 가까운 값으로 맞춤
    val lineHeight = with(LocalDensity.current) { if (style.lineHeight.isSpecified) style.lineHeight.toPx().roundToInt().toSp() else style.lineHeight }
    val underlineGap = 3.fixed
    BasicText(
        text = content,
        modifier = modifier
            .lineBox(style, beside, 1.fixed, lines)
            .then(if (underline) Modifier.drawBehind { lines.result?.let { drawUnderline(it, color, underlineGap.toPx()) } } else Modifier)
            .then(if (dots != null) Modifier.dotted(dotColor, dots) { lines.result } else Modifier),
        onTextLayout = {
            lines.result = it
            lone = lone.next(it)
        },
        style = style.merge(TextStyle(color = color, textAlign = align, lineHeight = lineHeight)),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = if (maxLines == 1) TextOverflow.Visible else TextOverflow.Clip,
    )
}

/**
 * 낱말보다 좁은 자리에서는 글자마다 줄이 바뀌는데, 이때 홀로 한 줄을 차지해 빼야 하는 띄어쓰기의 자리.
 * 폭이 [width]일 때만 맞으므로 폭이 달라지면 처음부터 다시 찾음.
 * 띄어쓰기를 빼서 폭이 달라진 자리에서는 끝없이 되풀이하지 않도록 [keepAt] 폭의 글을 그대로 둠
 */
private data class LoneSpaces(val width: Int = -1, val at: List<Int> = emptyList(), val keepAt: Int = -1) {
    fun next(result: TextLayoutResult): LoneSpaces {
        val now = result.layoutInput.constraints.maxWidth
        val text = result.layoutInput.text.text
        if (at.isNotEmpty()) return if (now == width) this else LoneSpaces(keepAt = width)
        if (now == keepAt || result.lineCount < 3) return this
        val alone = (1 until result.lineCount - 1).map(result::getLineStart).filter { start -> text[start] == ' ' && result.getLineForOffset(start + 1) != result.getLineForOffset(start) }
        return if (alone.isEmpty()) this else LoneSpaces(now, alone)
    }
}

private fun AnnotatedString.withoutSpaces(spaces: List<Int>): AnnotatedString {
    if (spaces.isEmpty()) return this
    val source = this
    return buildAnnotatedString {
        var from = 0
        spaces.forEach {
            append(source.subSequence(from, it))
            from = it + 1
        }
        append(source.subSequence(from, source.length))
    }
}

/**
 * Compose는 글꼴 원래 높이보다 첫 줄과 끝 줄을 줄이지 않으므로, 줄 수만큼의 높이와 글자 밑줄의 자리를 직접 정함.
 * 글꼴 높이는 [unit]에 맞춰 반올림하고 남는 높이의 절반은 버림해 프로토타입과 자리를 맞춤.
 * Compose는 글자 폭을 늘 올림하므로 한 줄짜리 글은 가까운 값으로 되돌려, 나란히 놓인 버튼이 조금씩 밀리지 않게 함
 */
private fun Modifier.lineBox(style: TextStyle, beside: TextStyle?, unit: Dp, lines: Lines) = layout { measurable, constraints ->
    val text = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
    // 필요한 크기를 묻는 단계. 여기서 폭을 줄여 답하면 다음 배치에서 글자가 들어가지 않아 줄이 바뀜
    if (text[FirstBaseline] == AlignmentLine.Unspecified) return@layout layout(text.width, text.height) { }
    val px = unit.toPx()
    val own = lineSpace(style, px)
    val other = beside?.let { lineSpace(it, px) } ?: own
    val above = maxOf(own.above, other.above)
    val line = above + maxOf(own.below, other.below)
    val first = text[FirstBaseline]
    val count = ((text[LastBaseline] - first) / style.lineHeight.toPx()).roundToInt() + 1
    val height = (line * count).roundToInt().coerceIn(constraints.minHeight, constraints.maxHeight)
    val exact = lines.result?.takeIf { it.lineCount == 1 && it.size.width == text.width }?.multiParagraph?.getLineWidth(0)
    val width = if (exact != null && text.width - exact in 0f..1f) exact.roundToInt().coerceIn(constraints.minWidth, text.width) else text.width
    layout(width, height) { text.place(0, (above - first).roundToInt()) }
}

/** 마지막으로 계산한 글자 배치 */
private class Lines { var result: TextLayoutResult? = null }

private class LineSpace(val above: Float, val below: Float)

/** 글자 밑줄에서 줄의 위쪽 끝과 아래쪽 끝까지의 거리 */
private fun Density.lineSpace(style: TextStyle, px: Float): LineSpace {
    val font = if (style.fontFamily == Dinish) DinishHeight else PretendardHeight
    val size = style.fontSize.toPx() / px
    val ascent = round(font.ascent * size)
    val descent = round(font.descent * size)
    // 줄 높이를 정하지 않으면 글꼴 원래 높이
    if (style.lineHeight.isUnspecified) return LineSpace(ascent * px, descent * px)
    val above = (floor((style.lineHeight.toPx() / px - ascent - descent) / 2) + ascent) * px
    return LineSpace(above, style.lineHeight.toPx() - above)
}

/** 글자 아래의 둥근 점선. 점의 지름과 간격이 같도록 글자 폭에 맞춰 나눔 */
@Composable
internal fun Modifier.dotted(color: Color, gap: Dp, text: () -> TextLayoutResult?): Modifier {
    val size = 1.5.fixed
    return drawBehind {
        val lines = text() ?: return@drawBehind
        val dot = size.toPx()
        repeat(lines.lineCount) {
            val left = lines.getLineLeft(it)
            val width = lines.getLineRight(it) - left
            if (width < dot) return@repeat
            val y = lines.getLineBaseline(it) + gap.toPx() + dot / 2
            val count = ((width + dot) / (dot * 2)).roundToInt().coerceAtLeast(1)
            val step = if (count > 1) (width - dot) / (count - 1) else 0f
            repeat(count) { i -> drawCircle(color, dot / 2, Offset(left + dot / 2 + i * step, y)) }
        }
    }
}

private fun DrawScope.drawUnderline(lines: TextLayoutResult, color: Color, gap: Float) {
    val thickness = lines.layoutInput.style.fontSize.toPx() / 14
    repeat(lines.lineCount) {
        val left = lines.getLineLeft(it)
        drawRect(color, Offset(left, lines.getLineBaseline(it) + gap), Size(lines.getLineRight(it) - left, thickness))
    }
}
