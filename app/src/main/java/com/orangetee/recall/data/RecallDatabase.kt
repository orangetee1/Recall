package com.orangetee.recall.data

import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.orangetee.recall.study.Schedule
import java.time.LocalDate

@Entity(tableName = "decks")
data class Deck(
    val name: String,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
)

@Entity(
    tableName = "cards",
    foreignKeys = [ForeignKey(
        entity = Deck::class,
        parentColumns = ["id"],
        childColumns = ["deckId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["deckId", "dueDate"])],
)
data class Card(
    val deckId: Long,
    val question: String,
    val answer: String,
    @Embedded val schedule: Schedule,
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val reviewVersion: Long = 0,
)

data class DeckSummary(
    @Embedded val deck: Deck,
    val total: Int,
    val due: Int,
)

data class DeckWithCards(
    @Embedded val deck: Deck,
    @Relation(parentColumn = "id", entityColumn = "deckId") val cards: List<Card>,
)

class DateConverters {
    @TypeConverter fun toDay(date: LocalDate): Long = date.toEpochDay()
    @TypeConverter fun fromDay(day: Long): LocalDate = LocalDate.ofEpochDay(day)
}

@Database(entities = [Deck::class, Card::class], version = 1)
@TypeConverters(DateConverters::class)
abstract class RecallDatabase : RoomDatabase() {
    abstract fun decks(): DeckDao
    abstract fun cards(): CardDao
}
