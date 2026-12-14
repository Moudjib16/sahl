package io.github.moudjib16.sahl.feature.budget.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.budget.data.Account
import io.github.moudjib16.sahl.feature.budget.data.AccountType
import io.github.moudjib16.sahl.feature.budget.data.Category
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class TransactionEditUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun keypadAmountEnablesSaveAndSavingReportsTheForm() {
        var savedAmount: String? = null
        composeRule.setContent {
            var form by remember {
                mutableStateOf(
                    TransactionForm(
                        date = LocalDate.of(2026, 12, 14),
                        accountId = 1,
                        categoryId = 1,
                    ),
                )
            }
            SahlTheme {
                TransactionEditContent(
                    form = form,
                    currencyCode = "DZD",
                    accounts = listOf(Account(id = 1, name = "Cash", type = AccountType.CASH)),
                    categories = listOf(
                        Category(id = 1, name = "Food", type = TransactionType.EXPENSE, icon = "food", color = SwatchColors[1]),
                    ),
                    isNew = true,
                    onFormChange = { form = it },
                    onSave = { savedAmount = form.amountText },
                    onBack = {},
                )
            }
        }

        composeRule.onNodeWithText("Save").assertIsNotEnabled()

        composeRule.onNodeWithText("1").performClick()
        composeRule.onNodeWithText("5").performClick()

        composeRule.onNodeWithText("Save").assertIsEnabled().performClick()
        assertEquals("15", savedAmount)
    }
}
