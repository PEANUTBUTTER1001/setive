package com.setive.core.domain.exercise

/** 운동 부위. 화면에 나오는 순서 */
enum class BodyPart(val label: String) {
    Chest("가슴"),
    Back("등"),
    Shoulders("어깨"),
    Biceps("이두"),
    Triceps("삼두"),
    Legs("하체"),
    Glutes("둔근"),
    Abs("복부"),
    FullBody("전신"),
    Cardio("유산소"),
}

/** 운동 기구. 화면에 나오는 순서 */
enum class Equipment(val label: String) {
    Barbell("바벨"),
    Dumbbell("덤벨"),
    Machine("머신"),
    Cable("케이블"),
    Smith("스미스"),
    Kettlebell("케틀벨"),
    Bodyweight("맨몸"),
}
