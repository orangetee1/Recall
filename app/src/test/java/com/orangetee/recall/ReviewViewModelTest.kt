package com.orangetee.recall

import androidx.lifecycle.SavedStateHandle
import com.orangetee.recall.data.Card
import com.orangetee.recall.data.Reviews
import com.orangetee.recall.study.Grade
import com.orangetee.recall.study.Schedule
import com.orangetee.recall.ui.ReviewState
import com.orangetee.recall.ui.ReviewViewModel
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val cards = (1L..2L).map { Card(1, "Q$it", "A$it", Schedule(LocalDate.of(2026, 11, 24)), id = it) }
    private val pending = cards.toMutableList()
    private var failWrite = false
    private var failRead = false
    private var writes = 0
    private val reviews = object : Reviews {
        override suspend fun dueCards(deckId: Long): List<Card> {
            if (failRead) throw IOException()
            return pending.toList()
        }

        override suspend fun grade(card: Card, grade: Grade): Boolean {
            writes++
            if (failWrite) throw IOException()
            return pending.remove(card)
        }
    }

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun model(savedState: SavedStateHandle = SavedStateHandle()): ReviewViewModel =
        ReviewViewModel(1, reviews, savedState).also { dispatcher.scheduler.runCurrent() }

    @Test fun hiddenStaleAndDoubleTapsCannotGradeAnExtraCard() {
        val vm = model()
        vm.rate(1, Grade.Good)
        dispatcher.scheduler.runCurrent()
        assertEquals(0, writes)
        vm.reveal(1)
        vm.rate(1, Grade.Again)
        vm.rate(1, Grade.Easy)
        assertTrue((vm.state.value as ReviewState.Showing).saving)
        dispatcher.scheduler.runCurrent()
        assertEquals(1, writes)
        val second = vm.state.value as ReviewState.Showing
        assertEquals(2, second.position)
        assertEquals(2, second.total)
        assertFalse(second.answerVisible)
        vm.reveal(2)
        vm.rate(1, Grade.Hard)
        vm.rate(2, Grade.Easy)
        dispatcher.scheduler.runCurrent()
        assertEquals(2, writes)
        assertEquals(ReviewState.Finished(2), vm.state.value)
    }

    @Test fun failedWriteKeepsTheOpenAnswerForRetry() {
        val vm = model()
        vm.reveal(1)
        failWrite = true
        vm.rate(1, Grade.Good)
        dispatcher.scheduler.runCurrent()
        val state = vm.state.value as ReviewState.Showing
        assertTrue(state.answerVisible && state.saveFailed && !state.saving)
        assertEquals(1, state.position)
        failWrite = false
        vm.rate(1, Grade.Good)
        dispatcher.scheduler.runCurrent()
        assertEquals(2, (vm.state.value as ReviewState.Showing).position)
    }

    @Test fun recreatedModelReadsCommittedCardsEvenWithOlderSavedState() {
        val vm = model()
        vm.reveal(1)
        val beforeCommit = SavedStateHandle(mapOf("openCard" to 1L, "openVersion" to 0L))
        assertTrue((model(beforeCommit).state.value as ReviewState.Showing).answerVisible)
        vm.rate(1, Grade.Hard)
        dispatcher.scheduler.runCurrent()
        val resumed = model(beforeCommit).state.value as ReviewState.Showing
        assertEquals(2L, resumed.card.id)
        assertEquals(1, resumed.total)
        assertFalse(resumed.answerVisible)
    }

    @Test fun aLaterReviewOfTheSameCardStartsWithTheQuestion() {
        val saved = SavedStateHandle()
        model(saved).reveal(1)
        pending[0] = cards.first().copy(reviewVersion = 1)
        val nextReview = model(saved).state.value as ReviewState.Showing
        assertEquals(1L, nextReview.card.id)
        assertFalse(nextReview.answerVisible)
    }

    @Test fun emptyAndFailedQueriesHaveSeparateStates() {
        failRead = true
        val vm = model()
        assertEquals(ReviewState.LoadError, vm.state.value)
        failRead = false
        pending.clear()
        vm.load()
        dispatcher.scheduler.runCurrent()
        assertEquals(ReviewState.Empty, vm.state.value)
    }

    @Test fun aCardAlreadyGradedElsewhereDoesNotCountTwice() {
        val vm = model()
        pending.removeAt(0)
        for (id in 1L..2L) {
            vm.reveal(id)
            vm.rate(id, Grade.Good)
            dispatcher.scheduler.runCurrent()
        }
        assertEquals(ReviewState.Finished(1), vm.state.value)
    }
}
