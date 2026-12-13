package io.github.moudjib16.sahl.feature.todo.data

private val LatinBillWord = Regex(
    pattern = "(?:^|[^\\p{L}])(?:pay|bills?|rent|invoices?|utilit(?:y|ies)|tuition|tax(?:es)?|payer|factures?|loyer|imp[oô]ts?|cotisations?|abonnements?)(?=$|[^\\p{L}])",
    option = RegexOption.IGNORE_CASE,
)

private val ArabicBillWord = Regex(
    pattern = "(?:^|[^\\p{L}])(?:و)?(?:ال)?(?:دفع|ادفع|أدفع|سداد|تسديد|فاتورة|فواتير|إيجار|ايجار|كراء)(?=$|[^\\p{L}])",
)

/** True when [title] looks like a bill or payment task in English, French or Arabic. */
internal fun isBillTask(title: String): Boolean =
    LatinBillWord.containsMatchIn(title) || ArabicBillWord.containsMatchIn(title)
