package com.setive.core.designsystem.figure

import androidx.compose.runtime.Immutable
import com.setive.core.domain.exercise.BodyPart
import com.setive.core.domain.exercise.Equipment
import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.exercise.RecordType
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sqrt

/** 동작 그림 하나를 정하는 값. [motion]은 동작 표의 이름이며 표에 없으면 서 있는 자세 */
@Immutable
data class FigureSpec(
    val motion: String,
    val part: BodyPart,
    val helpers: List<BodyPart> = emptyList(),
    val equipment: Equipment = Equipment.Bodyweight,
    /** 맨몸 동작에 원판을 매다는 종목 */
    val extraWeight: Boolean = false,
)

fun Exercise.figure() = FigureSpec(motion, part, helpers, equipment, extraWeight = type == RecordType.AddedWeight)

/** 앱에 들어 있는 동작 이름 */
val motionNames: Set<String> get() = motions.keys

internal const val STANDING = "stand"

internal data class P(val x: Double, val y: Double) {
    /** 정면 그림에서 몸의 반대쪽 */
    val mirrored get() = P(100 - x, y)
}

/** 바닥에 놓인 기구 */
internal sealed interface Prop
internal class Bar(val x: Double, val y: Double, val width: Double, val height: Double) : Prop
internal class Line(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val width: Double = 2.4) : Prop
internal class Wheel(val x: Double, val y: Double, val radius: Double) : Prop
internal class Axle(val x: Double, val y: Double, val radius: Double) : Prop

/** 바벨이 놓이는 자리 */
internal enum class Load { Hand, Shoulder, Hip }

/** 머신에서 몸에 닿는 부분 */
internal enum class Machine { Plate, Roller, Pad }

internal sealed interface Toe {
    data object Tip : Toe
    class At(val point: P) : Toe
}

internal class Motion(
    from: String,
    to: String,
    val front: Boolean = false,
    val props: List<Prop> = emptyList(),
    val cable: P? = null,
    val footCable: P? = null,
    val faceDown: Boolean = false,
    otherFrom: String? = null,
    otherTo: String? = null,
    val toe: Toe? = null,
    val otherToe: Boolean = false,
    val load: Load = Load.Hand,
    /** 멈춘 작은 그림에 끝 자세를 씀 */
    val stillAtEnd: Boolean = false,
    /** 다리 근육을 종아리에 표시 */
    val calf: Boolean = false,
    val floor: Double? = null,
    val knee: Double = 1.0,
    val elbow: Double = -1.0,
    val torsoOnly: Boolean = false,
    val head: P? = null,
    val noFloor: Boolean = false,
    val otherHand: P? = null,
    val machine: Machine? = null,
) {
    private val a = points(from)
    private val b = points(to)
    private val otherA = otherFrom?.let(::points)
    private val otherB = otherTo?.let(::points)

    private fun points(text: String) = text.split(' ').map { point ->
        if (point == "-") null else point.split(',').let { P(it[0].toDouble(), it[1].toDouble()) }
    }

    /** 두 자세 사이의 [t] 지점. 0은 처음, 1은 끝 */
    fun pose(t: Double): Pose = if (front) frontPose(t) else sidePose(t)

    private fun between(i: Int, t: Double): P? {
        val from = a.getOrNull(i) ?: return null
        val to = b.getOrNull(i) ?: return null
        return lerp(from, to, t)
    }

    private fun frontPose(t: Double): Pose {
        fun center(p: P) = P(50 + p.x, p.y)
        val hip = center(between(0, t)!!)
        val shoulder = center(between(1, t)!!)
        val hand = center(between(2, t)!!)
        val foot = between(3, t)?.let(::center)

        var arm = if (between(4, t) != null) Limb(center(between(4, t)!!), hand) else reach(shoulder, hand, ARM, 1.0)
        if ((a.getOrNull(4) == null) != (b.getOrNull(4) == null)) {
            fun elbow(p: List<P?>) = p.getOrNull(4)?.let(::center) ?: reach(center(p[1]!!), center(p[2]!!), ARM, 1.0).joint
            arm = Limb(lerp(elbow(a), elbow(b), t), hand)
        }
        var knee = foot?.let { between(5, t)?.let(::center) ?: lerp(hip, it, .5) }
        if (foot != null && (a.getOrNull(5) == null) != (b.getOrNull(5) == null)) {
            fun bent(p: List<P?>) = p.getOrNull(5)?.let(::center) ?: lerp(center(p[0]!!), center(p[3]!!), .5)
            knee = lerp(bent(a), bent(b), t)
        }
        return Pose(hip, shoulder, arm.joint, arm.end, head ?: P(50.0, shoulder.y - 13), knee, foot)
    }

    private fun sidePose(t: Double): Pose {
        val hip = between(0, t)!!
        val shoulder = between(1, t)!!
        val hand = between(2, t)!!
        val arm = if (a.getOrNull(4) != null || b.getOrNull(4) != null) {
            fun bent(p: List<P?>) = p.getOrNull(4) ?: reach(p[1]!!, p[2]!!, ARM, elbow).joint
            var joint = lerp(bent(a), bent(b), t)
            val upper = hypot(joint.x - shoulder.x, joint.y - shoulder.y)
            joint = lerp(shoulder, joint, if (upper > 16) 16 / upper else 1.0)
            val lower = hypot(hand.x - joint.x, hand.y - joint.y)
            Limb(joint, if (lower > 17) lerp(joint, hand, 17 / lower) else hand)
        } else {
            reach(shoulder, hand, ARM, elbow)
        }
        val foot = between(3, t)!!
        val leg = between(5, t)?.let { Limb(it, foot) } ?: reach(hip, foot, LEG, knee)

        val dx = shoulder.x - hip.x
        val dy = shoulder.y - hip.y
        val d = hypot(dx, dy)
        val face = if (faceDown) -1 else 1
        val headAt = P(shoulder.x + dx / d * 12 + face * (-dy / d) * 2, shoulder.y + dy / d * 12 + face * (dx / d) * 2)

        val other = if (otherA != null && otherB != null) {
            fun joint(p: List<P?>, q: List<P?>) = q.getOrNull(1) ?: reach(p[0]!!, q[0]!!, LEG, knee).joint
            fun end(p: List<P?>, q: List<P?>) = if (q.getOrNull(1) != null) q[0]!! else reach(p[0]!!, q[0]!!, LEG, 1.0).end
            Limb(lerp(joint(a, otherA), joint(b, otherB), t), lerp(end(a, otherA), end(b, otherB), t))
        } else {
            null
        }
        return Pose(hip, shoulder, arm.joint, arm.end, headAt, leg.joint, leg.end, other, otherHand?.let { reach(shoulder, it, ARM, -1.0) })
    }

    private companion object {
        const val ARM = 15.0
        const val LEG = 20.0
    }
}

internal class Limb(val joint: P, val end: P)

internal class Pose(
    val hip: P,
    val shoulder: P,
    val elbow: P,
    val hand: P,
    val head: P,
    val knee: P?,
    val foot: P?,
    val otherLeg: Limb? = null,
    val otherArm: Limb? = null,
) {
    val all get() = listOfNotNull(hip, shoulder, elbow, hand, head, knee, foot, otherLeg?.joint, otherLeg?.end, otherArm?.joint, otherArm?.end)
}

internal fun lerp(a: P, b: P, t: Double) = P(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

/** 두 마디 관절. 끝점이 닿지 않으면 뻗을 수 있는 만큼만 */
private fun reach(from: P, target: P, bone: Double, side: Double): Limb {
    var dx = target.x - from.x
    var dy = target.y - from.y
    var d = hypot(dx, dy).let { if (it == 0.0) .01 else it }
    var end = target
    if (d > bone * 2) {
        val k = bone * 2 / d
        end = P(from.x + dx * k, from.y + dy * k)
        dx *= k
        dy *= k
        d = bone * 2
    }
    val along = d * d / (2 * d)
    val height = sqrt(max(0.0, bone * bone - along * along))
    val ux = dx / d
    val uy = dy / d
    return Limb(P(from.x + ux * along + uy * height * side, from.y + uy * along - ux * height * side), end)
}

/** 프로토타입과 같은 소수 첫째 자리 반올림 */
internal fun round1(v: Double) = floor(v * 10 + .5) / 10
