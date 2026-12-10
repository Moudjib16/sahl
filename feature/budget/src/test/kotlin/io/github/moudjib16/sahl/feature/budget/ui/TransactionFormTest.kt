package io.github.moudjib16.sahl.feature.budget.ui

import io.github.moudjib16.sahl.feature.budget.data.Transaction
import io.github.moudjib16.sahl.feature.budget.data.TransactionType
import io.github.moudjib16.sahl.feature.budget.data.Transfer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun aTransferNeedsTwoDifferentAccountsButNoCategory() {
        val form = TransactionForm(amountText = "50", accountId = 1, date = LocalDate.of(2026, 12, 8), isTransfer = true)

        assertFalse(form.canSave("DZD"))
        assertFalse(form.copy(toAccountId = 1).canSave("DZD"))
        assertTrue(form.copy(toAccountId = 2).canSave("DZD"))
    }

    @Test
    fun editingATransferKeepsIdentityAndCreationTime() {
        val transfer = Transfer(id = 4, fromAccountId = 1, toAccountId = 2, amountMinor = 5_000, date = LocalDate.of(2026, 12, 3), createdAt = Instant.EPOCH)

        val edited = transfer.toForm("DZD").copy(amountText = "75", toAccountId = 3).toTransfer(transfer, "DZD", now)

        assertEquals(transfer.copy(amountMinor = 7_500, toAccountId = 3), edited)
    }
}
