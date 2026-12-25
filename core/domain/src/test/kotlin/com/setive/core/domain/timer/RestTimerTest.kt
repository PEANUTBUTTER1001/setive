package com.setive.core.domain.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RestTimerTest {
    private val t0 = 1_000_000L
    private val started = RestTimer.start(1, 90, t0)

    @Test fun 남은_초는_1초가_다_지나야_줄어든다() {
        assertEquals(90, started.leftSec(t0))
        assertEquals(90, started.leftSec(t0 + 999))
        assertEquals(89, started.leftSec(t0 + 1000))
        assertEquals(1, started.leftSec(t0 + 89_999))
        assertEquals(0, started.leftSec(t0 + 90_000))
        assertEquals(0, started.leftSec(t0 + 500_000))
    }

    @Test fun 일시정지하면_시간이_고정되고_재개하면_이어진다() {
        val paused = started.pause(t0 + 30_400)
        assertEquals(paused.leftMs(t0 + 30_400), paused.leftMs(t0 + 999_999))
        val resumed = paused.resume(t0 + 100_000)
        assertEquals(59_600, resumed.leftMs(t0 + 100_000))
        assertEquals(TimerStatus.Running, resumed.status)
    }

    @Test fun 같은_동작을_두_번_해도_값이_바뀌지_않는다() {
        val paused = started.pause(t0 + 10_000)
        assertEquals(paused, paused.pause(t0 + 50_000))
        assertEquals(started, started.resume(t0 + 50_000))
    }

    @Test fun 실행_중_15초를_늘리고_줄인다() {
        val plus = started.adjust(15, t0 + 10_000)!!
        assertEquals(95, plus.leftSec(t0 + 10_000))
        assertEquals(105, plus.spanSec)
        assertEquals(90, plus.initialSec)
        assertEquals(65, started.adjust(-15, t0 + 10_000)!!.leftSec(t0 + 10_000))
    }

    @Test fun 멈춘_동안_조절해도_멈춘_상태를_유지한다() {
        val p = started.pause(t0 + 40_000).adjust(-15, t0 + 60_000)!!.adjust(15, t0 + 70_000)!!
        assertEquals(TimerStatus.Paused, p.status)
        assertEquals(50, p.leftSec(t0 + 900_000))
    }

    @Test fun 영초_이하로_줄이면_종료_신호를_준다() {
        assertNull(started.adjust(-15, t0 + 75_000))
        assertNull(started.pause(t0 + 80_000).adjust(-15, t0 + 80_000))
        assertEquals(1, started.adjust(-15, t0 + 74_500)!!.leftSec(t0 + 74_500))
    }

    @Test fun 초기화하면_처음_설정값으로_대기한다() {
        val r = started.adjust(15, t0)!!.reset()
        assertEquals(TimerStatus.Ready, r.status)
        assertEquals(90, r.leftSec(t0 + 5_000))
        assertEquals(90, r.spanSec)
    }

    @Test fun 끝난_타이머는_조절되지_않는다() {
        val over = started.over()
        assertEquals(over, over.adjust(15, t0))
        assertEquals(0, over.leftSec(t0))
    }

    @Test fun 같은_부팅에서는_저장된_상태를_그대로_쓴다() {
        val saved = SavedTimer(started, 7, 5_090_000)
        assertEquals(started, saved.restore(7, t0 + 60_000, 5_060_000))
    }

    @Test fun 재부팅하면_시계_시각으로_다시_계산한다() {
        val saved = SavedTimer(started, 7, 5_090_000)
        val r = saved.restore(8, 20_000, 5_060_000)
        assertEquals(30, r.leftSec(20_000))
        assertEquals(TimerStatus.Over, saved.restore(8, 20_000, 5_090_001).status)
        // 시계를 과거로 돌려도 전체 길이보다 길어지지 않음
        assertEquals(90, saved.restore(8, 20_000, 1_000_000).leftSec(20_000))
    }

    @Test fun 멈춘_타이머는_재부팅해도_그대로다() {
        val paused = started.pause(t0 + 30_000)
        assertEquals(paused, SavedTimer(paused, 7, 0).restore(8, 10, 99))
    }

    private val timed = RestTimer.start(1, 40, t0, RestLabel("i", "s", "플랭크 1세트", ""), timed = true)

    @Test fun 운동_시간은_준비_5초_뒤부터_잰다() {
        assertEquals(5, timed.shownSec(t0))
        assertEquals(0, timed.measuredSec(t0 + 4_999))
        assertEquals(1, timed.shownSec(t0 + 4_999))
        assertEquals(40, timed.shownSec(t0 + 5_000))
        assertEquals(0, timed.measuredSec(t0 + 5_999))
        assertEquals(25, timed.measuredSec(t0 + 30_999))
        assertEquals(40, timed.measuredSec(t0 + 45_000))
    }

    @Test fun 준비_시간을_정하거나_없앨_수_있다() {
        val label = RestLabel("i", "s", "플랭크 1세트", "")
        val long = RestTimer.start(1, 40, t0, label, timed = true, prepareSec = 10)
        assertEquals(10, long.shownSec(t0))
        assertTrue(long.isPreparing(t0 + 9_999))
        assertEquals(40, long.shownSec(t0 + 10_000))
        val none = RestTimer.start(1, 40, t0, label, timed = true, prepareSec = 0)
        assertEquals(false, none.isPreparing(t0))
        assertEquals(40, none.shownSec(t0))
        assertEquals(12, none.measuredSec(t0 + 12_000))
        // 재부팅한 뒤 시계가 과거여도 정한 준비 시간까지만
        assertEquals(50, SavedTimer(long, 7, 5_050_000).restore(8, 20_000, 1_000_000).leftSec(20_000))
        assertEquals(40, SavedTimer(none, 7, 5_040_000).restore(8, 20_000, 1_000_000).leftSec(20_000))
        // 초기화하면 준비가 남지 않음
        assertEquals(0, long.reset().prepareSec)
    }

    @Test fun 준비_시간은_0초부터_60초까지다() {
        assertEquals(listOf(0, 7, 60), listOf("0", "7", "60").map(::parsePrepare))
        listOf("", "61", "a", "-1").forEach { assertNull(it, parsePrepare(it)) }
        assertEquals("없음", prepareText(0))
        assertEquals("5초", prepareText(5))
    }

    @Test fun 운동_시간을_조절하면_잴_시간이_바뀐다() {
        val plus = timed.adjust(15, t0 + 10_000)!!
        assertEquals(55, plus.spanSec)
        assertEquals(5, plus.measuredSec(t0 + 10_000))
        assertEquals(20, timed.adjust(-15, t0 + 10_000)!!.shownSec(t0 + 10_000))
        assertNull(timed.adjust(-15, t0 + 31_000))
        // 준비 중에 잴 시간을 없애는 조절은 무시
        val short = timed.adjust(-15, t0)!!.adjust(-15, t0)!!
        assertEquals(10, short.spanSec)
        assertEquals(short, short.adjust(-15, t0))
    }

    @Test fun 재던_세트는_재부팅해도_원래_끝날_시각을_지킨다() {
        val saved = SavedTimer(timed, 7, 5_045_000)
        assertEquals(43, saved.restore(8, 20_000, 5_002_000).leftSec(20_000))
        val over = saved.restore(8, 20_000, 5_055_000)
        assertTrue(over.awaitsFinish)
        assertEquals(10_000, 20_000 - over.endAt)
        // 완료하기 전에 한 번 더 꺼짐
        assertEquals(12_000, 9_000 - SavedTimer(over, 8, 5_045_000).restore(9, 9_000, 5_057_000).endAt)
        // 시계를 과거로 돌려도 준비와 잴 시간보다 길어지지 않음
        assertEquals(45, saved.restore(8, 20_000, 1_000_000).leftSec(20_000))
    }

    @Test fun 시간_문구() {
        assertEquals("01:30", clockText(90))
        assertEquals("00:05", clockText(5))
        assertEquals("62:03", clockText(3723))
        assertEquals("90초", durationText(90))
        assertEquals("2분", durationText(120))
        assertEquals("2분 30초", durationText(150))
    }

    @Test fun 직접_입력은_1초부터_60분까지다() {
        assertEquals(90, parseDuration("1", "30"))
        assertEquals(45, parseDuration("", "45"))
        assertEquals(3600, parseDuration("60", ""))
        assertEquals(90, parseDuration("0", "90"))
        listOf("" to "", "0" to "0", "60" to "1", "a" to "1", "1" to "-5").forEach { (m, s) ->
            assertNull("$m:$s", parseDuration(m, s))
        }
    }

    @Test fun 구간_막대는_프로토타입과_같은_단위로_나뉜다() {
        val b = timerBlocks(100, 40_000)
        assertEquals(7, b.size)
        assertEquals(10 / 15f, b.last().weight, 1e-4f)
        assertEquals(listOf(1f, 1f), b.take(2).map { it.fill })
        assertEquals(10 / 15f, b[2].fill, 1e-4f)
        assertTrue(b.drop(3).all { it.fill == 0f })
        assertEquals(20, timerBlocks(600, 0).size)
        assertEquals(16, timerBlocks(960, 0).size)
    }
}
