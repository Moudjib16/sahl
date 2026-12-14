package io.github.moudjib16.sahl.ui.settings

import android.Manifest
import android.icu.text.ListFormatter
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.moudjib16.sahl.R
import io.github.moudjib16.sahl.release.UPDATE_CHECK_SUPPORTED
import io.github.moudjib16.sahl.backup.PreparedRestore
import io.github.moudjib16.sahl.core.common.AppLanguage
import io.github.moudjib16.sahl.core.common.AppLocale
import io.github.moudjib16.sahl.core.common.DigitStyle
import io.github.moudjib16.sahl.core.common.localized
import io.github.moudjib16.sahl.core.datastore.AccentColor
import io.github.moudjib16.sahl.core.datastore.MAX_PINNED_FEATURES
import io.github.moudjib16.sahl.core.datastore.SUPPORTED_CURRENCIES
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.datastore.WEEK_START_CHOICES
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.ui.ConfirmDialog
import io.github.moudjib16.sahl.core.ui.SahlAccent
import io.github.moudjib16.sahl.core.ui.SahlIcons
import io.github.moudjib16.sahl.core.ui.SahlMotion
import io.github.moudjib16.sahl.core.ui.SwatchPicker
import io.github.moudjib16.sahl.core.ui.TimeDialog
import io.github.moudjib16.sahl.core.ui.accentFromSwatchArgb
import io.github.moudjib16.sahl.core.ui.animateChevron
import io.github.moudjib16.sahl.core.ui.labelRes
import io.github.moudjib16.sahl.core.ui.moved
import io.github.moudjib16.sahl.core.ui.rememberReducedMotion
import io.github.moudjib16.sahl.core.ui.reorderSemantics
import io.github.moudjib16.sahl.core.ui.swatchArgb
import io.github.moudjib16.sahl.core.ui.timeText
import io.github.moudjib16.sahl.security.authenticate
import io.github.moudjib16.sahl.security.canUseAppLock
import io.github.moudjib16.sahl.ui.WhatsNewDialog
import io.github.moudjib16.sahl.ui.inUserOrder
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Currency
import sh.calvin.reorderable.ReorderableColumn

@Composable
internal fun SettingsScreen(onOpenLicenses: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val activity = LocalActivity.current as FragmentActivity
    val appLockAvailable = remember { canUseAppLock(context) }
    val lockPromptTitle = stringResource(R.string.lock_prompt_title)
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(viewModel::exportTo)
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    // Pickers report .json files under different types, so the file's content decides, not its type.
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::prepareRestore)
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(context.getString(message.text)) }
    }
    LaunchedEffect(viewModel) {
        // The language and the digits are part of the Activity's configuration; a new one shows them.
        viewModel.relocalized.collect { activity.recreate() }
    }

    SettingsContent(
        uiState = uiState,
        isWorking = viewModel.isWorking,
        snackbarHostState = snackbarHostState,
        features = viewModel.features,
        onThemeModeChange = viewModel::setThemeMode,
        onDynamicColorChange = viewModel::setDynamicColor,
        onAccentColorChange = viewModel::setAccentColor,
        onSplashAnimationChange = viewModel::setSplashAnimation,
        onAppLanguageChange = viewModel::setAppLanguage,
        onDigitStyleChange = viewModel::setDigitStyle,
        onCurrencyChange = viewModel::setCurrencyCode,
        onFirstDayOfWeekChange = viewModel::setFirstDayOfWeek,
        onStreakFreezeChange = viewModel::setStreakFreeze,
        onDefaultReminderTimeChange = viewModel::setDefaultReminderTime,
        onBackupReminderChange = { enabled ->
            // The answer does not matter here: the reminder waits until notifications are allowed.
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            viewModel.setBackupReminderEnabled(enabled)
        },
        onFeatureVisibleChange = viewModel::setFeatureVisible,
        onFeatureOrderChange = viewModel::setFeatureOrder,
        onFeaturePinnedChange = viewModel::setFeaturePinned,
        appLockAvailable = appLockAvailable,
        onAppLockChange = { enabled ->
            // Turning the lock on first proves the user can open it, so nobody locks themselves out.
            if (enabled) activity.authenticate(lockPromptTitle) { viewModel.setAppLockEnabled(true) } else viewModel.setAppLockEnabled(false)
        },
        onExport = { exportLauncher.launch("sahl-backup-${LocalDate.now()}.json") },
        onRestore = { restoreLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
        onOpenLicenses = onOpenLicenses,
        onUpdateCheckChange = viewModel::setUpdateCheckEnabled,
    )

    viewModel.pendingRestore?.let { restore ->
        RestoreDialog(restore, onConfirm = viewModel::confirmRestore, onDismiss = viewModel::cancelRestore)
    }
}

@Composable
internal fun SettingsContent(
    uiState: SettingsUiState,
    isWorking: Boolean,
    snackbarHostState: SnackbarHostState,
    features: List<AppFeature>,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onAccentColorChange: (AccentColor) -> Unit,
    onSplashAnimationChange: (Boolean) -> Unit,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onDigitStyleChange: (DigitStyle) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onFirstDayOfWeekChange: (DayOfWeek?) -> Unit,
    onStreakFreezeChange: (Boolean) -> Unit,
    onDefaultReminderTimeChange: (LocalTime) -> Unit,
    onBackupReminderChange: (Boolean) -> Unit,
    onFeatureVisibleChange: (featureId: String, visible: Boolean) -> Unit,
    onFeatureOrderChange: (featureIds: List<String>) -> Unit,
    onFeaturePinnedChange: (featureId: String, pinned: Boolean) -> Unit,
    appLockAvailable: Boolean,
    onAppLockChange: (Boolean) -> Unit,
    onExport: () -> Unit,
    onRestore: () -> Unit,
    onOpenLicenses: () -> Unit,
    onUpdateCheckChange: (Boolean) -> Unit,
) {
    var choosingCurrency by rememberSaveable { mutableStateOf(false) }
    var choosingAccent by rememberSaveable { mutableStateOf(false) }
    var choosingWeekStart by rememberSaveable { mutableStateOf(false) }
    var choosingReminderTime by rememberSaveable { mutableStateOf(false) }
    var choosingLanguage by rememberSaveable { mutableStateOf(false) }
    var choosingNumbers by rememberSaveable { mutableStateOf(false) }
    var readingWhatsNew by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            SectionTitle(stringResource(R.string.settings_theme))
            Column(Modifier.selectableGroup()) {
                ThemeMode.entries.forEach { mode ->
                    val selected = mode == uiState.themeMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .selectable(selected = selected, onClick = { onThemeModeChange(mode) }, role = Role.RadioButton)
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Text(
                            text = stringResource(mode.label),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = 16.dp),
                        )
                    }
                }
            }
            // Wallpaper colors exist from Android 12; older phones simply do not see the option.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchRow(
                    title = stringResource(R.string.settings_dynamic_color),
                    summary = stringResource(R.string.settings_dynamic_color_summary),
                    checked = uiState.dynamicColor,
                    onCheckedChange = onDynamicColorChange,
                )
            }
            val selectedAccent = SahlAccent.entries[uiState.accentColor.ordinal]
            ListItem(
                modifier = Modifier
                    .clickable { choosingAccent = true }
                    .padding(horizontal = 4.dp),
                headlineContent = { Text(stringResource(R.string.settings_accent_color)) },
                supportingContent = {
                    Text(
                        if (uiState.dynamicColor) {
                            stringResource(R.string.settings_accent_color_wallpaper)
                        } else {
                            stringResource(selectedAccent.labelRes())
                        },
                    )
                },
                trailingContent = {
                    Box(
                        Modifier
                            .size(24.dp)
                            .background(Color(selectedAccent.swatchArgb()), CutCornerShape(50)),
                    )
                },
            )
            SwitchRow(
                title = stringResource(R.string.settings_splash_animation),
                summary = stringResource(R.string.settings_splash_animation_summary),
                checked = uiState.splashAnimation,
                onCheckedChange = onSplashAnimationChange,
            )

            SectionTitle(stringResource(R.string.settings_language_section))
            ListItem(
                modifier = Modifier
                    .clickable { choosingLanguage = true }
                    .padding(horizontal = 4.dp),
                headlineContent = { Text(stringResource(R.string.settings_language)) },
                supportingContent = { Text(languageName(uiState.appLanguage)) },
            )
            ListItem(
                modifier = Modifier
                    .clickable { choosingNumbers = true }
                    .padding(horizontal = 4.dp),
                headlineContent = { Text(stringResource(R.string.settings_numbers)) },
                supportingContent = { Text(digitsName(uiState.digitStyle)) },
            )

            SectionTitle(stringResource(R.string.settings_features))
            // Moved here as soon as a drag settles, so the row does not jump back while the order is saved.
            var ordered by remember(features, uiState.featureOrder) { mutableStateOf(features.inUserOrder(uiState.featureOrder)) }
            val move = { from: Int, to: Int ->
                ordered = ordered.moved(from, to)
                onFeatureOrderChange(ordered.map { it.id })
            }
            val visibleFeatures = ordered.filterNot { it.id in uiState.hiddenFeatures }
            val pinnedFeatures = visibleFeatures.filter { it.id in uiState.pinnedFeatures }
            val barFull = pinnedFeatures.size >= MAX_PINNED_FEATURES

            ExpandableSection(
                title = stringResource(R.string.settings_home_features),
                summary = stringResource(R.string.settings_home_features_count, visibleFeatures.size, ordered.size),
            ) {
                SectionHint(stringResource(R.string.settings_features_summary))
                ReorderableColumn(list = ordered, onSettle = move) { index, feature, _ ->
                    key(feature.id) {
                        ReorderableItem {
                            val visible = feature.id !in uiState.hiddenFeatures
                            val title = stringResource(feature.title)
                            ListItem(
                                modifier = Modifier
                                    .toggleable(value = visible, role = Role.Switch, onValueChange = { onFeatureVisibleChange(feature.id, it) })
                                    .padding(horizontal = 4.dp),
                                leadingContent = { Icon(feature.icon, contentDescription = null) },
                                headlineContent = { Text(title) },
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(checked = visible, onCheckedChange = null)
                                        Box(
                                            modifier = Modifier
                                                .draggableHandle()
                                                .reorderSemantics(title, index, ordered.size, move)
                                                .size(48.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(SahlIcons.DragHandle, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            val pinnedNames = pinnedFeatures.map { stringResource(it.title) }
            val locale = LocalConfiguration.current.locales[0]
            ExpandableSection(
                title = stringResource(R.string.settings_navigation_bar),
                summary = if (pinnedNames.isEmpty()) {
                    stringResource(R.string.settings_navigation_bar_none)
                } else {
                    ListFormatter.getInstance(locale).format(pinnedNames)
                },
            ) {
                SectionHint(stringResource(R.string.settings_navigation_bar_summary, MAX_PINNED_FEATURES))
                visibleFeatures.forEach { feature ->
                    val pinned = feature.id in uiState.pinnedFeatures
                    ListItem(
                        modifier = Modifier
                            .toggleable(
                                value = pinned,
                                enabled = pinned || !barFull,
                                role = Role.Checkbox,
                                onValueChange = { onFeaturePinnedChange(feature.id, it) },
                            )
                            .padding(horizontal = 4.dp),
                        leadingContent = { Icon(feature.icon, contentDescription = null) },
                        headlineContent = { Text(stringResource(feature.title)) },
                        trailingContent = { Checkbox(checked = pinned, onCheckedChange = null, enabled = pinned || !barFull) },
                    )
                }
            }

            SectionTitle(stringResource(R.string.settings_privacy))
            SwitchRow(
                title = stringResource(R.string.settings_app_lock),
                summary = stringResource(if (appLockAvailable) R.string.settings_app_lock_summary else R.string.settings_app_lock_unavailable),
                checked = uiState.appLockEnabled,
                onCheckedChange = onAppLockChange,
                enabled = appLockAvailable || uiState.appLockEnabled,
            )

            SectionTitle(stringResource(R.string.settings_money))
            ListItem(
                modifier = Modifier
                    .clickable { choosingCurrency = true }
                    .padding(horizontal = 4.dp),
                headlineContent = { Text(stringResource(R.string.settings_currency)) },
                supportingContent = { Text(currencyName(uiState.currencyCode)) },
            )

            SectionTitle(stringResource(R.string.settings_dates))
            ListItem(
                modifier = Modifier
                    .clickable { choosingWeekStart = true }
                    .padding(horizontal = 4.dp),
                headlineContent = { Text(stringResource(R.string.settings_week_start)) },
                supportingContent = { Text(weekStartName(uiState.firstDayOfWeek)) },
            )
            SwitchRow(
                title = stringResource(R.string.settings_streak_freeze),
                summary = stringResource(R.string.settings_streak_freeze_summary),
                checked = uiState.streakFreeze,
                onCheckedChange = onStreakFreezeChange,
            )
            ListItem(
                modifier = Modifier
                    .clickable { choosingReminderTime = true }
                    .padding(horizontal = 4.dp),
                headlineContent = { Text(stringResource(R.string.settings_reminder_time)) },
                supportingContent = { Text(stringResource(R.string.settings_reminder_time_summary, timeText(uiState.defaultReminderTime))) },
            )

            SectionTitle(stringResource(R.string.settings_backup))
            ActionRow(R.string.settings_export, R.string.settings_export_summary, enabled = !isWorking, onClick = onExport)
            ActionRow(R.string.settings_restore, R.string.settings_restore_summary, enabled = !isWorking, onClick = onRestore)
            SwitchRow(
                title = stringResource(R.string.settings_backup_reminder),
                summary = stringResource(R.string.settings_backup_reminder_summary),
                checked = uiState.backupReminderEnabled,
                onCheckedChange = onBackupReminderChange,
            )

            SectionTitle(stringResource(R.string.settings_about))
            ListItem(
                modifier = Modifier.padding(horizontal = 4.dp),
                headlineContent = { Text(stringResource(R.string.app_name)) },
                supportingContent = { Text(stringResource(R.string.settings_version, appVersion())) },
            )
            if (UPDATE_CHECK_SUPPORTED) {
                SwitchRow(
                    title = stringResource(R.string.settings_update_check),
                    summary = stringResource(R.string.settings_update_check_summary),
                    checked = uiState.updateCheckEnabled,
                    onCheckedChange = onUpdateCheckChange,
                )
            }
            ActionRow(R.string.settings_whats_new, R.string.settings_whats_new_summary, enabled = true, onClick = { readingWhatsNew = true })
            LinkRow(R.string.settings_made_by, AUTHOR_URL)
            LinkRow(R.string.settings_source_code, SOURCE_URL)
            ActionRow(R.string.settings_licenses, R.string.settings_licenses_summary, enabled = true, onClick = onOpenLicenses)
        }
    }
    if (choosingWeekStart) {
        WeekStartDialog(
            selected = uiState.firstDayOfWeek,
            onSelect = { onFirstDayOfWeekChange(it); choosingWeekStart = false },
            onDismiss = { choosingWeekStart = false },
        )
    }
    if (choosingReminderTime) {
        TimeDialog(
            initial = uiState.defaultReminderTime,
            onDismiss = { choosingReminderTime = false },
            onConfirm = { onDefaultReminderTimeChange(it); choosingReminderTime = false },
        )
    }
    if (readingWhatsNew) {
        WhatsNewDialog(appVersion(), onDismiss = { readingWhatsNew = false })
    }
    if (choosingCurrency) {
        CurrencyDialog(
            selected = uiState.currencyCode,
            onSelect = { onCurrencyChange(it); choosingCurrency = false },
            onDismiss = { choosingCurrency = false },
        )
    }
    if (choosingAccent) {
        AccentColorDialog(
            selected = uiState.accentColor,
            onSelect = { onAccentColorChange(it); choosingAccent = false },
            onDismiss = { choosingAccent = false },
        )
    }
    if (choosingLanguage) {
        LanguageDialog(
            selected = uiState.appLanguage,
            onSelect = { onAppLanguageChange(it); choosingLanguage = false },
            onDismiss = { choosingLanguage = false },
        )
    }
    if (choosingNumbers) {
        NumbersDialog(
            selected = uiState.digitStyle,
            onSelect = { onDigitStyleChange(it); choosingNumbers = false },
            onDismiss = { choosingNumbers = false },
        )
    }
}

@Composable
private fun languageName(language: AppLanguage): String {
    val shown = LocalConfiguration.current.locales[0]
    return when (language) {
        AppLanguage.SYSTEM -> stringResource(
            R.string.settings_language_phone,
            AppLocale.deviceLocale.getDisplayLanguage(shown).replaceFirstChar { it.titlecase(shown) },
        )
        AppLanguage.ENGLISH -> stringResource(R.string.settings_language_english)
        AppLanguage.FRENCH -> stringResource(R.string.settings_language_french)
        AppLanguage.ARABIC -> stringResource(R.string.settings_language_arabic)
    }
}

@Composable
private fun digitsName(digits: DigitStyle): String = stringResource(
    when (digits) {
        DigitStyle.LATIN -> R.string.settings_numbers_latin
        DigitStyle.ARABIC_INDIC -> R.string.settings_numbers_arabic
    },
)

@Composable
private fun LanguageDialog(selected: AppLanguage, onSelect: (AppLanguage) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_language)) },
        text = {
            Column(Modifier.selectableGroup()) {
                AppLanguage.entries.forEach { language ->
                    ChoiceRow(selected = language == selected, label = languageName(language), onClick = { onSelect(language) })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) } },
    )
}

@Composable
private fun NumbersDialog(selected: DigitStyle, onSelect: (DigitStyle) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_numbers)) },
        text = {
            Column(Modifier.selectableGroup()) {
                DigitStyle.entries.forEach { digits ->
                    ChoiceRow(selected = digits == selected, label = digitsName(digits), onClick = { onSelect(digits) })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) } },
    )
}

@Composable
private fun ChoiceRow(selected: Boolean, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun SwitchRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    ListItem(
        modifier = Modifier
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 4.dp),
        leadingContent = icon,
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
    )
}

private fun currencyName(code: String): String = "${Currency.getInstance(code).displayName} · $code"

@Composable
private fun AccentColorDialog(
    selected: AccentColor,
    onSelect: (AccentColor) -> Unit,
    onDismiss: () -> Unit,
) {
    val accent = SahlAccent.entries[selected.ordinal]
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_accent_color)) },
        text = {
            SwatchPicker(
                selected = accent.swatchArgb(),
                onSelect = { argb -> onSelect(AccentColor.entries[accentFromSwatchArgb(argb).ordinal]) },
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.welcome_close)) } },
    )
}

@Composable
private fun appVersion(): String {
    val context = LocalContext.current
    return remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
}

@Composable
private fun weekStartName(day: DayOfWeek?): String {
    val locale = LocalConfiguration.current.locales[0]
    return if (day == null) {
        stringResource(R.string.settings_week_start_region, WeekFields.of(locale).firstDayOfWeek.getDisplayName(TextStyle.FULL, locale))
    } else {
        day.getDisplayName(TextStyle.FULL, locale)
    }
}

@Composable
private fun WeekStartDialog(selected: DayOfWeek?, onSelect: (DayOfWeek?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_week_start)) },
        text = {
            Column(Modifier.selectableGroup()) {
                (listOf(null) + WEEK_START_CHOICES).forEach { day ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = day == selected, role = Role.RadioButton, onClick = { onSelect(day) }),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = day == selected, onClick = null)
                        Text(weekStartName(day), modifier = Modifier.padding(start = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) } },
    )
}

@Composable
private fun CurrencyDialog(selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_currency)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.settings_currency_note), style = MaterialTheme.typography.bodySmall)
                Column(Modifier.selectableGroup()) {
                    SUPPORTED_CURRENCIES.forEach { code ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(selected = code == selected, role = Role.RadioButton, onClick = { onSelect(code) }),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = code == selected, onClick = null)
                            Text(currencyName(code), modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_close)) } },
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
private fun SectionHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp),
    )
}

/** A row that opens [content] below it, so long lists do not stand between the user and the rest of Settings. */
@Composable
private fun ColumnScope.ExpandableSection(title: String, summary: String, content: @Composable () -> Unit) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    val rotation by animateChevron(expanded)
    ListItem(
        modifier = Modifier
            .clickable { expanded = !expanded }
            // TalkBack reads the expand and collapse actions as "collapsed" or "expanded".
            .semantics {
                if (expanded) collapse { expanded = false; true } else expand { expanded = true; true }
            }
            .padding(horizontal = 4.dp),
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        trailingContent = {
            Icon(SahlIcons.ExpandMore, contentDescription = null, modifier = Modifier.rotate(rotation))
        },
    )
    AnimatedVisibility(expanded, enter = SahlMotion.expandEnter(rememberReducedMotion()), exit = SahlMotion.expandExit(rememberReducedMotion())) {
        Column { content() }
    }
}

@Composable
private fun ActionRow(@StringRes title: Int, @StringRes summary: Int, enabled: Boolean, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp),
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(summary)) },
    )
}

private const val AUTHOR_URL = "https://github.com/Moudjib16"
private const val SOURCE_URL = "https://github.com/Moudjib16/sahl"

@Composable
private fun LinkRow(@StringRes title: Int, url: String) {
    val uriHandler = LocalUriHandler.current
    ListItem(
        // A phone without a browser throws here; doing nothing beats crashing Settings.
        modifier = Modifier
            .clickable { runCatching { uriHandler.openUri(url) } }
            .padding(horizontal = 4.dp),
        headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(url.removePrefix("https://")) },
    )
}

@Composable
private fun RestoreDialog(restore: PreparedRestore, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val exportedOn = restore.exportedAt.atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).localized())
    ConfirmDialog(
        title = stringResource(R.string.settings_restore_confirm_title),
        text = stringResource(R.string.settings_restore_confirm_message, exportedOn),
        confirmLabel = stringResource(R.string.settings_restore_confirm),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@get:StringRes
private val BackupMessage.text: Int
    get() = when (this) {
        BackupMessage.EXPORTED -> R.string.settings_exported
        BackupMessage.EXPORT_FAILED -> R.string.settings_export_failed
        BackupMessage.RESTORED -> R.string.settings_restored
        BackupMessage.RESTORE_FAILED -> R.string.settings_restore_failed
        BackupMessage.NOT_A_BACKUP -> R.string.settings_not_a_backup
        BackupMessage.NEWER_VERSION -> R.string.settings_newer_backup
    }

@get:StringRes
private val ThemeMode.label: Int
    get() = when (this) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
        ThemeMode.AMOLED -> R.string.theme_amoled
    }
