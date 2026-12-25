package com.setive.core.designsystem.figure

import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import kotlin.math.hypot

/** 그림에서 맡은 역할. 색과 기본 두께를 정함 */
internal enum class Ink(val width: Double = 0.0) {
    Torso(13.0), Chest(12.0), Leg(8.0), FarLeg(8.0), Foot(4.4), FarFoot(4.4), Arm(6.0), FarArm(6.0),
    Main, Helper, Prop, Gear, Cable(1.1), Head, Weight, Hub,
}

internal sealed interface Shape { val ink: Ink }
internal class Polyline(override val ink: Ink, val lines: List<List<P>>, val width: Double = ink.width) : Shape
internal class Dot(override val ink: Ink, val center: P, val radius: Double, val ring: Double? = null) : Shape
internal class Box(override val ink: Ink, val x: Double, val y: Double, val width: Double, val height: Double) : Shape

/** 한 변이 [size]인 정사각형 안의 그림. [frames]의 모든 장면은 도형 수와 순서가 같음 */
internal class FigureDrawing(val x: Double, val y: Double, val size: Double, val frames: List<List<Shape>>)

internal const val MOVING_FRAMES = 7

private val armParts = setOf(BodyPart.Biceps, BodyPart.Triceps, BodyPart.Shoulders)
private val muscles = BodyPart.entries.take(8)

internal fun figureDrawing(spec: FigureSpec, moving: Boolean): FigureDrawing {
    val key = if (spec.motion in motions) spec.motion else STANDING
    val motion = motions.getValue(key)
    val poses = if (moving) {
        List(MOVING_FRAMES) { motion.pose(it / (MOVING_FRAMES - 1.0)) }
    } else {
        listOf(motion.pose(if (motion.stillAtEnd) 1.0 else if (key == "bench" || key == "squat") .75 else .8))
    }

    val points = (listOf(motion.pose(0.0), motion.pose(1.0)) + poses).flatMap { it.all }
    val xs = points.map { it.x }.toMutableList()
    val ys = points.map { it.y }.toMutableList()
    if (motion.front) xs += points.map { 100 - it.x }
    motion.props.forEach {
        if (it is Bar) {
            xs += listOf(it.x, it.x + it.width)
            ys += it.y
        } else if (it is Line) {
            xs += listOf(it.x1, it.x2)
            ys += listOf(it.y1, it.y2)
        }
    }
    val barbell = spec.equipment == Equipment.Barbell || spec.equipment == Equipment.Smith
    val side = if (barbell) 12 else 9
    val x0 = xs.min() - side
    val x1 = xs.max() + side
    val y0 = ys.min() - 8 - if (barbell && !motion.front) 4 else 0
    val floor = motion.floor ?: 93.0
    val y1 = floor + 3
    val size = maxOf(x1 - x0, y1 - y0, 78.0)
    val x = (x0 + x1) / 2 - size / 2
    val y = y1 - size

    val still = buildList {
        if (!motion.noFloor || motion.floor != null) add(Polyline(Ink.Prop, listOf(rounded(P(x + 4, floor), P(x + size - 4, floor))), 1.6))
        motion.props.forEach {
            add(
                when (it) {
                    is Bar -> Box(Ink.Prop, it.x, it.y, it.width, it.height)
                    is Line -> Polyline(Ink.Prop, listOf(listOf(P(it.x1, it.y1), P(it.x2, it.y2))), it.width)
                    is Wheel -> Dot(Ink.Prop, P(it.x, it.y), it.radius, ring = 3.0)
                    is Axle -> Dot(Ink.Gear, P(it.x, it.y), it.radius)
                },
            )
        }
    }
    return FigureDrawing(round1(x), round1(y), round1(size), poses.map { still + FrameBuilder(spec, key, motion, it, y, floor).build() })
}

private fun rounded(vararg p: P) = p.map { P(round1(it.x), round1(it.y)) }

/** 자세 하나를 도형으로 바꿈. 그리는 순서가 앞뒤 관계 */
private class FrameBuilder(
    private val spec: FigureSpec,
    private val key: String,
    private val motion: Motion,
    private val o: Pose,
    private val top: Double,
    private val floor: Double,
) {
    private val front = motion.front

    private fun line(ink: Ink, vararg p: P, width: Double = ink.width) = Polyline(ink, listOf(rounded(*p)), width)
    private fun both(ink: Ink, vararg p: P, width: Double = ink.width) =
        Polyline(ink, listOf(rounded(*p), rounded(*p.map { it.mirrored }.toTypedArray())), width)
    private fun dot(ink: Ink, p: P, radius: Double) = Dot(ink, P(round1(p.x), round1(p.y)), radius)
    private fun P.move(dx: Double, dy: Double) = P(x + dx, y + dy)

    fun build(): List<Shape> = if (front) frontView() else sideView()

    private fun frontView() = buildList {
        val knee = o.knee
        val foot = o.foot
        if (!motion.torsoOnly && knee != null && foot != null) {
            add(both(Ink.Leg, o.hip, knee, foot))
            add(both(Ink.Foot, foot, foot.move(4.0, 1.0)))
        }
        val shoulder = o.shoulder.move(-2.0, 2.0)
        if (!motion.torsoOnly) add(line(Ink.Torso, shoulder, o.hip, o.hip.mirrored, shoulder.mirrored, shoulder))
        addMuscles(arms = false)
        if (key == "flyE") add(line(Ink.Chest, P(40.0, 64.0), P(60.0, 64.0)))
        if (motion.torsoOnly) muscle(BodyPart.Chest, Ink.Main)?.let(::add)
        add(dot(Ink.Head, o.head, 7.0))
        addAll(behind())
        addAll(held())
        add(both(Ink.Arm, o.shoulder, o.elbow, o.hand))
        addMuscles(arms = true)
    }

    private fun sideView() = buildList {
        val knee = o.knee!!
        val foot = o.foot!!
        o.otherLeg?.let { leg ->
            add(line(Ink.FarLeg, o.hip, leg.joint, leg.end))
            add(line(Ink.FarFoot, leg.end, if (motion.otherToe || motion.toe != null) leg.end.move(1.0, 3.0) else leg.end.move(5.0, 1.0)))
        }
        o.otherArm?.let { add(line(Ink.FarArm, o.shoulder, it.joint, it.end)) }
        addAll(behind())
        add(dot(Ink.Head, o.head, 7.0))
        add(line(Ink.Torso, o.shoulder, o.hip))
        add(line(Ink.Leg, o.hip, knee, foot))
        add(line(Ink.Foot, foot, toe(knee, foot)))
        addMuscles(arms = false)
        addAll(held())
        add(line(Ink.Arm, o.shoulder, o.elbow, o.hand))
        addMuscles(arms = true)
    }

    private fun toe(knee: P, foot: P): P = when (val toe = motion.toe) {
        is Toe.At -> toe.point
        Toe.Tip -> foot.move(-2.0, 4.0)
        null -> {
            val sx = foot.x - knee.x
            val sy = foot.y - knee.y
            val d = hypot(sx, sy).let { if (it == 0.0) 1.0 else it }
            val up = if (motion.faceDown && key == "lcurl") -1 else 1
            foot.move(sy / d * 6 * up + sx / d * 1.5, -sx / d * 6 * up + sy / d * 1.5)
        }
    }

    private val noGear = spec.equipment == Equipment.Bodyweight || spec.part == BodyPart.Cardio || key == STANDING

    /** 몸 뒤에 그리는 기구 */
    private fun behind() = buildList {
        val foot2 = o.otherLeg?.end
        if (!noGear) {
            val footCable = motion.footCable
            val cable = cable()
            if (key == "ckick" && footCable != null) {
                add(line(Ink.Cable, foot2!!, footCable))
            } else if (cable != null) {
                add(if (front) both(Ink.Cable, o.hand, cable) else line(Ink.Cable, o.hand, cable))
                add(Dot(Ink.Weight, cable, 2.6))
                if (front) add(Dot(Ink.Weight, cable.mirrored, 2.6))
            }
            if (spec.equipment == Equipment.Smith) {
                val x = if (key == "squat") 46.0 else 36.0
                add(Polyline(Ink.Prop, listOf(listOf(P(x, round1(top + 3)), P(x, floor))), 2.4))
            }
            if (spec.equipment == Equipment.Machine && motion.machine == null && !front && (key == "pull" || key == "dips")) {
                add(line(Ink.Gear, o.foot!!.move(-8.0, 5.0), o.knee!!.move(4.0, if (key == "pull") 16.0 else 18.0), width = 4.0))
            }
        }
        if (key == "pull" || key == "hang") add(Polyline(Ink.Gear, listOf(listOf(P(36.0, 13.0), P(64.0, 4.0))), 3.2))
    }

    private fun cable(): P? = when {
        spec.equipment == Equipment.Cable || key == "rower" || key == "ccrunch" || key == "ckick" ->
            motion.cable ?: standingCables[key]
        spec.equipment == Equipment.Machine && key == "hrow" -> motion.cable
        else -> null
    }

    /** 손이나 몸에 얹는 기구 */
    private fun held() = buildList {
        val hand = o.hand
        if (!noGear) when (spec.equipment) {
            Equipment.Barbell, Equipment.Smith -> if (front) {
                add(line(Ink.Gear, P(8.0, hand.y), P(92.0, hand.y), width = 2.4))
                add(both(Ink.Gear, P(14.0, hand.y - 9), P(14.0, hand.y + 9), width = 5.0))
            } else {
                val at = when (motion.load) {
                    Load.Hand -> hand
                    Load.Shoulder -> o.shoulder.move(-3.0, -2.0)
                    Load.Hip -> o.hip.move(1.0, -9.0)
                }
                add(dot(Ink.Weight, at, 9.0))
                add(dot(Ink.Hub, at, 2.6))
            }
            Equipment.Dumbbell -> if (front) {
                add(both(Ink.Gear, hand.move(0.0, -4.0), hand.move(0.0, 4.0), width = 6.0))
            } else {
                add(line(Ink.Gear, hand.move(-5.0, 0.0), hand.move(5.0, 0.0), width = 2.6))
                add(
                    Polyline(
                        Ink.Gear,
                        listOf(-5.0, 5.0).map { rounded(hand.move(it, -2.6), hand.move(it, 2.6)) },
                        4.0,
                    ),
                )
            }
            Equipment.Kettlebell -> {
                val dx = hand.x - o.shoulder.x
                val dy = hand.y - o.shoulder.y
                val d = hypot(dx, dy)
                add(dot(Ink.Weight, hand.move(dx / d * 6, dy / d * 6), 6.0))
            }
            Equipment.Cable -> if (key != "ckick") addGrip()
            Equipment.Machine -> if (key == "hrow") addGrip() else addMachine()
            Equipment.Bodyweight -> Unit
        }
        if (spec.extraWeight) {
            add(line(Ink.Cable, o.hip, o.hip.move(3.0, 13.0)))
            add(dot(Ink.Weight, o.hip.move(3.0, 17.0), 6.0))
        }
    }

    private fun MutableList<Shape>.addGrip() {
        add(dot(Ink.Weight, o.hand, if (front) 3.0 else 3.4))
        if (front) add(dot(Ink.Weight, o.hand.mirrored, 3.0))
    }

    private fun MutableList<Shape>.addMachine() {
        val hand = o.hand
        val knee = o.knee
        val foot = o.foot
        when {
            motion.machine == Machine.Plate -> add(line(Ink.Gear, foot!!.move(-1.0, -9.0), foot.move(13.0, 8.0), width = 4.0))
            motion.machine == Machine.Roller -> add(
                dot(
                    Ink.Weight,
                    when (key) {
                        "lcurl" -> foot!!.move(1.0, -6.0)
                        "slcurl" -> foot!!.move(-3.0, 6.0)
                        else -> foot!!.move(4.0, -5.0)
                    },
                    3.4,
                ),
            )
            motion.machine == Machine.Pad -> add(line(Ink.Gear, knee!!.move(-6.0, -6.0), knee.move(4.0, -6.0), width = 4.0))
            front && key != "add" && key != "abd" -> add(both(Ink.Gear, hand.move(0.0, -6.0), hand.move(0.0, 4.0), width = 3.0))
            front -> {
                val pad = knee!!.move(if (key == "add") -5.0 else 5.0, 0.0)
                add(dot(Ink.Weight, pad, 3.0))
                add(dot(Ink.Weight, pad.mirrored, 3.0))
            }
            key in handles -> add(line(Ink.Gear, hand.move(1.0, -5.0), hand.move(1.0, 5.0), width = 3.0))
            key == "hack" || key == "calf" -> add(line(Ink.Gear, o.shoulder.move(-5.0, -3.0), o.shoulder.move(5.0, -3.0), width = 4.0))
        }
    }

    private val mainParts = when (spec.part) {
        BodyPart.FullBody -> listOf(BodyPart.Legs, BodyPart.Glutes, BodyPart.Back, BodyPart.Shoulders)
        BodyPart.Cardio -> listOf(BodyPart.Legs, BodyPart.Glutes)
        else -> listOf(spec.part)
    }
    private val helperParts = spec.helpers.filter { it !in mainParts && it in muscles }

    private fun MutableList<Shape>.addMuscles(arms: Boolean) {
        helperParts.filter { (it in armParts) == arms }.mapNotNullTo(this) { muscle(it, Ink.Helper) }
        mainParts.filter { (it in armParts) == arms }.mapNotNullTo(this) { muscle(it, Ink.Main) }
    }

    /** 부위를 나타내는 굵은 선 */
    private fun muscle(part: BodyPart, ink: Ink): Shape? = if (front) frontMuscle(part, ink) else sideMuscle(part, ink)

    private fun frontMuscle(part: BodyPart, ink: Ink): Shape? {
        val height = o.hip.y - o.shoulder.y
        fun torso(x: Double, from: Double, to: Double) = arrayOf(P(50 + x, o.shoulder.y + height * from), P(50 + x, o.shoulder.y + height * to))
        return when (part) {
            BodyPart.Chest -> both(ink, *torso(5.0, .14, .3), width = 7.5)
            BodyPart.Back -> both(ink, *torso(6.0, .15, .6), width = 6.0)
            BodyPart.Shoulders -> both(ink, o.shoulder, o.shoulder.move(.1, 0.0), width = 8.5)
            BodyPart.Biceps, BodyPart.Triceps -> both(ink, lerp(o.shoulder, o.elbow, .3), lerp(o.shoulder, o.elbow, .85), width = 5.0)
            BodyPart.Legs -> o.knee?.let { both(ink, lerp(o.hip, it, .15), lerp(o.hip, it, .9), width = 7.0) }
            BodyPart.Glutes -> both(ink, o.hip.move(1.0, -1.0), o.hip.move(1.1, 0.0), width = 8.0)
            BodyPart.Abs -> line(ink, *torso(0.0, .45, .8), width = 8.0)
            else -> null
        }
    }

    private fun sideMuscle(part: BodyPart, ink: Ink): Shape? {
        val dx = o.hip.x - o.shoulder.x
        val dy = o.hip.y - o.shoulder.y
        val d = hypot(dx, dy)
        val face = if (motion.faceDown) -1 else 1
        val nx = dy / d * face
        val ny = -dx / d * face
        fun torso(from: Double, to: Double, out: Double) =
            listOf(from, to).map { lerp(o.shoulder, o.hip, it).move(nx * out, ny * out) }.toTypedArray()
        return when (part) {
            BodyPart.Chest -> line(ink, *torso(.12, .34, 3.6), width = 6.5)
            BodyPart.Back -> line(ink, *torso(.1, .6, -3.8), width = 6.0)
            BodyPart.Shoulders -> line(ink, o.shoulder, o.shoulder.move(.1, 0.0), width = 9.0)
            BodyPart.Biceps, BodyPart.Triceps -> line(ink, lerp(o.shoulder, o.elbow, .35), lerp(o.shoulder, o.elbow, .85), width = 5.0)
            BodyPart.Legs -> if (motion.calf) {
                line(ink, lerp(o.knee!!, o.foot!!, .12), lerp(o.knee, o.foot, .55), width = 7.0)
            } else {
                line(ink, lerp(o.hip, o.knee!!, .2), lerp(o.hip, o.knee, .88), width = 7.0)
            }
            BodyPart.Glutes -> o.hip.move(-nx * 3, -ny * 3).let { line(ink, it, it.move(.1, 0.0), width = 9.0) }
            BodyPart.Abs -> line(ink, *torso(.46, .84, 3.2), width = 6.0)
            else -> null
        }
    }

    private companion object {
        /** 동작 표에 케이블 위치가 없는 종목 */
        val standingCables = mapOf(
            "curl" to P(84.0, 90.0), "latr" to P(8.0, 90.0), "frontr" to P(22.0, 90.0), "upr" to P(44.0, 90.0), "ohext" to P(22.0, 90.0),
        )
        val handles = setOf("press", "sohp", "csrow", "pcurl", "srow", "lat")
    }
}
