package io.github.moudjib16.sahl.release

/**
 * Versions before 1.2 stored nothing, so a missing [lastOpened] is either a fresh install, which
 * has no news to show, or an update from one of them. Clearing app storage on an already-updated
 * install also leaves [lastOpened] null while [freshInstall] is false, so it shows "What's new".
 */
internal fun shouldShowWhatsNew(lastOpened: Int?, current: Int, freshInstall: Boolean): Boolean =
    if (lastOpened == null) !freshInstall else lastOpened < current

internal fun shouldShowWelcome(lastOpened: Int?, freshInstall: Boolean): Boolean =
    lastOpened == null && freshInstall
