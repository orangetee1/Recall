package com.orangetee.recall.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.orangetee.recall.R
import com.orangetee.recall.data.Card
import com.orangetee.recall.study.Grade
import com.orangetee.recall.study.Schedule
import com.orangetee.recall.ui.theme.RecallTheme
import java.time.LocalDate

@Composable
fun ReviewScreen(
    state: ReviewState,
    onBack: () -> Unit,
    onReveal: (Long) -> Unit,
    onRate: (Long, Grade) -> Unit,
    onRetry: () -> Unit,
) {
    val saving = (state as? ReviewState.Showing)?.saving == true
    BackHandler(enabled = saving) {}
    ScreenLayout(stringResource(R.string.review), onBack, backEnabled = !saving) {
        when (state) {
            ReviewState.Loading -> Loading()
            ReviewState.LoadError -> LoadError(onRetry)
            ReviewState.Empty -> ScreenMessage(stringResource(R.string.nothing_due),
                button = stringResource(R.string.back_to_deck), onClick = onBack)
            is ReviewState.Finished -> ScreenMessage(
                stringResource(R.string.review_complete), stringResource(R.string.review_count, state.reviewed),
                stringResource(R.string.back_to_deck), onBack,
            )
            is ReviewState.Showing -> key(state.card.id) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(stringResource(R.string.review_progress, state.position, state.total),
                        style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(progress = { state.position.toFloat() / state.total },
                        modifier = Modifier.fillMaxWidth())
                    FlipCard(state.card, state.answerVisible)
                    if (state.saveFailed) {
                        Text(stringResource(R.string.grade_error), color = MaterialTheme.colorScheme.error)
                    }
                    if (state.answerVisible) {
                        GradeButtons(enabled = !state.saving, onClick = { onRate(state.card.id, it) })
                    } else {
                        Button({ onReveal(state.card.id) }, Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.show_answer))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipCard(card: Card, answerVisible: Boolean) {
    val angle by animateFloatAsState(if (answerVisible) 180f else 0f, tween(320), label = "cardFlip")
    val back = angle >= 90f
    Surface(
        modifier = Modifier.fillMaxWidth().graphicsLayer {
            rotationY = if (back) angle - 180f else angle
            cameraDistance = 12f * density
        },
        shape = MaterialTheme.shapes.extraLarge,
        color = if (back) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(stringResource(if (back) R.string.answer else R.string.question),
                style = MaterialTheme.typography.labelLarge)
            Box(Modifier.fillMaxWidth().heightIn(min = 168.dp).padding(vertical = 16.dp),
                contentAlignment = Alignment.Center) {
                Text(if (back) card.answer else card.question, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
}

@Composable
private fun GradeButtons(enabled: Boolean, onClick: (Grade) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in Grade.entries.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (grade in row) {
                    val label = when (grade) {
                        Grade.Again -> R.string.again
                        Grade.Hard -> R.string.hard
                        Grade.Good -> R.string.good
                        Grade.Easy -> R.string.easy
                    }
                    FilledTonalButton({ onClick(grade) }, Modifier.weight(1f), enabled) {
                        Text(stringResource(label))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, locale = "ru")
@Composable
private fun ReviewPreview() = RecallTheme {
    val card = Card(1, "Как переводится recall?", "Вспоминать", Schedule(LocalDate.of(2026, 1, 1)))
    ReviewScreen(ReviewState.Showing(card, 3, 12, answerVisible = true), {}, {}, { _, _ -> }, {})
}
