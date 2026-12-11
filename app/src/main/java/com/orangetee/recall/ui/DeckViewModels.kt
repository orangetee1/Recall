package com.orangetee.recall.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orangetee.recall.data.Deck
import com.orangetee.recall.data.DeckDao
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Failed : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScreenQuery<T>(query: Flow<T>, scope: CoroutineScope) {
    private val attempts = MutableStateFlow(0)

    val state = attempts.flatMapLatest {
        query.map<T, LoadState<T>> { LoadState.Ready(it) }
            .onStart { emit(LoadState.Loading) }
            .catch { emit(LoadState.Failed) }
    }.stateIn(scope, SharingStarted.WhileSubscribed(), LoadState.Loading)

    fun retry() { attempts.value++ }
}

enum class DeckAction { Create, Rename, Delete }

data class DeckDialogState(
    val action: DeckAction,
    val deckId: Long = 0,
    val name: String = "",
    val busy: Boolean = false,
    val failed: Boolean = false,
) {
    val canSubmit get() = !busy && (action == DeckAction.Delete || name.isNotBlank())
}

@OptIn(ExperimentalCoroutinesApi::class)
class DecksViewModel(private val decks: DeckDao, dates: Flow<LocalDate>) : ViewModel() {
    val list = ScreenQuery(dates.flatMapLatest(decks::summaries), viewModelScope)
    private val _dialog = MutableStateFlow<DeckDialogState?>(null)
    val dialog = _dialog.asStateFlow()
    private val _createdDeck = MutableStateFlow<Long?>(null)
    val createdDeck = _createdDeck.asStateFlow()

    fun open(action: DeckAction, deck: Deck? = null) {
        _dialog.value = DeckDialogState(action, deck?.id ?: 0, deck?.name.orEmpty())
    }

    fun changeName(name: String) {
        val current = _dialog.value ?: return
        if (!current.busy) _dialog.value = current.copy(name = name, failed = false)
    }

    fun dismiss() {
        if (_dialog.value?.busy != true) _dialog.value = null
    }

    fun consumeCreatedDeck() { _createdDeck.value = null }

    fun submit() {
        val form = _dialog.value ?: return
        if (!form.canSubmit) return
        _dialog.value = form.copy(busy = true, failed = false)
        viewModelScope.launch {
            try {
                when (form.action) {
                    DeckAction.Create -> _createdDeck.value = decks.insert(Deck(form.name.trim()))
                    DeckAction.Rename -> decks.rename(form.deckId, form.name.trim())
                    DeckAction.Delete -> decks.delete(form.deckId)
                }
                _dialog.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dialog.value = form.copy(failed = true)
            }
        }
    }
}

class DeckViewModel(deckId: Long, decks: DeckDao) : ViewModel() {
    val detail = ScreenQuery(decks.withCards(deckId), viewModelScope)
}
