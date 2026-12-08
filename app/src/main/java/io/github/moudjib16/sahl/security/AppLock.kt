package io.github.moudjib16.sahl.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** How long the app may sit in the background before it asks again. */
internal const val RELOCK_AFTER_MILLIS = 60_000L

// Fingerprint, face or the phone's own PIN, pattern or password: whichever the user has set up.
private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

/** Whether returning to the app at [now] needs unlocking again; never on the first start, which locks by itself. */
internal fun needsRelock(enabled: Boolean, backgroundedAt: Long?, now: Long): Boolean =
    enabled && backgroundedAt != null && now - backgroundedAt >= RELOCK_AFTER_MILLIS

/** False when the phone has no screen lock, in which case the app lock could never be opened. */
internal fun canUseAppLock(context: Context): Boolean =
    BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

/** Shows the system's unlock prompt; [onSuccess] runs only when the user is verified. */
internal fun FragmentActivity.authenticate(title: String, onSuccess: () -> Unit) {
    val prompt = BiometricPrompt(
        this,
        ContextCompat.getMainExecutor(this),
        object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        },
    )
    prompt.authenticate(
        BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build(),
    )
}
