package com.orangetee.recall.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface DeckDao {
    @Query("""
        SELECT decks.*, COUNT(cards.id) AS total,
               COUNT(CASE WHEN dueDate <= :today THEN 1 END) AS due
        FROM decks LEFT JOIN cards ON cards.deckId = decks.id
        GROUP BY decks.id ORDER BY decks.name COLLATE NOCASE, decks.id
    """)
    fun summaries(today: LocalDate): Flow<List<DeckSummary>>

    @Transaction
    @Query("SELECT * FROM decks WHERE id = :deckId")
    fun withCards(deckId: Long): Flow<DeckWithCards?>

    @Insert
    suspend fun insert(deck: Deck): Long

    @Query("UPDATE decks SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM decks WHERE id = :id")
    suspend fun delete(id: Long)
}
