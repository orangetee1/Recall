package com.orangetee.recall.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.orangetee.recall.AppContainer
import kotlinx.serialization.Serializable

@Serializable private data object LibraryRoute
@Serializable private data class DeckRoute(val deckId: Long)
@Serializable private data class EditorRoute(val deckId: Long, val cardId: Long? = null)
@Serializable private data class ReviewRoute(val deckId: Long)

@Composable
fun RecallNavHost(container: AppContainer) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = LibraryRoute) {
        composable<LibraryRoute> {
            val vm = viewModel { DecksViewModel(container.decks, container.dates) }
            val state by vm.list.state.collectAsStateWithLifecycle()
            val dialog by vm.dialog.collectAsStateWithLifecycle()
            val created by vm.createdDeck.collectAsStateWithLifecycle()
            LaunchedEffect(created) {
                created?.let { id ->
                    vm.consumeCreatedDeck()
                    nav.navigate(DeckRoute(id)) { launchSingleTop = true }
                }
            }
            DecksScreen(state, { nav.navigate(DeckRoute(it)) { launchSingleTop = true } }, vm::open, vm.list::retry)
            dialog?.let { DeckDialog(it, vm::changeName, vm::submit, vm::dismiss) }
        }
        composable<DeckRoute> { entry ->
            val id = entry.toRoute<DeckRoute>().deckId
            val vm = viewModel { DeckViewModel(id, container.decks) }
            val state by vm.detail.state.collectAsStateWithLifecycle()
            DeckScreen(
                state, onBack = { if (nav.currentBackStackEntry == entry) nav.popBackStack() },
                onAdd = { nav.navigate(EditorRoute(id)) { launchSingleTop = true } },
                onEdit = { nav.navigate(EditorRoute(id, it)) { launchSingleTop = true } },
                onReview = { nav.navigate(ReviewRoute(id)) { launchSingleTop = true } },
                onRetry = vm.detail::retry,
            )
        }
        composable<EditorRoute> { entry ->
            val route = entry.toRoute<EditorRoute>()
            val vm = viewModel {
                CardEditorViewModel(route.deckId, route.cardId, container.cards, createSavedStateHandle())
            }
            val state by vm.state.collectAsStateWithLifecycle()
            val back: () -> Unit = { if (nav.currentBackStackEntry == entry) nav.popBackStack() }
            LaunchedEffect(state.phase) { if (state.phase == EditorPhase.Done) back() }
            CardEditorScreen(
                state, existing = route.cardId != null,
                onQuestionChange = { vm.edit(question = it) }, onAnswerChange = { vm.edit(answer = it) },
                onSave = vm::save, onDelete = vm::delete, onBack = back, onRetry = vm::load,
            )
        }
        composable<ReviewRoute> { entry ->
            val id = entry.toRoute<ReviewRoute>().deckId
            val vm = viewModel { ReviewViewModel(id, container.reviews, createSavedStateHandle()) }
            val state by vm.state.collectAsStateWithLifecycle()
            ReviewScreen(state, { if (nav.currentBackStackEntry == entry) nav.popBackStack() },
                vm::reveal, vm::rate, vm::load)
        }
    }
}
