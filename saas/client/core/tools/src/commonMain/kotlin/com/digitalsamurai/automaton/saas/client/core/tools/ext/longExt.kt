package com.digitalsamurai.automaton.saas.client.core.tools.ext

import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant


@OptIn(ExperimentalTime::class)
public fun Long.toTimestampString(): String {
    val instant = Instant.fromEpochMilliseconds(this)
    val dateTime = instant.toLocalDateTime(TimeZone.currentSystemDefault())
//    return "%02d.%02d.%04d %02d:%02d".format <--- not available
    return "${dateTime.day.toString().padStart(2, '0')}.${
        dateTime.month.number.toString().padStart(2, '0')
    }.${dateTime.year} " +
            dateTime.hour.toString().padStart(2, '0') +
            ":${dateTime.minute.toString().padStart(2, '0')}"
}

public fun Int.toBoolean(): Boolean? {
    return when (this) {
        0 -> false
        1 -> true
        else -> null
    }
}