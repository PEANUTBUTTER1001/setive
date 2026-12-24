package com.setive.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.setive.core.domain.workout.Exercises
import com.setive.core.domain.workout.WeightUnit
import com.setive.core.domain.workout.Workout
import com.setive.core.domain.workout.dateText
import com.setive.core.domain.workout.dayOf
import com.setive.core.domain.workout.lengthText
import com.setive.core.domain.workout.setSizes
import com.setive.core.domain.workout.totals
import kotlin.math.roundToInt

/** 아이콘이나 글자의 끝을 다른 내용의 끝에 맞추려고 안쪽 여백만큼 밖으로 내보냄 */
fun Modifier.outdent(end: Dp = 0.4375.rem, start: Dp = 0.rem): Modifier = layout { measurable, constraints ->
    val out = end.roundToPx() + start.roundToPx()
    val item = measurable.measure(constraints.offset(horizontal = out))
    layout(item.width - out, item.height) { item.placeRelative(-start.roundToPx(), 0) }
}

/** 되풀이되는 줄의 위아래 여백. 위와 아래를 따로 반올림하면 줄마다 오차가 쌓이므로 합을 한 번만 반올림함 */
fun Modifier.rowPadding(vertical: Dp): Modifier = layout { measurable, constraints ->
    val top = vertical.roundToPx()
    val both = (vertical * 2).roundToPx()
    val item = measurable.measure(constraints.offset(vertical = -both))
    layout(item.width, item.height + both) { item.placeRelative(0, top) }
}

/** 묶음 제목 */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, note: String? = null, noteColor: Color = LocalColors.current.ink) {
    val row = modifier.fillMaxWidth().padding(top = 1.75.rem, bottom = 0.5.rem)
    val title = @Composable { m: Modifier -> Txt(text, textStyle(weight = 700), m.semantics { heading() }) }
    if (note == null) {
        title(row)
    } else if (LocalFit.current == Fit.Tiny) {
        WrapRow(row, gap = 0.5.rem, spread = true, baseline = true) {
            title(Modifier)
            Txt(note, textStyle(0.875, 500), color = noteColor)
        }
    } else {
        Row(row, horizontalArrangement = Arrangement.SpaceBetween) {
            title(Modifier.alignByBaseline())
            Txt(note, textStyle(0.875, 500), Modifier.alignByBaseline(), color = noteColor)
        }
    }
}

/** 오른쪽에 조작이 있는 묶음 제목 */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: @Composable () -> Unit) {
    val row = modifier.fillMaxWidth().padding(top = 1.75.rem, bottom = 0.5.rem)
    val title = @Composable { m: Modifier -> Txt(text, textStyle(weight = 700), m.semantics { heading() }) }
    if (LocalFit.current == Fit.Tiny) {
        WrapRow(row, gap = 0.5.rem, spread = true, baseline = true) {
            title(Modifier)
            action()
        }
    } else {
        Layout(
            {
                title(Modifier)
                action()
            },
            row,
        ) { (name, control), constraints ->
            val room = constraints.maxWidth - 0.5.rem.roundToPx()
            val a = name.maxIntrinsicWidth(Constraints.Infinity)
            val b = control.maxIntrinsicWidth(Constraints.Infinity)
            // 한 줄에 들어가지 않으면 둘 다 제 폭에 비례해 줄임
            val scale = minOf(1f, room / (a + b).toFloat())
            val left = name.measure(Constraints(maxWidth = (a * scale).toInt()))
            val right = control.measure(if (scale < 1) Constraints.fixedWidth((b * scale).toInt()) else Constraints(maxWidth = b))
            val base = maxOf(left[FirstBaseline], right[FirstBaseline])
            val leftTop = base - left[FirstBaseline]
            val rightTop = base - right[FirstBaseline]
            layout(constraints.maxWidth, maxOf(leftTop + left.height, rightTop + right.height)) {
                left.placeRelative(0, leftTop)
                right.placeRelative(constraints.maxWidth - right.width, rightTop)
            }
        }
    }
}

/** 색 점과 그 뜻. 글이 길어 줄을 바꾸면 점도 글과 같은 비율로 줄어듦 */
@Composable
fun LegendItem(color: Color, text: String, modifier: Modifier = Modifier) {
    val gap = 0.375.rem
    val dot = 0.75.rem
    Layout(
        {
            Spacer(Modifier.background(color, RoundedCornerShape(50)))
            Txt(text, textStyle(0.8125), color = LocalColors.current.ink2)
        },
        modifier,
    ) { (mark, label), constraints ->
        val size = dot.roundToPx()
        val wide = label.maxIntrinsicWidth(Constraints.Infinity)
        val room = constraints.maxWidth - gap.roundToPx()
        val scale = if (constraints.hasBoundedWidth) minOf(1f, room / (size + wide).toFloat()) else 1f
        val markWidth = (size * scale).roundToInt()
        val m = mark.measure(Constraints.fixed(markWidth, size))
        val t = label.measure(Constraints(maxWidth = if (scale < 1) room - markWidth else wide))
        val height = maxOf(size, t.height)
        layout(markWidth + gap.roundToPx() + t.width, height) {
            m.placeRelative(0, (height - size) / 2)
            t.placeRelative(markWidth + gap.roundToPx(), (height - t.height) / 2)
        }
    }
}

/** 줄 전체를 누르면 이동하는 묶음 제목. [destination]은 낭독용 설명 */
@Composable
fun SectionLink(text: String, destination: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .padding(top = 1.75.rem, bottom = 0.5.rem)
            .fillMaxWidth()
            .press(RectangleShape, onClick = onClick)
            .semantics {
                heading()
                contentDescription = "$text, $destination"
            }
            .heightIn(min = 3.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Txt(text, textStyle(weight = 700), Modifier.weight(1f))
        Icon(SetiveIcon.Right, LocalColors.current.ink, Modifier.outdent())
    }
}

/** 위아래 경계는 진하게, 항목 사이는 옅게 나눈 목록 */
@Composable
fun <T> Rows(items: List<T>, modifier: Modifier = Modifier, row: @Composable (T) -> Unit) {
    val colors = LocalColors.current
    Column(modifier.fillMaxWidth()) {
        items.forEachIndexed { i, item ->
            Spacer(Modifier.fillMaxWidth().height(1.fixed).background(if (i == 0) colors.edge else colors.line))
            row(item)
        }
        Spacer(Modifier.fillMaxWidth().height(1.fixed).background(colors.edge))
    }
}

/** 제목과 설명이 있고 오른쪽에 값, 버튼, 화살표를 두는 행 */
@Composable
fun OptionRow(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    value: String? = null,
    valueColor: Color = LocalColors.current.ink2,
    leading: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    /** 목록 밖에 혼자 있을 때 위와 아래에 긋는 가는 선 */
    framed: Boolean = false,
    trailing: @Composable () -> Unit = {},
) {
    val colors = LocalColors.current
    val border = if (framed) 1.fixed else 0.dp
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind {
                if (!framed) return@drawBehind
                val line = Size(size.width, border.toPx())
                drawRect(colors.line, size = line)
                drawRect(colors.line, Offset(0f, size.height - line.height), line)
            }
            .then(if (onClick != null) Modifier.press(RectangleShape, onClick = onClick) else Modifier)
            .heightIn(min = 3.5.rem)
            .padding(vertical = 0.5.rem + border),
        horizontalArrangement = Arrangement.spacedBy(0.75.rem),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Txt(title, textStyle(1.0, 700, 1.35))
            if (note != null) Txt(note, textStyle(0.875, lineHeight = 1.35), color = colors.ink2)
        }
        if (value != null) {
            // 값이 길어도 제목과의 간격, 화살표 자리는 남김
            val arrow = if (onClick != null) 0.75.rem * 2 + 1.375.rem - 0.4375.rem else 0.rem
            val room = Modifier.layout { measurable, constraints ->
                val text = measurable.measure(constraints.copy(maxWidth = (constraints.maxWidth - arrow.roundToPx()).coerceAtLeast(constraints.minWidth)))
                layout(text.width, text.height) { text.place(0, 0) }
            }
            Txt(value, textStyle(), room, color = valueColor)
        }
        trailing()
        if (onClick != null) Icon(SetiveIcon.Right, colors.ink, Modifier.outdent())
    }
}

@Composable
fun PictureRow(
    title: String,
    note: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit,
    below: Boolean = false,
    selected: Boolean? = null,
    trailing: @Composable () -> Unit = {},
) = PictureRow(title, AnnotatedString(note), onClick, modifier, picture, below, selected, trailing)

/**
 * 그림, 이름, 설명이 있고 오른쪽에 버튼을 두는 행. 루틴과 종목 목록에 씀.
 * [below]면 아주 좁은 폭에서 버튼을 아래로 내림. 고르는 목록이면 [selected]를 함께 낭독
 */
@Composable
fun PictureRow(
    title: String,
    note: AnnotatedString,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit,
    below: Boolean = false,
    selected: Boolean? = null,
    trailing: @Composable () -> Unit = {},
) {
    val act = if (selected == null) Modifier.press(RectangleShape, onClick = onClick) else Modifier.pick(RectangleShape, selected, role = Role.Checkbox, onClick = onClick)
    val row = modifier.fillMaxWidth().heightIn(min = 3.75.rem).padding(vertical = 0.625.rem)
    val text = @Composable { m: Modifier ->
        Column(m) {
            Txt(title, textStyle(1.0, 700, 1.3))
            Txt(note, textStyle(0.875, lineHeight = 1.3), color = LocalColors.current.ink2)
        }
    }
    if (LocalFit.current == Fit.Tiny) {
        WrapRow(row, gap = 0.75.rem) {
            Column(Modifier.grow(fraction = if (below) 1f else 0.55f).then(act), verticalArrangement = Arrangement.spacedBy(0.75.rem)) {
                picture()
                text(Modifier)
            }
            trailing()
        }
    } else {
        Row(row, horizontalArrangement = Arrangement.spacedBy(0.75.rem), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).then(act),
                horizontalArrangement = Arrangement.spacedBy(0.75.rem),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                picture()
                text(Modifier.weight(1f))
            }
            trailing()
        }
    }
}

/** [PictureRow]에 넣는 근육 지도의 폭 */
val mapPictureWidth: Dp
    @Composable get() = if (LocalFit.current == Fit.Tiny) 2.5.rem else 4.rem

/** 한 줄로 넘겨 보는 그림 목록. 화면 좌우 끝까지 이어짐 */
@Composable
fun PictureStrip(modifier: Modifier = Modifier, gap: Dp = 0.625.rem, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.bleed().fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Gutter, vertical = 0.1875.rem),
        horizontalArrangement = Arrangement.spacedBy(gap),
        content = content,
    )
}

/** [PictureStrip]에 넣는 동작 그림과 이름. [selected]가 있으면 하나를 고르는 목록 */
@Composable
fun PictureCard(name: String, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean? = null, note: AnnotatedString? = null, picture: @Composable () -> Unit) {
    val colors = LocalColors.current
    val shape = RoundedCornerShape(Radius.medium.fixed)
    val on = selected == true
    val act = if (selected == null) Modifier.press(shape, onClick = onClick) else Modifier.pick(shape, selected, onClick = onClick)
    Column(modifier.width(5.25.rem).then(act)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(5.25.rem)
                .clip(shape)
                .background(colors.tile)
                .then(if (on) Modifier.border(2.5.fixed, colors.cta, shape) else Modifier)
                .padding(0.375.rem),
            propagateMinConstraints = true,
        ) { picture() }
        Txt(name, textStyle(0.875, if (on) 800 else 700, 1.3), Modifier.padding(top = 0.375.rem).heightIn(min = 2.275.rem), color = if (on) colors.cta else colors.ink)
        if (note != null) Txt(note, textStyle(0.8125, lineHeight = 1.35), Modifier.padding(top = 0.125.rem), color = colors.ink2)
    }
}

/** 숫자 하나와 그 이름. [note]는 숫자 아래의 설명 */
@Composable
fun Stat(label: String, value: AnnotatedString, color: Color, modifier: Modifier = Modifier, note: AnnotatedString? = null) {
    val ink2 = LocalColors.current.ink2
    Column(modifier.semantics(mergeDescendants = true) { }) {
        Txt(label, textStyle(0.8125), color = ink2)
        Txt(value, textStyle(1.5, 700, 1.1, number = true), color = color)
        if (note != null) Txt(note, textStyle(0.8125, 500, 1.3), Modifier.padding(top = 0.125.rem), color = ink2)
    }
}

/** 숫자 뒤에 작게 붙는 단위 */
fun AnnotatedString.Builder.small(text: String, weight: Int = 700) {
    pushStyle(SpanStyle(fontSize = 0.875.remText, fontWeight = FontWeight(weight)))
    append(text)
    pop()
}

/** 작은 동작 그림의 바탕 */
@Composable
fun FigureFrame(modifier: Modifier = Modifier, wide: Boolean = false, content: @Composable () -> Unit) {
    Box(
        modifier
            .then(if (wide) Modifier.fillMaxWidth() else Modifier.width(if (LocalFit.current == Fit.Tiny) 2.25.rem else 3.25.rem))
            .height(if (LocalFit.current == Fit.Tiny) 2.25.rem else 3.25.rem)
            .background(LocalColors.current.tile, RoundedCornerShape(Radius.medium.fixed))
            .padding(0.25.rem),
        propagateMinConstraints = true,
    ) { content() }
}

/** 지난 운동 한 개의 날짜, 시간, 세트와 세트별 막대 */
@Composable
fun RecordRow(workout: Workout, exercises: Exercises, unit: WeightUnit, onClick: () -> Unit) {
    val colors = LocalColors.current
    val note = buildAnnotatedString {
        append(dateText(dayOf(workout.startAt)) + " · ")
        colored(lengthText(workout.durationMs), colors.time)
        append(" · ")
        colored("${workout.totals(exercises, unit).sets}세트", colors.done)
    }
    RecordRow(workout.name, note, workout.setSizes(exercises), onClick)
}

/** 지난 운동 한 개. [groups]는 종목마다 세트 기록의 크기(0~1) */
@Composable
fun RecordRow(title: String, note: AnnotatedString, groups: List<List<Float>>, onClick: () -> Unit, modifier: Modifier = Modifier) {
    WrapRow(
        modifier
            .fillMaxWidth()
            .press(RectangleShape, onClick = onClick)
            .heightIn(min = 3.75.rem)
            .padding(vertical = 0.75.rem),
        gap = 0.75.rem,
        lineGap = 0.5.rem,
    ) {
        Column(Modifier.grow()) {
            Txt(title, textStyle(1.0, 700, 1.3))
            Txt(note, textStyle(0.875, lineHeight = 1.3), color = LocalColors.current.ink2)
        }
        SetMarks(groups)
    }
}

/** 화면의 주인공을 담는 진한 영역. 안쪽 부품은 이 영역의 색을 씀 */
@Composable
fun Hero(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalColors provides LocalColors.current.onHero()) {
        Column(
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Radius.large.fixed))
                .background(LocalColors.current.background)
                .padding(1.25.rem),
            content = content,
        )
    }
}

/** 그림으로 고르는 칸들. 한 칸이 4rem보다 좁아지지 않는 만큼 한 줄에 놓음 */
@Composable
fun <T> PictureTiles(items: List<T>, modifier: Modifier = Modifier, tile: @Composable (T) -> Unit) {
    Layout({ items.forEach { tile(it) } }, modifier.fillMaxWidth()) { measurables, constraints ->
        val gap = 0.25.rem.toPx()
        val width = constraints.maxWidth
        val cell = minOf(4.rem.toPx(), width * 0.45f)
        val columns = ((width + gap) / (cell + gap)).toInt().coerceAtLeast(1)
        val w = (width - gap * (columns - 1)) / columns
        val rows = measurables.map { it.measure(Constraints.fixedWidth(w.toInt())) }.chunked(columns)
        val heights = rows.map { row -> row.maxOf { it.height } }
        layout(width, (heights.sum() + gap * (rows.size - 1)).toInt()) {
            var y = 0f
            rows.forEachIndexed { i, row ->
                row.forEachIndexed { c, item -> item.placeRelative((c * (w + gap)).toInt(), y.toInt()) }
                y += heights[i] + gap
            }
        }
    }
}

/** [PictureTiles]의 한 칸 */
@Composable
fun PictureTile(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, pictureHeight: Dp = 5.rem, picture: @Composable () -> Unit) {
    val colors = LocalColors.current
    Column(
        modifier
            .pick(RoundedCornerShape(Radius.medium.fixed), selected, onClick = onClick)
            .then(if (selected) Modifier.background(colors.soft) else Modifier)
            .padding(start = 0.125.rem, end = 0.125.rem, top = 0.5.rem, bottom = 0.375.rem),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(pictureHeight), propagateMinConstraints = true) { picture() }
        Txt(label, textStyle(0.875, if (selected) 800 else 600, 1.3), Modifier.padding(top = 0.25.rem), color = if (selected) colors.cta else colors.ink2, align = TextAlign.Center)
    }
}
