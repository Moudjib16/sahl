package io.github.moudjib16.sahl.feature.debts.data

import java.util.Locale

/** What is still owed in one direction, counting open debts only. */
fun List<DebtSummary>.openTotalMinor(direction: DebtDirection): Long =
    filter { !it.isSettled && it.debt.direction == direction }.sumOf { it.remainingMinor }

/** Positive when others owe you more than you owe them. */
fun List<DebtSummary>.netMinor(): Long = openTotalMinor(DebtDirection.OWED_TO_ME) - openTotalMinor(DebtDirection.I_OWE)

data class PersonBalance(val person: String, val netMinor: Long, val openCount: Int)

/**
 * Open debts grouped by person, ignoring case and surrounding spaces so "Sara" and "sara " are one person.
 * The name shown is the one on the person's newest debt, which comes first in a list from [DebtsDao.observeSummaries].
 */
fun List<DebtSummary>.byPerson(): List<PersonBalance> =
    filter { !it.isSettled }
        .groupBy { it.debt.person.trim().lowercase(Locale.ROOT) }
        .values
        .map { debts ->
            val net = debts.sumOf { if (it.debt.direction == DebtDirection.OWED_TO_ME) it.remainingMinor else -it.remainingMinor }
            PersonBalance(person = debts.first().debt.person, netMinor = net, openCount = debts.size)
        }
        .sortedWith(compareByDescending<PersonBalance> { kotlin.math.abs(it.netMinor) }.thenBy { it.person.lowercase(Locale.ROOT) })
