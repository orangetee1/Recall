package com.orangetee.recall

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.orangetee.recall.data.Card
import com.orangetee.recall.data.Deck
import com.orangetee.recall.data.RecallDatabase
import com.orangetee.recall.data.RoomReviews
import com.orangetee.recall.study.Grade
import com.orangetee.recall.study.Schedule
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecallDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "test-${UUID.randomUUID()}.db"
    private val today = LocalDate.of(2026, 12, 31)
    private lateinit var db: RecallDatabase

    @Before fun open() { db = Room.databaseBuilder(context, RecallDatabase::class.java, name).build() }
    @After fun close() {
        db.close()
        context.deleteDatabase(name)
    }

    @Test fun countsAndQueueAgreeAcrossDaysAndDecks() = runBlocking {
        val first = db.decks().insert(Deck("Первая"))
        val second = db.decks().insert(Deck("Вторая"))
        suspend fun add(deck: Long, date: LocalDate) = db.cards().insert(Card(deck, "Q", "A", Schedule(date)))
        val due = add(first, today)
        val overdue = add(first, today.minusDays(1))
        val alsoDue = add(first, today)
        val tomorrow = add(first, today.plusDays(1))
        for ((date, expected) in listOf(
            today.minusDays(1) to listOf(overdue),
            today to listOf(overdue, due, alsoDue),
            today.plusDays(1) to listOf(overdue, due, alsoDue, tomorrow),
        )) {
            val rows = db.decks().summaries(date).first().associateBy { it.deck.id }
            assertEquals(4, rows.getValue(first).total)
            assertEquals(expected.size, rows.getValue(first).due)
            assertEquals(0, rows.getValue(second).total)
            assertEquals(0, rows.getValue(second).due)
            assertEquals(expected, db.cards().dueCards(first, date).map { it.id })
        }
        val other = add(second, today)
        db.decks().rename(first, "Новое имя")
        assertEquals("Новое имя", db.decks().withCards(first).first()!!.deck.name)
        db.decks().delete(first)
        assertNull(db.cards().get(first, overdue))
        assertEquals(listOf(other), db.cards().dueCards(second, today).map { it.id })
    }

    @Test fun gradeIsAtomicAndSurvivesEditingAndReopening() = runBlocking {
        val deck = db.decks().insert(Deck("Колода"))
        val id = db.cards().insert(Card(deck, "Q", "A", Schedule(today)))
        val reviews = RoomReviews(db.cards()) { today }
        val snapshot = reviews.dueCards(deck).single()
        db.cards().edit(deck, id, "Q2", "A2")
        val results = List(2) { async(Dispatchers.Default) { reviews.grade(snapshot, Grade.Good) } }.awaitAll()
        assertEquals(1, results.count { it })
        val graded = db.cards().get(deck, id)!!
        assertEquals("Q2", graded.question)
        assertEquals(today.plusDays(1), graded.schedule.dueDate)
        assertEquals(1L, graded.reviewVersion)
        db.cards().edit(deck, id, "Q3", "A3")
        db.close()
        open()
        assertEquals("A3", db.cards().get(deck, id)!!.answer)
        assertEquals(graded.schedule, db.cards().get(deck, id)!!.schedule)
        assertEquals(emptyList<Card>(), db.cards().dueCards(deck, today))
    }
}
