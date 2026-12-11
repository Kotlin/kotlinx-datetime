/*
 * Copyright 2019-2024 JetBrains s.r.o. and contributors.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

@file:Suppress("RETURN_VALUE_NOT_USED") // TODO: remove when play.kotlinlang.org supports `val _ = /*...*/`
package kotlinx.datetime.test.samples

import kotlinx.datetime.*
import kotlinx.datetime.format.*
import kotlin.test.*
import kotlin.time.Instant
import kotlin.time.Clock

class TimeZoneSamples {

    @Test
    fun usage() {
        // Using a time zone to convert a local date-time to an instant and back
        val zone = TimeZoneContext.System.get("Europe/Berlin")
        val localDateTime = LocalDate(2021, 3, 28).atTime(2, 16, 20)
        val instant = localDateTime.toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
        check(instant == Instant.parse("2021-03-28T01:16:20Z"))
        val newLocalDateTime = instant.toLocalDateTime(zone)
        check(newLocalDateTime == LocalDate(2021, 3, 28).atTime(3, 16, 20))
    }

    @Test
    fun id() {
        // Getting the ID of a time zone
        check(TimeZoneContext.System.get("America/New_York").id == "America/New_York")
    }

    @Test
    fun toStringSample() {
        // Obtaining a debug representation of a time zone
        val zone = TimeZoneContext.System.get("America/New_York")
        check(zone.toString().contains("America/New_York"))
        // Note that it's not exactly the identifier: use `TimeZone.id` for that!
        check(zone.toString() != "America/New_York")
    }

    @Test
    fun equalsSample() {
        // Comparing time zones for equality is based on their IDs
        val zone1 = TimeZoneContext.System.get("America/New_York")
        val zone2 = TimeZoneContext.System.get("America/New_York")
        check(zone1 == zone2) // different instances, but the same ID
        val zone3 = TimeZoneContext.System.get("UTC+01:00")
        val zone4 = TimeZoneContext.System.get("GMT+01:00")
        check(zone3 != zone4) // the same time zone rules, but different IDs
    }

    @Test
    fun currentSystemDefault() {
        // Getting the current system default time zone and using it for formatting
        // a fixed-width format for log entries
        val logTimeFormat = DateTimeComponents.Format {
            date(LocalDate.Formats.ISO)
            char(' ')
            hour(); char(':'); minute(); char(':'); second(); char('.'); secondFraction(3)
            offset(UtcOffset.Formats.FOUR_DIGITS)
        }
        fun logEntry(message: String, now: Instant = Clock.System.now()): String {
            val formattedTime = logTimeFormat.format {
                context(TimeZoneContext.System.currentTimeZone()) {
                    setDateTime(now.toLocalDateTime())
                    setOffset(now.offset())
                }
            }
            return "[$formattedTime] $message"
        }
        // Outputs a text like `[2024-06-02 08:30:02.515+0200] Starting the application`
        logEntry("Starting the application")
    }

    @Test
    fun utc() {
        // Using the UTC time zone for arithmetic operations
        val localDateTime = LocalDate(2023, 6, 2).atTime(12, 30)
        val instant = localDateTime.toInstant(TimeZone.UTC)
        check(instant == Instant.parse("2023-06-02T12:30:00Z"))
        val newInstant = instant.plus(5, DateTimeUnit.DAY, TimeZone.UTC)
        check(newInstant == Instant.parse("2023-06-07T12:30:00Z"))
        val newLocalDateTime = newInstant.toLocalDateTime(TimeZone.UTC)
        check(newLocalDateTime == LocalDate(2023, 6, 7).atTime(12, 30))
    }

    @Test
    fun constructorFunction() {
        // Constructing a time zone using the factory function
        val zone = TimeZoneContext.System.get("America/New_York")
        check(zone.id == "America/New_York")
    }

    @Test
    fun availableZoneIds() {
        // Constructing every available time zone
        for (zoneId in TimeZoneContext.System.availableZoneIds()) {
            val zone = TimeZoneContext.System.get(zoneId)
            // for fixed-offset time zones, normalization can happen, e.g. "UTC+01" -> "UTC+01:00"
            check(zone.id == zoneId || zone is FixedOffsetTimeZone)
        }
    }

    /**
     * @see instantToLocalDateTime
     */
    @Test
    fun toLocalDateTimeWithContextParameter() {
        // Converting an instant to a local date-time in a specific time zone
        val zone = TimeZoneContext.System.get("America/New_York")
        val instant = Instant.parse("2023-06-02T12:30:00Z")
        val localDateTime = context(zone) {
            instant.toLocalDateTime()
        }
        check(localDateTime == LocalDate(2023, 6, 2).atTime(8, 30))
    }

    /**
     * @see localDateTimeToInstantInZone
     */
    @Test
    fun toInstantWithContextParameter() {
        // Converting a local date-time to an instant in a specific time zone
        val zone = TimeZoneContext.System.get("America/New_York")
        val localDateTime = LocalDate(2023, 6, 2).atTime(12, 30)
        val instant = context(zone) {
            localDateTime.toInstant(TransitionHandler.REJECT_TRANSITIONS)
        }
        check(instant == Instant.parse("2023-06-02T16:30:00Z"))
    }

    /**
     * @see offsetIn
     */
    @Test
    fun offsetAt() {
        // Getting the offset of a time zone at a specific instant
        val zone = TimeZoneContext.System.get("America/New_York")
        val instant = Instant.parse("2023-06-02T12:30:00Z")
        val offset = zone.offsetAt(instant)
        check(offset == UtcOffset(hours = -4))
    }

    @Test
    fun offsetWithContextParameter() {
        // Getting the offset of a time zone at a specific instant
        context(TimeZoneContext.System.get("America/New_York")) {
            val instant = Instant.parse("2023-06-02T12:30:00Z")
            val offset = instant.offset()
            check(offset == UtcOffset(hours = -4))
        }
    }

    @Test
    fun instantToLocalDateTime() {
        // Converting an instant to a local date-time in a specific time zone
        val zone = TimeZoneContext.System.get("America/New_York")
        val instant = Instant.parse("2023-06-02T12:30:00Z")
        val localDateTime = instant.toLocalDateTime(zone)
        check(localDateTime == LocalDate(2023, 6, 2).atTime(8, 30))
    }

    @Test
    fun instantToLocalDateTimeInOffset() {
        // Converting an instant to a local date-time in a specific offset
        val offset = UtcOffset.parse("+01:30")
        val instant = Instant.fromEpochMilliseconds(1685709000000) // "2023-06-02T12:30:00Z"
        val localDateTime = instant.toLocalDateTime(offset)
        check(localDateTime == LocalDate(2023, 6, 2).atTime(14, 0))
    }

    /**
     * @see offsetAt
     */
    @Test
    fun offsetIn() {
        // Getting the offset of a time zone at a specific instant
        val zone = TimeZoneContext.System.get("America/New_York")
        val instant = Instant.parse("2023-06-02T12:30:00Z")
        val offset = instant.offsetIn(zone)
        check(offset == UtcOffset(hours = -4))
    }

    /**
     * @see toInstantWithTwoReceivers
     */
    @Test
    fun localDateTimeToInstantInZone() {
        // Converting a local date-time to an instant in a specific time zone
        val zone = TimeZoneContext.System.get("America/New_York")
        val localDateTime = LocalDate(2023, 6, 2).atTime(12, 30)
        val instant = localDateTime.toInstant(zone, TransitionHandler.REJECT_TRANSITIONS)
        check(instant == Instant.parse("2023-06-02T16:30:00Z"))
    }

    @Test
    fun localDateTimeToInstantInFixedOffsetZone() {
        // Converting a local date-time to an instant in the UTC time zone
        val localDateTime = LocalDate(2023, 6, 2).atTime(12, 30)
        val instant = localDateTime.toInstant(TimeZone.UTC)
        check(instant == Instant.parse("2023-06-02T12:30:00Z"))
    }

    @Test
    fun localDateTimeToInstantInFixedOffsetZoneWithContextParameter() {
        // Converting a local date-time to an instant in the UTC time zone
        val localDateTime = LocalDate(2023, 6, 2).atTime(12, 30)
        context(TimeZone.UTC) {
            val instant = localDateTime.toInstant()
            check(instant == Instant.parse("2023-06-02T12:30:00Z"))
        }
    }

    @Test
    fun localDateTimeToInstantInOffset() {
        // Converting a local date-time to an instant in a specific offset
        val offset = UtcOffset.parse("+01:30")
        val localDateTime = LocalDate(2023, 6, 2).atTime(12, 30)
        val instant = localDateTime.toInstant(offset)
        check(instant == Instant.parse("2023-06-02T11:00:00Z"))
    }

    @Ignore // JS and Wasm/JS crash with UnsupportedOperationException here
    @Test
    fun standardOffsetAt() {
        // Obtain the standard UTC offset (not accounting for daylight savings)
        val timeZone = TimeZoneContext.System.get("Europe/Amsterdam")
        val standardOffset = UtcOffset(hours = 1)
        val someTimeInSummer = Instant.parse("2020-06-01T00:00:00Z")
        val someTimeInWinter = Instant.parse("2020-01-01T00:00:00Z")
        // Summer or winter, the result is the same:
        check(standardOffset == timeZone.standardOffsetAt(someTimeInSummer))
        check(standardOffset == timeZone.standardOffsetAt(someTimeInWinter))
        // During the daylight saving time, the effective offset is different from the standard one!
        check(timeZone.offsetAt(someTimeInSummer) != timeZone.standardOffsetAt(someTimeInSummer))
    }

    @Ignore // fails on Windows; TODO investigate
    @Test
    fun atStartOfDayIn() {
        // Finding the start of a given day in specific time zones
        val zone = TimeZoneContext.System.get("America/Cuiaba")
        // The normal case where `atStartOfDayIn` returns the instant of 00:00:00 in the given time zone.
        val normalDate = LocalDate(2023, 6, 2)
        val startOfDay = normalDate.atStartOfDayIn(zone)
        check(startOfDay.toLocalDateTime(zone) == normalDate.atTime(hour = 0, minute = 0))
        // The edge case where 00:00:00 does not exist in this time zone on this date due to clocks moving forward.
        val dateWithoutMidnight = LocalDate(1985, 11, 2)
        val startOfDayWithoutMidnight = dateWithoutMidnight.atStartOfDayIn(zone)
        check(startOfDayWithoutMidnight.toLocalDateTime(zone) == dateWithoutMidnight.atTime(hour = 1, minute = 0))
    }

    @Ignore // fails on Windows; TODO investigate
    @Test
    fun atStartOfDayWithContextParameter() {
        // Finding the start of a given day in specific time zones
        context(TimeZoneContext.System.get("America/Cuiaba")) {
            // The normal case where `atStartOfDay` returns the instant of 00:00:00 in the given time zone.
            val normalDate = LocalDate(2023, 6, 2)
            val startOfDay = normalDate.atStartOfDay()
            check(startOfDay.toLocalDateTime() == normalDate.atTime(hour = 0, minute = 0))
            // The edge case where 00:00:00 does not exist in this time zone on this date due to clocks moving forward.
            val dateWithoutMidnight = LocalDate(1985, 11, 2)
            val startOfDayWithoutMidnight = dateWithoutMidnight.atStartOfDay()
            check(startOfDayWithoutMidnight.toLocalDateTime() == dateWithoutMidnight.atTime(hour = 1, minute = 0))
        }
    }

    @Test
    fun offsetInfoFor() {
        val zone = TimeZoneContext.System.get("Europe/Berlin")
        val dateTimes = listOf(
            LocalDateTime(2023, 6, 2, 12, 30), // regular
            LocalDateTime(2023, 3, 26, 2, 30), // clocks moved forward: time gap
            LocalDateTime(2023, 10, 29, 2, 30), // clocks moved backward: time overlap
        )
        val offsetDescriptions = dateTimes.map { dateTime ->
            when (val offsetInfo = zone.offsetInfoFor(dateTime)) {
                is LocalDateTimeOffsetInfo.Regular -> offsetInfo.offset.toString()
                is LocalDateTimeOffsetInfo.Gap ->
                    "moving at ${offsetInfo.transitionInstant} " +
                        "from ${offsetInfo.offsetBefore} to ${offsetInfo.offsetAfter} (gap)"
                is LocalDateTimeOffsetInfo.Overlap ->
                    "moving at ${offsetInfo.transitionInstant} " +
                        "from ${offsetInfo.offsetBefore} to ${offsetInfo.offsetAfter} (overlap)"
            }
        }
        check(offsetDescriptions == listOf(
            "+02:00",
            "moving at 2023-03-26T01:00:00Z from +01:00 to +02:00 (gap)",
            "moving at 2023-10-29T01:00:00Z from +02:00 to +01:00 (overlap)",
        ))
    }

    @Test
    fun offsetInfoWithContextParameter() {
        context(TimeZoneContext.System.get("Europe/Berlin")) {
            val dateTimes = listOf(
                LocalDateTime(2023, 6, 2, 12, 30), // regular
                LocalDateTime(2023, 3, 26, 2, 30), // clocks moved forward: time gap
                LocalDateTime(2023, 10, 29, 2, 30), // clocks moved backward: time overlap
            )
            val offsetDescriptions = dateTimes.map { dateTime ->
                when (val offsetInfo = dateTime.offsetInfo()) {
                    is LocalDateTimeOffsetInfo.Regular -> offsetInfo.offset.toString()
                    is LocalDateTimeOffsetInfo.Gap ->
                        "moving at ${offsetInfo.transitionInstant} " +
                            "from ${offsetInfo.offsetBefore} to ${offsetInfo.offsetAfter} (gap)"
                    is LocalDateTimeOffsetInfo.Overlap ->
                        "moving at ${offsetInfo.transitionInstant} " +
                            "from ${offsetInfo.offsetBefore} to ${offsetInfo.offsetAfter} (overlap)"
                }
            }
            check(offsetDescriptions == listOf(
                "+02:00",
                "moving at 2023-03-26T01:00:00Z from +01:00 to +02:00 (gap)",
                "moving at 2023-10-29T01:00:00Z from +02:00 to +01:00 (overlap)",
            ))
        }
    }

    @Test
    fun transitionsAfter() {
        // List all transitions that will happen tomorrow
        val tomorrow = LocalDate(2026, 3, 29)
        val timeZone = TimeZoneContext.System.get("Europe/Berlin")
        val midnight = tomorrow.atStartOfDayIn(timeZone)
        val tomorrowsTransitions = timeZone.transitionsAfter(midnight).takeWhile {
            it.transitionInstant.toLocalDateTime(timeZone).date == tomorrow
        }.toList()
        check(tomorrowsTransitions == listOf(
            LocalDateTimeOffsetInfo.Transition(
                Instant.parse("2026-03-29T01:00:00Z"), UtcOffset(1), UtcOffset(2)
            )
        ))
    }

    @Test
    fun transitionsBefore() {
        // List the last three transitions before the current moment
        val now = Instant.parse("2026-11-03T16:23:01Z")
        val timeZone = TimeZoneContext.System.get("Europe/Berlin")
        val lastThreeTransitions = timeZone.transitionsBefore(now).take(3).toList()
        check(lastThreeTransitions == listOf(
            LocalDateTimeOffsetInfo.Transition(
                Instant.parse("2026-10-25T01:00:00Z"), UtcOffset(2), UtcOffset(1)
            ),
            LocalDateTimeOffsetInfo.Transition(
                Instant.parse("2026-03-29T01:00:00Z"), UtcOffset(1), UtcOffset(2)
            ),
            LocalDateTimeOffsetInfo.Transition(
                Instant.parse("2025-10-26T01:00:00Z"), UtcOffset(2), UtcOffset(1)
            )
        ))
    }

    class FixedOffsetTimeZoneSamples {
        @Test
        fun casting() {
            // Providing special behavior for fixed-offset time zones
            val localDateTime = LocalDate(2023, 6, 2).atTime(12, 30)
            for ((zoneId, expectedString) in listOf(
                "UTC+01:30" to "2023-06-02T12:30+01:30",
                "Europe/Berlin" to "2023-06-02T12:30+02:00[Europe/Berlin]",
            )) {
                val zone = TimeZoneContext.System.get(zoneId)
                // format the local date-time with either just the offset or the offset and the full time zone
                val formatted = buildString {
                    append(localDateTime)
                    if (zone is FixedOffsetTimeZone) {
                        append(zone.offset)
                    } else {
                        append(
                            localDateTime
                                .toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE)
                                .offsetIn(zone)
                        )
                        append('[')
                        append(zone.id)
                        append(']')
                    }
                }
                check(formatted == expectedString)
            }
        }

        @Test
        fun constructorFunction() {
            // Constructing a fixed-offset time zone using an offset
            val offset = UtcOffset(hours = 1, minutes = 30)
            val zone = FixedOffsetTimeZone(offset)
            check(zone.id == "+01:30")
            check(zone.offset == offset)
        }

        @Test
        fun offset() {
            // Getting the offset of a fixed-offset time zone
            val zone = TimeZoneContext.System.get("UTC+01:30") as FixedOffsetTimeZone
            check(zone.id == "UTC+01:30")
            check(zone.offset == UtcOffset(hours = 1, minutes = 30))
        }
    }
}

