package com.orangetee.recall.data

import com.orangetee.recall.study.Grade
import com.orangetee.recall.study.afterReview
import java.time.LocalDate

interface Reviews {
    suspend fun dueCards(deckId: Long): List<Card>
    suspend fun grade(card: Card, grade: Grade): Boolean
}

class RoomReviews(
    private val cards: CardDao,
    private val today: () -> LocalDate = LocalDate::now,
) : Reviews {
    override suspend fun dueCards(deckId: Long) = cards.dueCards(deckId, today())

    override suspend fun grade(card: Card, grade: Grade): Boolean {
        val next = card.schedule.afterReview(grade, today())

        return cards.recordReview(
            card.id, card.reviewVersion, next.repetitions, next.intervalDays, next.easeFactor, next.dueDate,
        ) == 1
    }
}
