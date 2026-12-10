package io.github.moudjib16.sahl.feature.budget.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class BudgetCsvTest {
    private val cash = Account(id = 1, name = "Cash", type = AccountType.CASH)
    private val bank = Account(id = 2, name = "Bank, main", type = AccountType.BANK)
    private val food = Category(id = 1, name = "Food", type = TransactionType.EXPENSE, icon = "food", color = 0)

    @Test
    fun writesEveryEntryOldestFirstWithQuotingAndPlainAmounts() {
        val csv = budgetCsv(
            transactions = listOf(
                Transaction(1, 1, 1, 150_050, TransactionType.EXPENSE, LocalDate.of(2026, 12, 8), "Bread \"fresh\"", Instant.ofEpochSecond(5)),
            ),
            transfers = listOf(
                Transfer(1, 2, 1, 2_000_000, LocalDate.of(2026, 12, 1), null, Instant.ofEpochSecond(1)),
            ),
            accounts = listOf(cash, bank),
            categories = listOf(food),
            currencyCode = "DZD",
        )

        val expected = "﻿" +
            "date,type,amount,currency,account,to_account,category,note\r\n" +
            "2026-12-01,transfer,20000.00,DZD,\"Bank, main\",Cash,,\r\n" +
            "2026-12-08,expense,1500.50,DZD,Cash,,Food,\"Bread \"\"fresh\"\"\"\r\n"
        assertEquals(expected, csv)
    }
}
