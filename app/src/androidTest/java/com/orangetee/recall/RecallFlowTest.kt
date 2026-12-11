package com.orangetee.recall

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecallFlowTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val name = "Слова ${UUID.randomUUID().toString().take(8)}"
    private val renamed = "$name A1"

    private fun waitFor(text: String) {
        try {
            ui.waitUntil(10_000) {
                ui.onAllNodesWithText(text).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
            }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError("Не найден «$text».\n" + ui.onRoot().printToString(), e)
        }
    }

    private fun tap(text: String) {
        waitFor(text)
        ui.onNodeWithText(text).performClick()
    }

    @After fun cleanup() {
        val decks = (ui.activity.application as RecallApplication).container.decks
        runBlocking {
            decks.summaries(LocalDate.now()).first().filter { it.deck.name in setOf(name, renamed) }
                .forEach { decks.delete(it.deck.id) }
        }
    }

    @Test fun createReviewRecreateEditAndDelete() {
        tap("Новая колода")
        ui.onNodeWithText("Создать").assertIsNotEnabled()
        ui.onNodeWithText("Название колоды").performTextInput("  ")
        ui.onNodeWithText("Создать").assertIsNotEnabled()
        ui.onNodeWithText("Название колоды").performTextReplacement(name)
        tap("Создать")
        waitFor("Пока нет карточек")
        tap("Начать повторение")
        waitFor("На сегодня всё")
        tap("К колоде")
        tap("Добавить карточку")
        waitFor("Вопрос")
        ui.onNodeWithText("Ответ").performTextInput("   ")
        ui.onNodeWithText("Сохранить").assertIsNotEnabled()
        ui.onNodeWithText("Вопрос").performTextInput("uno")
        ui.onNodeWithText("Сохранить").assertIsNotEnabled()
        ui.onNodeWithText("Ответ").performTextReplacement("один")
        ui.activityRule.scenario.recreate()
        waitFor("uno")
        ui.onNodeWithText("один").assertExists()
        tap("Сохранить")
        waitFor("Начать повторение")
        tap("Добавить карточку")
        waitFor("Вопрос")
        ui.onNodeWithText("Вопрос").performTextInput("dos")
        ui.onNodeWithText("Ответ").performTextInput("два")
        tap("Сохранить")
        tap("Начать повторение")
        waitFor("1 / 2")
        ui.onNodeWithText("Хорошо").assertDoesNotExist()
        tap("Показать ответ")
        tap("Хорошо")
        waitFor("2 / 2")
        tap("Показать ответ")
        ui.activityRule.scenario.recreate()
        waitFor("два")
        ui.onNodeWithText("2 / 2").assertIsDisplayed()
        tap("Снова")
        waitFor("Повторено карточек — 2")
        tap("К колоде")
        tap("Начать повторение")
        waitFor("На сегодня всё")
        tap("К колоде")
        tap("uno")
        waitFor("Вопрос")
        ui.onNodeWithText("Вопрос").performTextReplacement("un")
        tap("Сохранить")
        waitFor("Начать повторение")
        tap("dos")
        tap("Удалить")
        waitFor("Удалить карточку?")
        ui.onNode(hasText("Удалить") and hasAnyAncestor(isDialog())).performClick()
        waitFor("Начать повторение")
        ui.onNodeWithText("dos").assertDoesNotExist()
        ui.onNodeWithContentDescription("Назад").performClick()
        waitFor("Всего 1 · На сегодня 0")
        ui.onNodeWithContentDescription("Действия с колодой «$name»").performClick()
        tap("Переименовать")
        ui.onNodeWithText("Название колоды").performTextReplacement(renamed)
        tap("Сохранить")
        waitFor(renamed)
        ui.onNodeWithContentDescription("Действия с колодой «$renamed»").performClick()
        tap("Удалить")
        tap("Отмена")
        ui.onNodeWithText(renamed).assertIsDisplayed()
        ui.onNodeWithContentDescription("Действия с колодой «$renamed»").performClick()
        tap("Удалить")
        waitFor("Удалить колоду?")
        tap("Удалить")
        ui.waitUntil(10_000) { ui.onAllNodesWithText(renamed).fetchSemanticsNodes().isEmpty() }
    }
}
