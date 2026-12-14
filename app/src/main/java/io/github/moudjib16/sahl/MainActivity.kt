package io.github.moudjib16.sahl

import android.content.Context
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.moudjib16.sahl.core.common.AppLocale
import io.github.moudjib16.sahl.core.datastore.ThemeMode
import io.github.moudjib16.sahl.core.featureapi.AppFeature
import io.github.moudjib16.sahl.core.featureapi.SearchSource
import io.github.moudjib16.sahl.core.ui.LocalWeekStart
import io.github.moudjib16.sahl.core.ui.SahlAccent
import io.github.moudjib16.sahl.core.ui.SahlTheme
import io.github.moudjib16.sahl.core.ui.SPLASH_ANIMATION_MILLIS
import io.github.moudjib16.sahl.core.ui.ZelligeSplash
import io.github.moudjib16.sahl.security.authenticate
import io.github.moudjib16.sahl.ui.LockScreen
import io.github.moudjib16.sahl.ui.SahlApp
import io.github.moudjib16.sahl.ui.UpdateDialog
import io.github.moudjib16.sahl.ui.WelcomeDialog
import io.github.moudjib16.sahl.ui.WhatsNewDialog
import io.github.moudjib16.sahl.ui.inUserOrder
import io.github.moudjib16.sahl.widgets.WidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

// A FragmentActivity because BiometricPrompt shows its dialog as a fragment.
@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    @Inject
    lateinit var features: Set<@JvmSuppressWildcards AppFeature>

    @Inject
    lateinit var searchSources: Set<@JvmSuppressWildcards SearchSource>

    private val viewModel: MainActivityViewModel by viewModels()

    // Activities are created from the package's configuration, not the Application's, so the app's
    // language has to be applied here too.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val dynamicColor by viewModel.dynamicColor.collectAsStateWithLifecycle()
            val accentColor by viewModel.accentColor.collectAsStateWithLifecycle()
            val hiddenFeatures by viewModel.hiddenFeatures.collectAsStateWithLifecycle()
            val pinnedFeatures by viewModel.pinnedFeatures.collectAsStateWithLifecycle()
            val featureOrder by viewModel.featureOrder.collectAsStateWithLifecycle()
            val sortedFeatures = remember(featureOrder) { features.inUserOrder(featureOrder) }
            val appLockEnabled by viewModel.appLockEnabled.collectAsStateWithLifecycle()
            val weekStart by viewModel.weekStart.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK, ThemeMode.AMOLED -> true
            }

            // System bar icons must follow the app's theme, which can differ from the device's.
            DisposableEffect(darkTheme) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // The bottom bar paints behind the navigation bar, so the system scrim is not needed.
                    window.isNavigationBarContrastEnforced = false
                }
                onDispose {}
            }

            // Saveable so rotating doesn't replay the splash; deep links from shortcuts and widgets open directly.
            val openedFromDeepLink = intent?.data?.scheme == "sahl"
            var splashVisible by rememberSaveable { mutableStateOf(!openedFromDeepLink) }
            val splashAnimation by viewModel.splashAnimation.collectAsStateWithLifecycle()
            LaunchedEffect(splashAnimation, splashVisible) {
                if (!splashVisible) return@LaunchedEffect
                val animated = splashAnimation ?: return@LaunchedEffect
                delay(if (animated) SPLASH_ANIMATION_MILLIS + SPLASH_HOLD_MILLIS else STILL_SPLASH_MILLIS)
                splashVisible = false
            }

            // With the lock on, the recent apps screen shows a blank card instead of the user's data.
            LaunchedEffect(appLockEnabled) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) setRecentsScreenshotEnabled(!appLockEnabled)
            }

            SahlTheme(
                darkTheme = darkTheme,
                amoled = themeMode == ThemeMode.AMOLED,
                dynamicColor = dynamicColor,
                accent = SahlAccent.entries[accentColor.ordinal],
            ) {
                val lockState = viewModel.lockState
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    // The app stays composed under the lock so its navigation and form state survive.
                    if (lockState != LockState.UNKNOWN) {
                        val visibleFeatures = sortedFeatures.filterNot { it.id in hiddenFeatures }
                        val searchableFeatureIds = remember(searchSources) { searchSources.mapTo(mutableSetOf()) { it.featureId } }
                        CompositionLocalProvider(LocalWeekStart provides weekStart) {
                            SahlApp(
                                features = sortedFeatures,
                                visibleFeatures = visibleFeatures,
                                pinnedFeatures = visibleFeatures.filter { it.id in pinnedFeatures },
                                searchableFeatureIds = searchableFeatureIds,
                                modifier = if (lockState == LockState.LOCKED) Modifier.clearAndSetSemantics {} else Modifier,
                            )
                        }
                    }
                    // Waits for the splash and the lock, so the notes are not read through or behind them.
                    if (lockState == LockState.UNLOCKED && !splashVisible) {
                        val update = viewModel.availableUpdate
                        if (viewModel.showWelcome) {
                            WelcomeDialog(onDismiss = viewModel::dismissWelcome)
                        } else if (viewModel.showWhatsNew) {
                            WhatsNewDialog(viewModel.versionName, onDismiss = viewModel::dismissWhatsNew)
                        } else if (update != null) {
                            UpdateDialog(update, onDone = viewModel::dismissUpdate)
                        }
                    }
                    if (lockState == LockState.LOCKED) {
                        val title = getString(R.string.lock_prompt_title)
                        LockScreen(onUnlock = { authenticate(title, onSuccess = viewModel::unlock) })
                    }
                    AnimatedVisibility(
                        visible = splashVisible,
                        enter = EnterTransition.None,
                        exit = fadeOut(tween(durationMillis = if (splashAnimation == false) 150 else 350)),
                    ) {
                        ZelligeSplash(animated = splashAnimation)
                    }
                }
            }
        }
    }

    // Elapsed time since boot, so changing the phone's clock cannot shorten or skip the lock.
    override fun onStart() {
        super.onStart()
        viewModel.onForeground(SystemClock.elapsedRealtime())
        lifecycleScope.launch { WidgetUpdater.updateAll(this@MainActivity) }
    }

    override fun onStop() {
        super.onStop()
        viewModel.onBackground(SystemClock.elapsedRealtime())
    }
}

// The finished word stays a moment before the fade, so it can be read.
private const val SPLASH_HOLD_MILLIS = 300L
private const val STILL_SPLASH_MILLIS = 150L
