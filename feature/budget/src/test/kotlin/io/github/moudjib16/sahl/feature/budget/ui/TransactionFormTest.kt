package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class TransactionFormTest {
    private val now = Instant.parse("2026-12-08T10:00:00Z")
    private val stored = Transaction(
        id = 9,
        accountId = 1,
        categoryId = 2,
        amountMinor = 150_050,
        type = TransactionType.EXPENSE,
        date = LocalDate.of(2026, 12, 3),
        note = "Groceries",
        createdAt = Instant.parse("2026-12-03T18:00:00Z"),
    )

    @Test
    fun amountsAreShownAsTheUserWouldTypeThem() {
        assertEquals("1500.5", stored.toForm("DZD").amountText)
        assertEquals("1500", stored.copy(amountMinor = 150_000).toForm("DZD").amountText)
    }

    @Test
    fun editingKeepsIdentityAndCreationTime() {
        val edited = stored.toForm("DZD").copy(amountText = "20", note = "  ").toTransaction(stored, "DZD", now)

        assertEquals(stored.copy(amountMinor = 2_000, note = null), edited)
    }

    @Test
    fun cannotSaveWithoutAnAmountOrCategory() {
        val form = TransactionForm(amountText = "0", categoryId = 2, accountId = 1, date = LocalDate.of(2026, 12, 8))

        assertFalse(form.canSave("DZD"))
        assertFalse(form.copy(amountText = "5", categoryId = 0).canSave("DZD"))
    }
}
