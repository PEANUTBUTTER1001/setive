package com.setive.core.data

import com.setive.core.domain.exercise.Exercise
import com.setive.core.domain.workout.Starter
import com.setive.core.domain.workout.StarterDay
import com.setive.core.domain.workout.StarterItem

/** 앱에 들어 있는 기본 루틴 */
internal fun starters(exercises: List<Exercise>): List<Starter> {
    val ids = exercises.associate { it.name to it.id }
    fun day(name: String, vararg items: Triple<String, Int, Int>) =
        StarterDay(name, items.map { (exercise, sets, amount) -> StarterItem(ids.getValue(exercise), sets, amount) })
    fun item(exercise: String, sets: Int, amount: Int) = Triple(exercise, sets, amount)
    return listOf(
        Starter(
            "full", "무분할", "하루에 전신을 합니다.",
            listOf(
                day(
                    "전신",
                    item("바벨 스쿼트", 3, 10),
                    item("바벨 벤치프레스", 3, 10),
                    item("랫풀다운", 3, 12),
                    item("오버헤드 프레스", 3, 10),
                    item("레그컬", 3, 12),
                    item("플랭크", 3, 40),
                ),
            ),
        ),
        Starter(
            "split2", "상체·하체 2분할", "이틀에 나눠 합니다.",
            listOf(
                day(
                    "상체",
                    item("바벨 벤치프레스", 3, 10),
                    item("시티드 로우", 3, 12),
                    item("덤벨 숄더 프레스", 3, 10),
                    item("랫풀다운", 3, 12),
                    item("덤벨 컬", 3, 12),
                    item("케이블 푸시다운", 3, 12),
                ),
                day(
                    "하체",
                    item("바벨 스쿼트", 3, 10),
                    item("루마니안 데드리프트", 3, 10),
                    item("레그프레스", 3, 12),
                    item("레그컬", 3, 12),
                    item("스탠딩 카프 레이즈", 3, 15),
                    item("크런치", 3, 15),
                ),
            ),
        ),
        Starter(
            "split3", "밀기·당기기·하체 3분할", "사흘에 나눠 합니다.",
            listOf(
                day(
                    "밀기",
                    item("바벨 벤치프레스", 3, 10),
                    item("인클라인 덤벨 프레스", 3, 10),
                    item("덤벨 숄더 프레스", 3, 10),
                    item("사이드 레터럴 레이즈", 3, 15),
                    item("케이블 푸시다운", 3, 12),
                ),
                day(
                    "당기기",
                    item("랫풀다운", 3, 12),
                    item("바벨 로우", 3, 10),
                    item("시티드 로우", 3, 12),
                    item("페이스 풀", 3, 15),
                    item("바벨 컬", 3, 12),
                ),
                day(
                    "하체",
                    item("바벨 스쿼트", 3, 10),
                    item("레그프레스", 3, 12),
                    item("루마니안 데드리프트", 3, 10),
                    item("레그 익스텐션", 3, 12),
                    item("레그컬", 3, 12),
                    item("스탠딩 카프 레이즈", 3, 15),
                ),
            ),
        ),
    )
}
