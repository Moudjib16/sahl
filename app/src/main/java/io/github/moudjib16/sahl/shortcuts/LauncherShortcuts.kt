package io.github.moudjib16.sahl.shortcuts

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.net.toUri
import io.github.moudjib16.sahl.MainActivity
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.toAdaptiveShortcutBitmap
import io.github.moudjib16.sahl.feature.budget.NewTransactionDeepLink
import io.github.moudjib16.sahl.feature.notes.NewNoteDeepLink
import io.github.moudjib16.sahl.feature.todo.NewTaskDeepLink

internal data class ShortcutSpec(
    val id: String,
    val featureId: String,
    @param:StringRes val labelRes: Int,
    val deepLink: String,
    val icon: ImageVector,
)

internal val LauncherShortcutSpecs = listOf(
    ShortcutSpec(
        id = "new_task",
        featureId = "todo",
        labelRes = R.string.shortcut_new_task,
        deepLink = NewTaskDeepLink,
        icon = SahlIcons.Checklist,
    ),
    ShortcutSpec(
        id = "new_expense",
        featureId = "budget",
        labelRes = R.string.shortcut_new_expense,
        deepLink = NewTransactionDeepLink,
        icon = SahlIcons.Wallet,
    ),
    ShortcutSpec(
        id = "new_note",
        featureId = "notes",
        labelRes = R.string.shortcut_new_note,
        deepLink = NewNoteDeepLink,
        icon = SahlIcons.Note,
    ),
)

internal fun visibleShortcutSpecs(hiddenFeatures: Set<String>): List<ShortcutSpec> =
    LauncherShortcutSpecs.filterNot { it.featureId in hiddenFeatures }

/**
 * Publishes dynamic long-press launcher shortcuts for visible features. Each intent targets
 * [MainActivity] explicitly with no manifest VIEW filter so deep links stay private to Sahl.
 */
fun syncLauncherShortcuts(context: Context, hiddenFeatures: Set<String>) {
    val density = context.resources.displayMetrics.density
    val shortcuts = visibleShortcutSpecs(hiddenFeatures).map { spec ->
        val label = context.getString(spec.labelRes)
        val intent = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(spec.deepLink.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val icon = IconCompat.createWithAdaptiveBitmap(spec.icon.toAdaptiveShortcutBitmap(density))
        ShortcutInfoCompat.Builder(context, spec.id)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(icon)
            .setIntent(intent)
            .build()
    }
    ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
}
