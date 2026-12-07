package io.github.moudjib16.sahl.feature.todo.data

import java.time.LocalTime

/**
 * A due date without a time is stored at the last minute of that local day,
 * so it is not overdue until the day is over and can be shown without a time.
 */
val DateOnlyTime: LocalTime = LocalTime.of(23, 59)
