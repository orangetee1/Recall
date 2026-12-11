package com.orangetee.recall.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orangetee.recall.data.Card
import com.orangetee.recall.data.Reviews
import com.orangetee.recall.study.Grade
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ReviewState {
    data object Loading : ReviewState
    data object LoadError : ReviewState
    data object Empty : ReviewState
    data class Finished(val reviewed: Int) : ReviewState
    data class Showing(
        val card: Card,
        val position: Int,
        val total: Int,
        val answerVisible: Boolean = false,
        val saving: Boolean = false,
        val saveFailed: Boolean = false,
    ) : ReviewState
}

class ReviewViewModel(
    private val deckId: Long,
    private val reviews: Reviews,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow<ReviewState>(ReviewState.Loading)
    val state = _state.asStateFlow()
    private var queue = emptyList<Card>()
    private var reviewed = 0

    init { load() }

    fun load() {
        _state.value = ReviewState.Loading
        viewModelScope.launch {
            try {
                queue = reviews.dueCards(deckId)
                _state.value = if (queue.isEmpty()) ReviewState.Empty else showCard(0)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = ReviewState.LoadError
            }
        }
    }

    private fun showCard(index: Int): ReviewState.Showing {
        val card = queue[index]
        return ReviewState.Showing(
            card, index + 1, queue.size,
            answerVisible = savedState.get<Long>("openCard") == card.id &&
                savedState.get<Long>("openVersion") == card.reviewVersion,
        )
    }

    fun reveal(id: Long) {
        val current = _state.value as? ReviewState.Showing ?: return
        if (current.card.id != id) return
        savedState["openCard"] = id
        savedState["openVersion"] = current.card.reviewVersion
        _state.value = current.copy(answerVisible = true)
    }

    fun rate(id: Long, grade: Grade) {
        val current = _state.value as? ReviewState.Showing ?: return
        if (current.card.id != id || !current.answerVisible || current.saving) return
        _state.value = current.copy(saving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                if (reviews.grade(current.card, grade)) reviewed++
                savedState.remove<Long>("openCard")
                savedState.remove<Long>("openVersion")
                _state.value = if (current.position == queue.size) {
                    ReviewState.Finished(reviewed)
                } else {
                    showCard(current.position)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = current.copy(saving = false, saveFailed = true)
            }
        }
    }
}
