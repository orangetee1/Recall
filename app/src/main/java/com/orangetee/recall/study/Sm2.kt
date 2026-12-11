package com.orangetee.recall.study

import java.time.LocalDate
import kotlin.math.ceil

enum class Grade(val quality: Int) {
    Again(0), Hard(3), Good(4), Easy(5)
}

data class Schedule(
    val dueDate: LocalDate,
    val repetitions: Int = 0,
    val intervalDays: Long = 0,
    val easeFactor: Double = 2.5,
)

fun Schedule.afterReview(grade: Grade, today: LocalDate): Schedule {
    val difficulty = 5 - grade.quality
    val nextEase = easeFactor + 0.1 - difficulty * (0.08 + difficulty * 0.02)
    val nextRepetitions = if (grade == Grade.Again) 0 else repetitions + 1
    val nextInterval = when (nextRepetitions) {
        0, 1 -> 1L
        2 -> 6L
        else -> ceil(intervalDays * easeFactor).toLong()
    }
    return Schedule(
        dueDate = today.plusDays(nextInterval),
        repetitions = nextRepetitions,
        intervalDays = nextInterval,
        easeFactor = nextEase.coerceAtLeast(1.3),
    )
}
