/*
 * Copyright 2019-2024 JetBrains s.r.o. and contributors.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

package kotlinx.datetime.internal

import kotlinx.datetime.*
import kotlinx.datetime.internal.JSJoda.ZoneId
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlin.js.*
import kotlin.sequences.sequence
import kotlin.time.Duration

private val jodaTzdb: Result<TimeZoneDatabase?> = runCatching {
    /**
     * References:
     * - <https://momentjs.com/timezone/docs/#/data-formats/packed-format/>
     * - https://github.com/js-joda/js-joda/blob/8c1a7448db92ca014417346049fb64b55f7b1ac1/packages/timezone/src/MomentZoneRulesProvider.js#L78-L94
     * - https://github.com/js-joda/js-joda/blob/8c1a7448db92ca014417346049fb64b55f7b1ac1/packages/timezone/src/unpack.js
     * - <https://momentjs.com/timezone/docs/#/zone-object/>
     */
    fun charCodeToInt(char: Char): Int = when (char) {
        in '0'..'9' -> char - '0'
        in 'a'..'z' -> char - 'a' + 10
        in 'A'..'X' -> char - 'A' + 36
        else -> throw IllegalArgumentException("Invalid character: $char")
    }
    /** converts a base60 number of minutes to a whole number of seconds */
    fun base60MinutesInSeconds(string: String): Long {
        val parts = string.split('.')

        // handle negative numbers
        val sign: Int
        val minuteNumberStart: Int
        if (string.startsWith('-')) {
            minuteNumberStart = 1
            sign = -1
        } else {
            minuteNumberStart = 0
            sign = 1
        }

        // handle digits before the decimal (whole minutes)
        val whole = parts[0]
        val wholeMinutes: Long = (minuteNumberStart..whole.lastIndex).map { charCodeToInt(whole[it]) }.fold(0L) {
            acc, digit -> 60 * acc + digit
        }

        // handle digits after the decimal (seconds and less)
        val seconds = parts.getOrNull(1)?.let { fractional ->
            when (fractional.length) {
                1 -> charCodeToInt(fractional[0]) // single digit, representing seconds
                0 -> 0 // actually no fractional part
                else -> {
                    charCodeToInt(fractional[0]) + charCodeToInt(fractional[1]).let {
                        if (it >= 30) 1 else 0 // rounding the seconds digit
                    }
                }
            }
        } ?: 0

        return (wholeMinutes * SECONDS_PER_MINUTE + seconds) * sign
    }

    val zones = mutableMapOf<String, TimeZoneRules>()
    val (zonesPacked, linksPacked) = readTzdb() ?: return@runCatching null
    for (zone in zonesPacked) {
        val components = zone.split('|')
        val offsets = components[2].split(' ').map {
            UtcOffset(null, null, -base60MinutesInSeconds(it).toInt())
        }
        val indices = components[3].map { charCodeToInt(it) }
        val lengthsOfPeriodsWithOffsets = components[4].split(' ').map(::base60MinutesInSeconds)
        zones[components[0]] = TimeZoneRules(
            transitionEpochSeconds = lengthsOfPeriodsWithOffsets.runningReduce(Long::plus).let {
                if (it.size == indices.size - 1) it else it.take(indices.size - 1)
            },
            offsets = indices.map { offsets[it] },
            recurringZoneRules = null,
            standardOffsetInformation = StandardOffsetInformation.None,
        )
    }
    for (link in linksPacked) {
        val components = link.split('|')
        zones[components[0]]?.let { rules ->
            zones[components[1]] = rules
        }
    }
    @OptIn(ExperimentalForInheritanceTimeZoneApi::class)
    object : TimeZoneDatabase {
        override fun availableZoneIds(): Set<String> = zones.keys
        override fun getOrNull(id: String): TimeZone? = zones[id]?.let { RuleBasedTimeZone(it, id, this) }
        override fun toString(): String = "JsJoda"
    }
}

@OptIn(ExperimentalForInheritanceTimeZoneApi::class)
private object SystemTimeZone: TimeZone() {
    override val id: String get() = "SYSTEM"

    override fun standardOffsetAt(instant: Instant): Nothing = throw UnsupportedOperationException(
        "Use TimeZoneContext.Bundled from kotlinx-datetime-zoneinfo to obtain standard offset information. " +
        "See <https://github.com/Kotlin/kotlinx-datetime#timezone-databases>"
    )

    /* https://github.com/js-joda/js-joda/blob/8c1a7448db92ca014417346049fb64b55f7b1ac1/packages/core/src/zone/SystemDefaultZoneRules.js#L21-L24 */
    override fun offsetAt(instant: Instant): UtcOffset =
        UtcOffset(minutes = -Date(instant.toEpochMilliseconds().toDouble()).getTimezoneOffset().toInt())

    // Assuming there are not going to be multiple transitions on the same day or transitions of 24 hours or longer
    override fun offsetInfoFor(dateTime: LocalDateTime): LocalDateTimeOffsetInfo {
        val offsetGuess = offsetAt(dateTime.toInstant(UTC))
        val instantGuess = dateTime.toInstant(offsetGuess)
        val offsetBefore = offsetAt(instantGuess - 24.hours)
        val offsetAfter = offsetAt(instantGuess + 24.hours)
        // No transitions (assuming no wild irregularities)
        if (offsetBefore == offsetAfter) return LocalDateTimeOffsetInfo.Regular(offsetGuess)
        // Binary search for the transition
        val transitionStart = binSearchTransition(offsetBefore, instantGuess, (-24).hours, 24.hours)
        return if (offsetBefore.totalSeconds < offsetAfter.totalSeconds) {
            // Gap
            when {
                dateTime < transitionStart.toLocalDateTime(offsetBefore) -> LocalDateTimeOffsetInfo.Regular(offsetBefore)
                dateTime >= transitionStart.toLocalDateTime(offsetAfter) -> LocalDateTimeOffsetInfo.Regular(offsetAfter)
                else -> LocalDateTimeOffsetInfo.Gap(transitionStart, offsetBefore, offsetAfter)
            }
        } else {
            // Overlap
            when {
                dateTime < transitionStart.toLocalDateTime(offsetAfter) -> LocalDateTimeOffsetInfo.Regular(offsetBefore)
                dateTime >= transitionStart.toLocalDateTime(offsetBefore) -> LocalDateTimeOffsetInfo.Regular(offsetAfter)
                else -> LocalDateTimeOffsetInfo.Overlap(transitionStart, offsetBefore, offsetAfter)
            }
        }
    }

    override fun transitionsAfter(instant: Instant): Sequence<LocalDateTimeOffsetInfo.Transition> = sequence {
        var currentInstant = maxOf(instant, ASSUME_NO_TRANSITIONS_BEFORE)
        var currentOffset = offsetAt(currentInstant)
        var lastSeenTransition: Instant? = null
        /*
         * The narrowest recorded span of time after which a UTC offset got repeated is just short of seven days:
         * `America/Noronha: UTC-02 - 2000-10-08T02:00:00Z - UTC-01 - 2000-10-15T01:00:00Z - UTC-02`
         * We can safely jump six days at a time, and if we don't find a transition, safely assume that there was none.
         */
        val step = 6.days
        while (
            /** Stop at some point. We could have chosen `Instant.fromEpochSeconds(MAX_SAFE_INTEGER)`,
             * but [Instant.DISTANT_FUTURE] comes even earlier. */
            currentInstant < Instant.DISTANT_FUTURE
            /** Also stop if there's a year without transitions after [ASSUME_NO_EMPTY_YEARS_IN_BETWEEN_AFTER].
             * See the docs for the latter for details. */
            && (currentInstant < ASSUME_NO_EMPTY_YEARS_IN_BETWEEN_AFTER
                || (lastSeenTransition ?: instant) + 366.days > currentInstant)
        ) {
            val nextInstant = currentInstant + step
            val laterOffset = offsetAt(nextInstant)
            if (laterOffset != currentOffset) {
                val transitionInstant = binSearchTransition(currentOffset, currentInstant, Duration.ZERO, step)
                yield(LocalDateTimeOffsetInfo.Transition(transitionInstant, currentOffset, laterOffset))
                currentInstant = transitionInstant + step
                currentOffset = laterOffset
                lastSeenTransition = transitionInstant
            } else {
                currentInstant = nextInstant
            }
        }
    }

    override fun transitionsBefore(instant: Instant): Sequence<LocalDateTimeOffsetInfo.Transition> = sequence {
        var currentInstant = if (instant < ASSUME_NO_EMPTY_YEARS_IN_BETWEEN_AFTER) {
            instant
        } else run {
            val startingOffset = offsetAt(instant)
            // We are far into the future. First, figure out if DST/STD transitions stretch into infinity or are absent.
            repeat(61 /* ceil(1 year / 6 days) */) {
                if (offsetAt(instant + 6.days * (it + 1)) != startingOffset) {
                    return@run instant // there are known transitions, don't skip anything
                }
            }
            ASSUME_NO_EMPTY_YEARS_IN_BETWEEN_AFTER
        }
        var currentOffset = offsetAt(currentInstant)
        val step = 6.days
        while (currentInstant > ASSUME_NO_TRANSITIONS_BEFORE) {
            val previousInstant = currentInstant - step
            val earlierOffset = offsetAt(previousInstant)
            if (earlierOffset != currentOffset) {
                val transitionInstant = binSearchTransition(earlierOffset, previousInstant, Duration.ZERO, step)
                yield(LocalDateTimeOffsetInfo.Transition(transitionInstant, earlierOffset, currentOffset))
                currentInstant = transitionInstant - step
                currentOffset = earlierOffset
            } else {
                currentInstant = previousInstant
            }
        }
    }

    /**
     * Returns the first moment that has a different UTC offset than [offsetBefore].
     */
    private fun binSearchTransition(offsetBefore: UtcOffset, startingPoint: Instant, initialL: Duration, initialR: Duration): Instant {
        // Zeroing out sub-millisecond values, as JS Date() can't handle them
        val startingPoint = Instant.fromEpochSeconds(
            startingPoint.epochSeconds,
            startingPoint.nanosecondsOfSecond.let { it - (it % 1_000_000) }
        )
        // Binary search for the transition
        var l = initialL.inWholeMilliseconds
        var r = initialR.inWholeMilliseconds
        while (l != r) {
            val current = l + (r - l) / 2
            if (offsetAt(startingPoint + current.milliseconds) == offsetBefore) {
                l = current + 1
            } else {
                r = current
            }
        }
        return startingPoint + l.milliseconds
    }

    override fun toString(): String = "SYSTEM"

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = id.hashCode()
}

/**
 * In theory, it's possible to have this:
 * - Year N: some transitions.
 * - Year (N+1): no transitions for the entire year.
 * - Year (N+1+k): suddenly, transitions again.
 *
 * In practice, such transitions are possible in the past or in the near future.
 * Distant future is controlled by programmatic rules that are either 1) empty, or
 * 2) switch to and from the daylight saving time, creating two transitions per year.
 *
 * We arbitrarily choose [ASSUME_NO_EMPTY_YEARS_IN_BETWEEN_AFTER] to be in 2038 and,
 * on encountering a year without any transitions after 2038, assume that the programmatic
 * rules for the distant future require no transitions.
 */
private val ASSUME_NO_EMPTY_YEARS_IN_BETWEEN_AFTER = Instant.fromEpochSeconds(Int.MAX_VALUE.toLong())

/**
 * The earliest transition in the timezone database is in 1835.
 */
private val ASSUME_NO_TRANSITIONS_BEFORE = Instant.fromEpochSeconds(-4260211200)

internal external class Date() {
    constructor(milliseconds: Double)
    fun getTimezoneOffset(): Double
}

internal actual fun currentSystemDefaultTimeZone(): TimeZone =
    ZoneId.systemDefault().id().let { name ->
        if (name == "SYSTEM") SystemTimeZone else systemTimezoneDatabase.get(name)
    }

@OptIn(ExperimentalForInheritanceTimeZoneApi::class)
internal actual val timeZoneDatabaseImpl: TimeZoneDatabase = object: TimeZoneDatabase {
    override fun get(id: String): TimeZone = if (id == "SYSTEM") {
        val name = ZoneId.systemDefault().id()
        if (name == "SYSTEM") SystemTimeZone
        else TimeZoneContext.System.get(name)
    } else {
        val tzdb = jodaTzdb.getOrThrow() ?: throw IllegalTimeZoneException("js-joda timezone database is not available")
        tzdb.get(id)
    }

    override fun getOrNull(id: String): TimeZone? = if (id == "SYSTEM") {
        val name = ZoneId.systemDefault().id()
        if (name == "SYSTEM") SystemTimeZone
        else TimeZoneContext.System.getOrNull(name)
    } else {
        jodaTzdb.getOrThrow()?.getOrNull(id)
    }

    override fun availableZoneIds(): Set<String> = jodaTzdb.getOrThrow()?.availableZoneIds() ?: setOf("UTC")

    override fun toString() = "TzdbJsJodaBased"
}

internal actual val systemTimeZoneIdProvider: TimeZoneIdProvider = object: TimeZoneIdProvider {
    override fun currentTimeZoneId(): String = currentTimeZoneIdImpl()
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun currentTimeZoneIdImpl(): String = js("Intl.DateTimeFormat().resolvedOptions().timeZone")
