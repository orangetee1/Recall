package com.orangetee.recall.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orangetee.recall.data.Card
import com.orangetee.recall.data.CardDao
import com.orangetee.recall.study.Schedule
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class EditorPhase { Loading, LoadError, Missing, Ready, Saving, Done }

data class EditorState(
    val question: String = "",
    val answer: String = "",
    val phase: EditorPhase = EditorPhase.Ready,
    val writeFailed: Boolean = false,
) {
    val canSave get() = phase == EditorPhase.Ready && question.isNotBlank() && answer.isNotBlank()
}

class CardEditorViewModel(
    private val deckId: Long,
    private val cardId: Long?,
    private val cards: CardDao,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val _state = MutableStateFlow(EditorState(phase = EditorPhase.Loading))
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.value = EditorState(phase = EditorPhase.Loading)
        viewModelScope.launch {
            try {
                val card = cardId?.let { cards.get(deckId, it) }
                _state.value = if (cardId != null && card == null) {
                    EditorState(phase = EditorPhase.Missing)
                } else {
                    EditorState(
                        question = savedState["question"] ?: card?.question.orEmpty(),
                        answer = savedState["answer"] ?: card?.answer.orEmpty(),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = EditorState(phase = EditorPhase.LoadError)
            }
        }
    }

    fun edit(question: String = _state.value.question, answer: String = _state.value.answer) {
        if (_state.value.phase != EditorPhase.Ready) return
        savedState["question"] = question
        savedState["answer"] = answer
        _state.value = EditorState(question, answer)
    }

    fun save() {
        val form = _state.value
        if (!form.canSave) return
        write {
            val question = form.question.trim()
            val answer = form.answer.trim()
            if (cardId == null) {
                cards.insert(Card(deckId, question, answer, Schedule(LocalDate.now())))
                EditorPhase.Done
            } else if (cards.edit(deckId, cardId, question, answer) == 1) {
                EditorPhase.Done
            } else {
                EditorPhase.Missing
            }
        }
    }

    fun delete() {
        val id = cardId ?: return
        write {
            cards.delete(deckId, id)
            EditorPhase.Done
        }
    }

    private fun write(operation: suspend () -> EditorPhase) {
        val form = _state.value
        if (form.phase != EditorPhase.Ready) return
        _state.value = form.copy(phase = EditorPhase.Saving, writeFailed = false)
        viewModelScope.launch {
            try {
                _state.value = form.copy(phase = operation())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = form.copy(writeFailed = true)
            }
        }
    }
}
