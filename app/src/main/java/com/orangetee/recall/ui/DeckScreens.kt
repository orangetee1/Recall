package com.orangetee.recall.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.orangetee.recall.R
import com.orangetee.recall.data.Deck
import com.orangetee.recall.data.DeckSummary
import com.orangetee.recall.data.DeckWithCards
import com.orangetee.recall.ui.theme.RecallTheme

@Composable
fun DecksScreen(
    state: LoadState<List<DeckSummary>>,
    onDeck: (Long) -> Unit,
    onAction: (DeckAction, Deck?) -> Unit,
    onRetry: () -> Unit,
) {
    ScreenLayout(stringResource(R.string.decks)) {
        when (state) {
            LoadState.Loading -> Loading()
            LoadState.Failed -> LoadError(onRetry)
            is LoadState.Ready -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    if (state.value.isEmpty()) {
                        ScreenMessage(stringResource(R.string.no_decks), stringResource(R.string.no_decks_hint))
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(state.value, key = { it.deck.id }) { row ->
                                DeckRow(row, onClick = { onDeck(row.deck.id) }, onAction = { onAction(it, row.deck) })
                            }
                        }
                    }
                }
                Button(
                    onClick = { onAction(DeckAction.Create, null) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_add), null)
                    Text(stringResource(R.string.new_deck), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun DeckRow(row: DeckSummary, onClick: () -> Unit, onAction: (DeckAction) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_deck), null)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(row.deck.name, style = MaterialTheme.typography.titleMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.deck_counts, row.total, row.due),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(painterResource(R.drawable.ic_more), stringResource(R.string.deck_actions, row.deck.name))
                }
                DropdownMenu(menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.rename)) }, onClick = {
                        menuOpen = false
                        onAction(DeckAction.Rename)
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.delete)) }, onClick = {
                        menuOpen = false
                        onAction(DeckAction.Delete)
                    })
                }
            }
        }
    }
}

@Composable
fun DeckDialog(form: DeckDialogState, onName: (String) -> Unit, onSubmit: () -> Unit, onDismiss: () -> Unit) {
    val title = when (form.action) {
        DeckAction.Create -> R.string.new_deck
        DeckAction.Rename -> R.string.rename_deck
        DeckAction.Delete -> R.string.delete_deck
    }
    val confirm = when (form.action) {
        DeckAction.Create -> R.string.create
        DeckAction.Rename -> R.string.save
        DeckAction.Delete -> R.string.delete
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (form.action == DeckAction.Delete) {
                    Text(stringResource(R.string.delete_deck_detail, form.name))
                } else {
                    OutlinedTextField(
                        value = form.name, onValueChange = onName, singleLine = true, enabled = !form.busy,
                        label = { Text(stringResource(R.string.deck_name)) },
                    )
                }
                if (form.failed) WriteError()
            }
        },
        confirmButton = { TextButton(onSubmit, enabled = form.canSubmit) { Text(stringResource(confirm)) } },
        dismissButton = { TextButton(onDismiss, enabled = !form.busy) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun DeckScreen(
    state: LoadState<DeckWithCards?>,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onReview: () -> Unit,
    onRetry: () -> Unit,
) {
    val detail = (state as? LoadState.Ready)?.value
    ScreenLayout(detail?.deck?.name ?: stringResource(R.string.deck), onBack) {
        when {
            state == LoadState.Loading -> Loading()
            state == LoadState.Failed -> LoadError(onRetry)
            detail == null -> ScreenMessage(stringResource(R.string.deck_missing),
                button = stringResource(R.string.back), onClick = onBack)
            else -> Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    if (detail.cards.isEmpty()) {
                        ScreenMessage(stringResource(R.string.no_cards), stringResource(R.string.no_cards_hint))
                    } else {
                        val cards = remember(detail.cards) { detail.cards.sortedBy { it.id } }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            item { Text(stringResource(R.string.cards), style = MaterialTheme.typography.titleSmall) }
                            items(cards, key = { it.id }) { card ->
                                Card(onClick = { onEdit(card.id) }, modifier = Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(card.question, style = MaterialTheme.typography.titleMedium,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(card.answer, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (detail.cards.isEmpty()) {
                        Button(onAdd, Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_card)) }
                        TextButton(onReview, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_review)) }
                    } else {
                        Button(onReview, Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_review)) }
                        OutlinedButton(onAdd, Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_card)) }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, locale = "ru")
@Composable
private fun DecksPreview() = RecallTheme {
    DecksScreen(LoadState.Ready(listOf(DeckSummary(Deck("Английский", 1), 12, 3))), {}, { _, _ -> }, {})
}

@Preview(showBackground = true, locale = "ru")
@Composable
private fun DeckPreview() = RecallTheme {
    DeckScreen(LoadState.Ready(DeckWithCards(Deck("Английский"), emptyList())), {}, {}, {}, {}, {})
}
