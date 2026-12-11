package com.orangetee.recall.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import java.time.LocalDate

@Dao
interface CardDao {
    @Insert
    suspend fun insert(card: Card): Long

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND id = :id")
    suspend fun get(deckId: Long, id: Long): Card?

    @Query("UPDATE cards SET question = :question, answer = :answer WHERE deckId = :deckId AND id = :id")
    suspend fun edit(deckId: Long, id: Long, question: String, answer: String): Int

    @Query("DELETE FROM cards WHERE deckId = :deckId AND id = :id")
    suspend fun delete(deckId: Long, id: Long)

    @Query("SELECT * FROM cards WHERE deckId = :deckId AND dueDate <= :today ORDER BY dueDate, id")
    suspend fun dueCards(deckId: Long, today: LocalDate): List<Card>

    @Query("""
        UPDATE cards SET repetitions = :repetitions, intervalDays = :intervalDays,
            easeFactor = :easeFactor, dueDate = :dueDate, reviewVersion = reviewVersion + 1
        WHERE id = :id AND reviewVersion = :expectedVersion
    """)
    suspend fun recordReview(
        id: Long,
        expectedVersion: Long,
        repetitions: Int,
        intervalDays: Long,
        easeFactor: Double,
        dueDate: LocalDate,
    ): Int
}
