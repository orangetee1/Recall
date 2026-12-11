package com.orangetee.recall.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.orangetee.recall.R
import com.orangetee.recall.ui.theme.RecallTheme

@Composable
fun CardEditorScreen(
    state: EditorState,
    existing: Boolean,
    onQuestionChange: (String) -> Unit,
    onAnswerChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val busy = state.phase == EditorPhase.Saving
    BackHandler(enabled = busy) {}
    ScreenLayout(
        title = stringResource(if (existing) R.string.edit_card else R.string.new_card),
        onBack = onBack,
        backEnabled = !busy,
        actions = {
            if (state.phase == EditorPhase.Ready || busy) {
                TextButton(onSave, enabled = state.canSave) { Text(stringResource(R.string.save)) }
            }
        },
    ) {
        when (state.phase) {
            EditorPhase.Loading, EditorPhase.Done -> Loading()
            EditorPhase.LoadError -> LoadError(onRetry)
            EditorPhase.Missing -> ScreenMessage(stringResource(R.string.card_missing),
                button = stringResource(R.string.back_to_deck), onClick = onBack)
            EditorPhase.Ready, EditorPhase.Saving -> Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    state.question, onQuestionChange, Modifier.fillMaxWidth(), enabled = !busy,
                    label = { Text(stringResource(R.string.question)) }, minLines = 2,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                )
                OutlinedTextField(
                    state.answer, onAnswerChange, Modifier.fillMaxWidth(), enabled = !busy,
                    label = { Text(stringResource(R.string.answer)) }, minLines = 3,
                )
                if (state.writeFailed) WriteError()
                if (existing) {
                    TextButton({ confirmDelete = true }, Modifier.fillMaxWidth(), enabled = !busy) {
                        Text(stringResource(R.string.delete))
                    }
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_card)) },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Preview(showBackground = true, locale = "ru")
@Composable
private fun CardEditorPreview() = RecallTheme {
    CardEditorScreen(EditorState("Как переводится recall?", "Вспоминать"), true, {}, {}, {}, {}, {}, {})
}
