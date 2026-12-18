/*
 * Copyright 2019-2020 JetBrains s.r.o.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

@file:OptIn(ExperimentalForeignApi::class, UnsafeNumber::class)

package kotlinx.datetime

import kotlinx.cinterop.*
import kotlinx.datetime.internal.NANOS_PER_ONE
import platform.Foundation.*
import kotlin.time.Instant

/**
 * Converts the [Instant] to an instance of [NSDate].
 *
 * The conversion is lossy: Darwin uses millisecond precision to represent dates, and [Instant] allows for nanosecond
 * resolution.
 *
 * This method will be removed once the standard library starts providing it.
 */
@Suppress("INVISIBLE_REFERENCE") @kotlin.internal.LowPriorityInOverloadResolution // in case `kotlin.time` adopts it
public fun Instant.toNSDate(): NSDate {
    val secs = epochSeconds * 1.0 + nanosecondsOfSecond / 1.0e9
    if (secs < NSDate.distantPast.timeIntervalSince1970 || secs > NSDate.distantFuture.timeIntervalSince1970) {
        throw IllegalArgumentException("Boundaries of NSDate exceeded")
    }
    return NSDate.dateWithTimeIntervalSince1970(secs)
}

@PublishedApi
@Suppress("DEPRECATION_ERROR")
internal fun kotlinx.datetime.Instant.toNSDate(): NSDate = toStdlibInstant().toNSDate()

/**
 * Converts the [NSDate] to the corresponding [Instant].
 *
 * Note that the [NSDate] stores a [Double] value.
 * This means that the results of this conversion may be imprecise.
 * For example, if the [NSDate] only has millisecond or microsecond precision logically,
 * due to conversion artifacts in [Double] values, the result may include non-zero nanoseconds.
 *
 * This method will be removed once the standard library starts providing it.
 */
@Suppress("INVISIBLE_REFERENCE") @kotlin.internal.LowPriorityInOverloadResolution // in case `kotlin.time` adopts it
public fun NSDate.toKotlinInstant(): Instant {
    val secs = timeIntervalSince1970()
    val fullSeconds = secs.toLong()
    val nanos = (secs - fullSeconds) * NANOS_PER_ONE
    return Instant.fromEpochSeconds(fullSeconds, nanos.toLong())
}

@PublishedApi
@Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE", "DEPRECATION_ERROR")
@kotlin.internal.LowPriorityInOverloadResolution
internal fun NSDate.toKotlinInstant(youShallNotPass: OverloadMarker = OverloadMarker.INSTANCE): Instant =
    toKotlinInstant()

/**
 * Converts the [TimeZone] to [NSTimeZone].
 *
 * This function only takes the [TimeZone.id] into account.
 * It does not inspect the transition rules associated with `this` time zone.
 *
 * If the time zone is represented as a fixed number of seconds from UTC+0 (for example, if it is the result of a call
 * to [FixedOffsetTimeZone.offset]) and the offset is not given in even minutes but also includes seconds, this method throws
 * [IllegalArgumentException] to denote that lossy conversion would happen, as Darwin internally rounds the offsets
 * to the nearest minute.
 *
 * If the time zone is unknown to the Foundation framework, [IllegalArgumentException] will be thrown.
 */
public fun TimeZone.toNSTimeZone(): NSTimeZone = if (this is FixedOffsetTimeZone) {
    require(offset.totalSeconds % 60 == 0) {
        "NSTimeZone cannot represent fixed-offset time zones with offsets not expressed in whole minutes: $this"
    }
    NSTimeZone.timeZoneForSecondsFromGMT(offset.totalSeconds.convert())
} else {
    NSTimeZone.timeZoneWithName(id)
        ?: NSTimeZone.timeZoneWithAbbreviation(id)
        ?: throw IllegalArgumentException("The Foundation framework does not support the timezone '$id'")
}

/**
 * Converts the [NSTimeZone] to the corresponding [TimeZone].
 */
@Deprecated(
    "Use the overload that specifies the timezone database to use.",
    ReplaceWith("toKotlinTimeZone(TimeZoneContext.System)"),
)
public fun NSTimeZone.toKotlinTimeZone(): TimeZone = toKotlinTimeZone(TimeZoneContext.System)

/**
 * Converts the [NSTimeZone] to the corresponding [TimeZone]
 * by looking up the given [NSTimeZone.name] in the [timeZoneDatabase].
 */
public fun NSTimeZone.toKotlinTimeZone(timeZoneDatabase: TimeZoneDatabase): TimeZone =
    timeZoneDatabase.get(name)

/**
 * Converts the given [LocalDate] to [NSDateComponents].
 *
 * Of all the fields, only the bare minimum required for uniquely identifying the date are set.
 */
public fun LocalDate.toNSDateComponents(): NSDateComponents {
    val components = NSDateComponents()
    components.year = year.convert()
    components.month = month.number.convert()
    components.day = day.convert()
    return components
}

/**
 * Converts the given [LocalDateTime] to [NSDateComponents].
 *
 * Of all the fields, only the bare minimum required for uniquely identifying the date and time are set.
 */
public fun LocalDateTime.toNSDateComponents(): NSDateComponents {
    val components = date.toNSDateComponents()
    components.hour = hour.convert()
    components.minute = minute.convert()
    components.second = second.convert()
    components.nanosecond = nanosecond.convert()
    return components
}

/**
 * Converts the given [YearMonth] to [NSDateComponents].
 *
 * Of all the fields, only the bare minimum required for uniquely identifying the year and month are set.
 */
public fun YearMonth.toNSDateComponents(): NSDateComponents {
    val components = NSDateComponents()
    components.year = year.convert()
    components.month = month.number.convert()
    return components
}
