package io.github.moudjib16.sahl.navigation

import io.github.moudjib16.sahl.core.datastore.UserPreferencesRepository
import io.github.moudjib16.sahl.core.featureapi.FeatureIntent
import io.github.moudjib16.sahl.core.featureapi.FeatureIntentHandler
import io.github.moudjib16.sahl.core.featureapi.FeatureLinks
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves [FeatureIntent]s through the Hilt-bound handlers while staying silent when the target
 * feature is hidden by the user.
 */
@Singleton
class AppFeatureLinks @Inject constructor(
    private val handlers: Set<@JvmSuppressWildcards FeatureIntentHandler>,
    private val preferences: UserPreferencesRepository,
) : FeatureLinks {
    override suspend fun routeFor(intent: FeatureIntent): Any? {
        val hidden = preferences.hiddenFeatures.first()
        for (handler in handlers) {
            if (handler.targetFeatureId in hidden) continue
            handler.routeFor(intent)?.let { return it }
        }
        return null
    }
}
