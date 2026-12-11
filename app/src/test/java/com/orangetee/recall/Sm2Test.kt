package com.orangetee.recall

import com.orangetee.recall.study.Grade
import com.orangetee.recall.study.Schedule
import com.orangetee.recall.study.afterReview
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Sm2Test {
    private val today = LocalDate.of(2026, 11, 24)

    @Test fun firstTwoSuccessesUseFixedIntervalsFromTheReviewDate() {
        for (grade in listOf(Grade.Hard, Grade.Good, Grade.Easy)) {
            val first = Schedule(today.minusDays(3)).afterReview(grade, today)
            val second = first.afterReview(grade, first.dueDate)
            assertEquals(today.plusDays(1), first.dueDate)
            assertEquals(today.plusDays(7), second.dueDate)
            assertEquals(2, second.repetitions)
        }
    }

    @Test fun easeControlsLaterIntervalsWhichRoundUp() {
        fun third(grade: Grade): Schedule {
            var schedule = Schedule(today)
            repeat(3) { schedule = schedule.afterReview(grade, schedule.dueDate) }
            return schedule
        }
        assertEquals(14L, third(Grade.Hard).intervalDays)
        assertEquals(15L, third(Grade.Good).intervalDays)
        assertEquals(17L, third(Grade.Easy).intervalDays)
        assertEquals(2.5, third(Grade.Good).easeFactor, 1e-10)
    }

    @Test fun againRestartsTheSeriesAndFloorsEase() {
        val old = Schedule(today, repetitions = 5, intervalDays = 49, easeFactor = 1.6)
        val missed = old.afterReview(Grade.Again, today)
        assertEquals(0, missed.repetitions)
        assertEquals(today.plusDays(1), missed.dueDate)
        assertEquals(1.3, missed.easeFactor, 1e-10)
        val next = missed.afterReview(Grade.Good, missed.dueDate)
        assertEquals(1, next.repetitions)
        assertEquals(1L, next.intervalDays)
        assertTrue(next.easeFactor < 2.5)
    }
}
