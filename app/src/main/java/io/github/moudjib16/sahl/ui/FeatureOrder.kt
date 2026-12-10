package io.github.moudjib16.sahl.ui

import io.github.moudjib16.sahl.core.featureapi.AppFeature

/**
 * Features the user arranged come first, in their order. The rest, such as a feature added in a
 * later version, follow in their default order, so a new feature never pushes in between.
 */
fun Collection<AppFeature>.inUserOrder(userOrder: List<String>): List<AppFeature> =
    sortedWith(compareBy({ userOrder.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }, { it.order }))
