package io.github.moudjib16.sahl.feature.budget.data

import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.Currency

/**
 * Every transaction and transfer, oldest first, as CSV for a spreadsheet. The byte order mark is
 * what makes Excel read the file as UTF-8 instead of mangling Arabic and accented names.
 */
internal fun budgetCsv(
    transactions: List<Transaction>,
    transfers: List<Transfer>,
    accounts: List<Account>,
    categories: List<Category>,
    currencyCode: String,
): String {
    val accountNames = accounts.associate { it.id to it.name }
    val categoryNames = categories.associate { it.id to it.name }
    val fractionDigits = Currency.getInstance(currencyCode).defaultFractionDigits
    fun amount(minor: Long) = BigDecimal.valueOf(minor, fractionDigits).toPlainString()

    class Line(val date: LocalDate, val createdAt: Instant, val fields: List<String>)
    val lines = transactions.map {
        Line(
            it.date,
            it.createdAt,
            listOf(it.date.toString(), it.type.name.lowercase(), amount(it.amountMinor), currencyCode, accountNames[it.accountId].orEmpty(), "", categoryNames[it.categoryId].orEmpty(), it.note.orEmpty()),
        )
    } + transfers.map {
        Line(
            it.date,
            it.createdAt,
            listOf(it.date.toString(), "transfer", amount(it.amountMinor), currencyCode, accountNames[it.fromAccountId].orEmpty(), accountNames[it.toAccountId].orEmpty(), "", it.note.orEmpty()),
        )
    }
    return buildString {
        append('﻿')
        (listOf(CsvHeader) + lines.sortedWith(compareBy({ it.date }, { it.createdAt })).map { it.fields }).forEach { fields ->
            // RFC 4180 wants CRLF line endings, which Excel also expects.
            append(fields.joinToString(",", transform = ::csvField)).append("\r\n")
        }
    }
}

private val CsvHeader = listOf("date", "type", "amount", "currency", "account", "to_account", "category", "note")

private fun csvField(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"${value.replace("\"", "\"\"")}\"" else value
