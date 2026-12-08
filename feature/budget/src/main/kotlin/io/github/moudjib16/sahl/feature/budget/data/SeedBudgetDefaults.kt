package io.github.moudjib16.sahl.feature.budget.data

import androidx.annotation.StringRes
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.moudjib16.sahl.core.ui.SwatchColors
import io.github.moudjib16.sahl.feature.budget.R

internal class DefaultCategory(@StringRes val name: Int, val type: TransactionType, val icon: String, val color: Int)

private val Teal = SwatchColors[0]
private val Saffron = SwatchColors[1]
private val Brick = SwatchColors[2]
private val Indigo = SwatchColors[3]
private val Olive = SwatchColors[4]
private val Plum = SwatchColors[5]
private val Sky = SwatchColors[6]
private val Slate = SwatchColors[7]

internal val DefaultCategories = listOf(
    DefaultCategory(R.string.budget_category_food, TransactionType.EXPENSE, "food", Saffron),
    DefaultCategory(R.string.budget_category_transport, TransactionType.EXPENSE, "transport", Sky),
    DefaultCategory(R.string.budget_category_bills, TransactionType.EXPENSE, "bills", Indigo),
    DefaultCategory(R.string.budget_category_rent, TransactionType.EXPENSE, "home", Brick),
    DefaultCategory(R.string.budget_category_health, TransactionType.EXPENSE, "health", Teal),
    DefaultCategory(R.string.budget_category_shopping, TransactionType.EXPENSE, "shopping", Plum),
    DefaultCategory(R.string.budget_category_education, TransactionType.EXPENSE, "education", Olive),
    DefaultCategory(R.string.budget_category_leisure, TransactionType.EXPENSE, "leisure", Saffron),
    DefaultCategory(R.string.budget_category_other, TransactionType.EXPENSE, "other", Slate),
    DefaultCategory(R.string.budget_category_salary, TransactionType.INCOME, "salary", Teal),
    DefaultCategory(R.string.budget_category_gift, TransactionType.INCOME, "gift", Plum),
    DefaultCategory(R.string.budget_category_other, TransactionType.INCOME, "other", Slate),
)

/** Fills a new database with a cash account and the default categories, given their names in the user's language. */
internal class SeedBudgetDefaults(
    private val cashAccountName: String,
    private val categoryName: (DefaultCategory) -> String,
) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO accounts (name, type, initialBalanceMinor, archived) VALUES (?, ?, 0, 0)",
            arrayOf<Any>(cashAccountName, AccountType.CASH.name),
        )
        DefaultCategories.forEach { category ->
            db.execSQL(
                "INSERT INTO categories (name, type, icon, color, archived) VALUES (?, ?, ?, ?, 0)",
                arrayOf<Any>(categoryName(category), category.type.name, category.icon, category.color),
            )
        }
    }
}
