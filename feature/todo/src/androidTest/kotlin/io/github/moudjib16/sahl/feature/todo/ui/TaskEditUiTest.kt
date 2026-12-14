package io.github.moudjib16.sahl.feature.todo.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.todo.data.TaskList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class TaskEditUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun typingATitleEnablesSaveAndSavingReportsTheForm() {
        var savedTitle: String? = null
        composeRule.setContent {
            var form by remember { mutableStateOf(TaskForm(listId = 1)) }
            SahlTheme {
                TaskEditContent(
                    form = form,
                    lists = listOf(
                        TaskList(id = 1, name = "Personal", color = SwatchColors[0], icon = "personal", position = 0),
                    ),
                    isNew = true,
                    defaultReminderTime = LocalTime.of(9, 0),
                    onFormChange = { form = it },
                    onSave = { savedTitle = form.title },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Save").assertIsNotEnabled()

        // The first editable field is the title.
        composeRule.onAllNodes(hasSetTextAction())[0].performTextInput("Buy bread")

        composeRule.onNodeWithText("Save").assertIsEnabled().performClick()
        assertEquals("Buy bread", savedTitle)
    }
}
