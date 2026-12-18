/*
 * Copyright 2019-2020 JetBrains s.r.o.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

@file:kotlin.jvm.JvmMultifileClass
@file:kotlin.jvm.JvmName("TimeZoneKt")

package kotlinx.datetime

import kotlinx.serialization.Serializable
import kotlinx.datetime.serializers.*
import kotlin.time.Instant

/**
 * A time zone, provides the conversion between [Instant] and [LocalDateTime] values
 * using a collection of rules specifying which [LocalDateTime] value corresponds to each [Instant].
 *
 * A time zone can be used in [Instant.toLocalDateTime] and [LocalDateTime.toInstant], and also in
 * those arithmetic operations on [Instant] that require knowing the calendar.
 *
 * To obtain a [TimeZone], typically, a [TimeZoneContext], such as [TimeZoneContext.System] is used.
 * - [TimeZoneContext.currentTimeZone] returns the currently chosen time zone.
 * - [TimeZoneContext.get] returns the time zone with the specified identifier, like
 *   `"Europe/Berlin"`, `"America/Los_Angeles"`, etc. For a list of such identifiers,
 *   see [TimeZoneContext.availableZoneIds].
 *
 * Also, the constant [TimeZone.UTC] is provided for the UTC time zone.
 *
 * On the JVM, there are `TimeZone.toJavaZoneId()` and `java.time.ZoneId.toKotlinTimeZone()`
 * extension functions to convert between `kotlinx.datetime` and `java.time` objects used for the same purpose.
 * Similarly, on the Darwin platforms, there are `TimeZone.toNSTimeZone()` and `NSTimeZone.toKotlinTimeZone()` extension
 * functions.
 *
 * ### Note on future instants
 *
 * Keep in mind that for the future moments, a [TimeZone] object only provides an estimate based on the current
 * version of the timezone rules.
 * For instance, as of writing, [transitionsAfter] called on `Europe/Berlin` enumerates two transitions in 2037,
 * one in March, and the other in October.
 * However, by 2037, daylight saving time transitions in Berlin may be abolished or moved to different dates.
 * When dealing with future moments, do not treat [TimeZone] behaviors as authoritative and avoid caching the results.
 *
 * ### Serializing a [TimeZone]
 *
 * Special care must be taken to serialize and deserialize a [TimeZone].
 *
 * - A timezone identifier that is available on one system may be unavailable on another one.
 *   For example, in 2025, `America/Coyhaique` was introduced as a new timezone identifier.
 *   A system whose timezone database was updated before 2025 wouldn't be able to recognize that identifier.
 * - For a given timezone identifier, the behavior of the corresponding [TimeZone] object
 *   also depends on the system configuration.
 *   For example, in 2026, British Columbia decided to abolish daylight saving time transitions
 *   and stay on a fixed [offset][UtcOffset] permanently.
 *   Querying the [TimeZone] corresponding to the `America/Vancouver` identifier on an up-to-date system
 *   would recognize this change,
 *   but a system with an outdated timezone database would behave as if DST transitions were still practiced there.
 *
 * To sum it up, unless you control the timezone database, do not expect deserialization of valid timezone identifiers
 * to succeed, and even when it succeeds, expect to see different results between systems.
 * Consider sending [LocalDateTime] and [Instant] values between systems instead of a [TimeZone] identifier.
 *
 * To highlight these risks, [TimeZone] is intentionally not [Serializable], and no built-in serializer is provided
 * for [TimeZone].
 * Whenever it is necessary to serialize a [TimeZone], use its [TimeZone.id] instead.
 *
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.usage
 */
@SubclassOptInRequired(ExperimentalForInheritanceTimeZoneApi::class)
public abstract class TimeZone {
    /**
     * Returns the identifier string of the time zone.
     *
     * This identifier can be used later for finding this time zone with [TimeZoneContext.get] function.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.id
     */
    public abstract val id: String

    /**
     * Finds the offset from UTC this time zone has at the specified [instant] of physical time.
     *
     * **Pitfall**: the offset returned from this function should typically not be used for datetime arithmetics
     * because the offset can change over time due to daylight-saving-time transitions and other reasons.
     * Use [TimeZone] directly with arithmetic operations instead.
     *
     * @see Instant.toLocalDateTime
     * @see TimeZone.offsetAt
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.offsetAt
     */
    public abstract fun offsetAt(instant: Instant): UtcOffset

    /**
     * Finds this time zone's offset from UTC *without accounting for daylight saving time* at the specified [instant].
     *
     * This is a function with a very narrow set of use cases, intended for interoperability with systems that require
     * using exactly the "standard offset".
     * To acquire the UTC offset that is actually in effect at a given [instant], use [offsetAt].
     *
     * In the vast majority of time zones, the UTC offset during the daylight saving time is numerically larger
     * than the standard offset.
     * However, there are also time zones where the daylight saving time offset is smaller than the standard offset.
     * This is known as the "negative DST".
     * For example, in Dublin, in 2026, the daylight saving time has the offset
     * `+00:00` and begins on October 25th, whereas the standard offset is `+01:00`
     * and stays in effect from March 29th to October 25th.
     * Some platforms don't support negative DST and instead swap the definitions of standard and daylight saving
     * times—meaning that in Dublin, in 2026, the daylight saving time is defined to have the offset of `+01:00`
     * and stay in effect during the summer.
     * Both implementations of [standardOffsetAt] are considered to be valid.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.standardOffsetAt
     * @throws UnsupportedOperationException if standard offset information is not available in this implementation.
     */
    public abstract fun standardOffsetAt(instant: Instant): UtcOffset

    /**
     * Returns the [offset information][LocalDateTimeOffsetInfo] corresponding to the given [dateTime] in this time zone.
     *
     * See the [LocalDateTimeOffsetInfo] documentation for a detailed description.
     *
     * See [LocalDateTime.toInstant] together with [TransitionHandler] for a more streamlined way
     * to handle a subset of this function's use cases.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.offsetInfoFor
     */
    public abstract fun offsetInfoFor(dateTime: LocalDateTime): LocalDateTimeOffsetInfo

    /**
     * Enumerates the [time transitions][LocalDateTimeOffsetInfo.Transition] taking place after the given [instant].
     *
     * This function returns a [Sequence] that yields the descriptions of moments when clocks are shifted
     * backward or forward, known as transitions.
     *
     * The [moment][LocalDateTimeOffsetInfo.Transition.transitionInstant] when each transition happened
     * is guaranteed to be strictly later than [instant].
     *
     * Transitions are yielded in their chronological order.
     *
     * **Note**: if the currently established rules of this [TimeZone] define yearly transitions
     * to and from daylight saving time, the rules may get extrapolated indefinitely into the future,
     * and the resulting sequence may contain hundreds of millions of elements.
     * Make sure to exit the iteration early at some point, to avoid processing irrelevant dates in the distant future.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.transitionsAfter
     */
    public abstract fun transitionsAfter(instant: Instant): Sequence<LocalDateTimeOffsetInfo.Transition>

    /**
     * Enumerates the [time transitions][LocalDateTimeOffsetInfo.Transition] taking place before or at
     * the given [instant].
     *
     * This function returns a [Sequence] that yields the descriptions of moments when clocks are shifted
     * backward or forward, known as transitions.
     *
     * The [moment][LocalDateTimeOffsetInfo.Transition.transitionInstant] when each transition happened
     * is guaranteed to be *not later than* [instant].
     *
     * Transitions are yielded in their reverse chronological order.
     *
     * The sequence will stop yielding new values after reaching the earliest transition
     * the time zone recognizes.
     *
     * **Note**: in cases where the timezone database is incomplete, a time zone may be represented by its rules
     * for yearly transitions with no specified validity period for said rules.
     * In that case, the rules may get extrapolated indefinitely into the past, and the resulting sequence may contain
     * hundreds of millions of elements even for a reasonably chosen starting [instant].
     * Make sure to exit the iteration early at some point, to avoid processing irrelevant dates in the distant past.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.transitionsBefore
     */
    public abstract fun transitionsBefore(instant: Instant): Sequence<LocalDateTimeOffsetInfo.Transition>

    /**
     * Returns the debug representation of a time zone.
     *
     * The debug representation contains enough information to uniquely identify a timezone in a running program.
     * Typically, that means including the timezone [id] and some reference to the [TimeZoneDatabase] that produced it.
     *
     * In `kotlinx-datetime` versions before 0.9.0, [toString] used to return exactly the [id] string.
     * Please replace your [toString] calls with [id] if your program relied on that.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.toStringSample
     */
    public abstract override fun toString(): String

    /**
     * Compares this time zone to the other one.
     *
     * Time zones are always equal if they have the same [id] and were obtained from the same
     * [timezone database][TimeZoneDatabase].
     * Time zones obtained from different timezone databases *may* be equal, too,
     * as long as they have the same [id] and behave identically
     * (that is, they always return equal results from [offsetAt], [offsetInfoFor], and other methods),
     * but it is not guaranteed.
     *
     * Time zones with different [id] values are never equal.
     * Note that sometimes, [id] values (and therefore, time zones) are not equal even if they behave identically.
     * For example, `Etc/UTC` and `UTC` are treated as different time zones, despite referring to the same set of rules.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.equalsSample
     */
    public abstract override fun equals(other: Any?): Boolean

    public abstract override fun hashCode(): Int

    public companion object {
        /**
         * Returns the time zone with the fixed UTC+0 offset.
         *
         * The [id] of this time zone is `"UTC"`.
         *
         * @sample kotlinx.datetime.test.samples.TimeZoneSamples.utc
         */
        public val UTC: FixedOffsetTimeZone = FixedOffsetTimeZone(UtcOffset.ZERO, "UTC")

        /**
         * Equivalent to [TimeZoneContext.System.currentTimeZone].
         */
        @Deprecated(
            "Use TimeZoneContext.System.currentTimeZone instead",
            ReplaceWith("TimeZoneContext.System.currentTimeZone()")
        )
        public fun currentSystemDefault(): TimeZone =
            TimeZoneContext.System.currentTimeZone()

        /**
         * Equivalent to [TimeZoneContext.System.get].
         */
        @Deprecated(
            "Use TimeZoneContext.System.get instead",
            ReplaceWith("TimeZoneContext.System.get(zoneId)")
        )
        public fun of(zoneId: String): TimeZone =
            TimeZoneContext.System.get(zoneId)

        /**
         * Equivalent to [TimeZoneContext.System.availableZoneIds].
         */
        @Deprecated(
            "Use TimeZoneContext.System.availableZoneIds instead",
            ReplaceWith("TimeZoneContext.System.availableZoneIds()")
        )
        public val availableZoneIds: Set<String> get() =
            TimeZoneContext.System.availableZoneIds()

        /** @suppress */
        @Deprecated(
            "Serializing TimeZone is discouraged, " +
                    "as deserialization can fail depending on the configuration. " +
                    "Please serialize the string id instead.",
            level = DeprecationLevel.WARNING,
        )
        @Suppress("DEPRECATION")
        public fun serializer(): kotlinx.serialization.KSerializer<TimeZone> =
            TimeZoneSerializer
    }

    /**
     * @suppress
     */
    @Deprecated(
        "Pass the time zone as a context parameter using the `context(timeZone) { }` syntax",
        level = DeprecationLevel.HIDDEN,
    )
    public fun Instant.toLocalDateTime(): LocalDateTime = toLocalDateTime(this@TimeZone)

    /**
     * Return the civil datetime value that this instant has in the time zone provided as an implicit receiver.
     *
     * Note that while this conversion is unambiguous, the inverse ([LocalDateTime.toInstant])
     * is not necessarily so.
     *
     * @see LocalDateTime.toInstant
     * @see Instant.offsetIn
     * @throws DateTimeArithmeticException if this value is too large to fit in [LocalDateTime].
     */
    @Suppress("DEPRECATION_ERROR")
    @Deprecated("kotlinx.datetime.Instant is superseded by kotlin.time.Instant",
        level = DeprecationLevel.WARNING,
        replaceWith = ReplaceWith("this.toStdlibInstant().toLocalDateTime()")
    )
    public fun kotlinx.datetime.Instant.toLocalDateTime(): LocalDateTime = toStdlibInstant().toLocalDateTime()

    /**
     * @suppress
     */
    @Suppress("DEPRECATION_ERROR")
    @Deprecated(
        "Explicitly pass a TransitionHandler to `toInstant` calls " +
                "and pass the time zone as a context parameter using the `context(timeZone) { }` syntax",
        level = DeprecationLevel.HIDDEN,
    )
    public fun LocalDateTime.toInstant(youShallNotPass: OverloadMarker = OverloadMarker.INSTANCE): Instant =
        toInstant(this@TimeZone, TransitionHandler.USE_OFFSET_BEFORE)
}


/**
 * A time zone that is known to always have the same offset from UTC.
 *
 * [TimeZoneContext.System.get] will return an instance of this class if the time zone rules are fixed.
 *
 * Time zones that are [FixedOffsetTimeZone] at some point in time can become non-fixed in the future due to
 * changes in legislation or other reasons.
 *
 * On the JVM, there are `FixedOffsetTimeZone.toJavaZoneOffset()` and
 * `java.time.ZoneOffset.toKotlinFixedOffsetTimeZone()`
 * extension functions to convert between `kotlinx.datetime` and `java.time` objects used for the same purpose.
 * Note also the functions available for [TimeZone] in general.
 *
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.FixedOffsetTimeZoneSamples.casting
 */
@OptIn(ExperimentalForInheritanceTimeZoneApi::class)
public class FixedOffsetTimeZone internal constructor(
    /**
     * The constant offset from UTC that this time zone has.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.FixedOffsetTimeZoneSamples.offset
     */
    public val offset: UtcOffset,
    override val id: String
): TimeZone() {
    /**
     * Constructs a time zone with the fixed [offset] from UTC.
     *
     * @sample kotlinx.datetime.test.samples.TimeZoneSamples.FixedOffsetTimeZoneSamples.constructorFunction
     */
    public constructor(offset: UtcOffset) : this(offset, offset.toString())

    @Deprecated("Use offset.totalSeconds", ReplaceWith("offset.totalSeconds"), level = DeprecationLevel.ERROR)
    public val totalSeconds: Int get() = offset.totalSeconds

    override fun offsetAt(instant: Instant): UtcOffset = offset

    override fun standardOffsetAt(instant: Instant): UtcOffset = offset

    override fun offsetInfoFor(dateTime: LocalDateTime): LocalDateTimeOffsetInfo =
        LocalDateTimeOffsetInfo.Regular(offset)

    override fun toString(): String = "$id[FixedOffsetTimeZone]"

    /**
     * Returns an empty sequence of [time transitions][LocalDateTimeOffsetInfo.Transition].
     */
    override fun transitionsAfter(instant: Instant): Sequence<LocalDateTimeOffsetInfo.Transition> = emptySequence()

    /**
     * Returns an empty sequence of [time transitions][LocalDateTimeOffsetInfo.Transition].
     */
    override fun transitionsBefore(instant: Instant): Sequence<LocalDateTimeOffsetInfo.Transition> = emptySequence()

    override fun equals(other: Any?): Boolean =
        this === other || other is FixedOffsetTimeZone && this.id == other.id

    override fun hashCode(): Int = id.hashCode()

    /** @suppress */
    public companion object {
        /** @suppress */
        @Deprecated(
            "Serializing FixedOffsetTimeZone is discouraged, " +
                    "as deserialization can fail or return a non-fixed-offset zone depending on the configuration. " +
                    "Please serialize the string id instead.",
            level = DeprecationLevel.WARNING,
        )
        @Suppress("DEPRECATION")
        public fun serializer(): kotlinx.serialization.KSerializer<FixedOffsetTimeZone> =
            FixedOffsetTimeZoneSerializer

        internal fun withSpecificName(offset: UtcOffset, id: String): FixedOffsetTimeZone =
            FixedOffsetTimeZone(offset, id)

        internal fun withSpecificPrefix(offset: UtcOffset, prefix: String): FixedOffsetTimeZone =
            when (offset.totalSeconds) {
                0 -> withSpecificName(offset, prefix)
                else -> withSpecificName(offset, "$prefix$offset")
            }
    }
}

@Deprecated("Use FixedOffsetTimeZone or UtcOffset instead", ReplaceWith("FixedOffsetTimeZone"), level = DeprecationLevel.ERROR)
public typealias ZoneOffset = FixedOffsetTimeZone

/**
 * Finds the offset from UTC the [time zone][timeZone] specified in the context parameter
 * has at the specified [instant][this] of physical time.
 *
 * Equivalent to the non-context-parameter-based function [TimeZone.offsetAt].
 *
 * **Pitfall**: the offset returned from this function should typically not be used for datetime arithmetics
 * because the offset can change over time due to daylight-saving-time transitions and other reasons.
 * Use [TimeZone] directly with arithmetic operations instead.
 *
 * @see Instant.toLocalDateTime
 * @see TimeZone.offsetAt
 * @see offsetIn
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.offsetWithContextParameter
 */
context(timeZone: TimeZone)
public fun Instant.offset(): UtcOffset = timeZone.offsetAt(this)

@Suppress("DEPRECATION_ERROR")
@Deprecated("kotlinx.datetime.Instant is superseded by kotlin.time.Instant",
    level = DeprecationLevel.ERROR,
    replaceWith = ReplaceWith("this.offsetAt(instant.toStdlibInstant())")
)
public fun TimeZone.offsetAt(instant: kotlinx.datetime.Instant): UtcOffset =
    offsetAt(instant.toStdlibInstant())

/**
 * Returns a civil datetime value that this instant has in the specified [timeZone].
 *
 * Note that while this conversion is unambiguous, the inverse ([LocalDateTime.toInstant])
 * is not necessarily so.
 *
 * @see LocalDateTime.toInstant
 * @see Instant.offsetIn
 * @throws DateTimeArithmeticException if this value is too large to fit in [LocalDateTime].
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.instantToLocalDateTime
 */
public fun Instant.toLocalDateTime(timeZone: TimeZone): LocalDateTime = try {
    toLocalDateTime(offsetIn(timeZone))
} catch (e: IllegalArgumentException) {
    throw DateTimeArithmeticException("Instant $this is not representable as LocalDateTime.", e)
}

/**
 * Return the civil datetime value that this instant has in the time zone provided as the context parameter [timeZone].
 *
 * Note that while this conversion is unambiguous, the inverse ([LocalDateTime.toInstant])
 * is not necessarily so.
 *
 * @see LocalDateTime.toInstant
 * @see Instant.offsetIn
 * @throws DateTimeArithmeticException if this value is too large to fit in [LocalDateTime].
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.toLocalDateTimeWithContextParameter
 */
context(timeZone: TimeZone)
public fun Instant.toLocalDateTime(): LocalDateTime = toLocalDateTime(timeZone)

@Suppress("DEPRECATION_ERROR")
@Deprecated("kotlinx.datetime.Instant is superseded by kotlin.time.Instant",
    level = DeprecationLevel.WARNING,
    replaceWith = ReplaceWith("this.toStdlibInstant().toLocalDateTime(timeZone)")
)
public fun kotlinx.datetime.Instant.toLocalDateTime(timeZone: TimeZone): LocalDateTime =
    toStdlibInstant().toLocalDateTime(timeZone)

/**
 * Returns a civil datetime value that this instant has in the specified [UTC offset][offset].
 *
 * **Pitfall**: it is typically more robust to use [TimeZone] directly because the offset can change over time due to
 * daylight-saving-time transitions and other reasons, so [this] instant may actually correspond to a different offset
 * in the implied time zone.
 *
 * @see LocalDateTime.toInstant
 * @see Instant.offsetIn
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.instantToLocalDateTimeInOffset
 */
internal expect fun Instant.toLocalDateTime(offset: UtcOffset): LocalDateTime

@Suppress("DEPRECATION_ERROR")
@Deprecated("kotlinx.datetime.Instant is superseded by kotlin.time.Instant",
    level = DeprecationLevel.WARNING,
    replaceWith = ReplaceWith("this.toStdlibInstant().toLocalDateTime(offset)")
)
public fun kotlinx.datetime.Instant.toLocalDateTime(offset: UtcOffset): LocalDateTime =
    toStdlibInstant().toLocalDateTime(offset)

/**
 * Finds the offset from UTC the specified [timeZone] has at this instant of physical time.
 *
 * **Pitfall**: the offset returned from this function should typically not be used for datetime arithmetics
 * because the offset can change over time due to daylight-saving-time transitions and other reasons.
 * Use [TimeZone] directly with arithmetic operations instead.
 *
 * @see Instant.toLocalDateTime
 * @see TimeZone.offsetAt
 * @see offset
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.offsetIn
 */
public fun Instant.offsetIn(timeZone: TimeZone): UtcOffset =
    timeZone.offsetAt(this)

@Suppress("DEPRECATION_ERROR")
@Deprecated("kotlinx.datetime.Instant is superseded by kotlin.time.Instant",
    level = DeprecationLevel.WARNING,
    replaceWith = ReplaceWith("this.toStdlibInstant().offsetIn(timeZone)")
)
public fun kotlinx.datetime.Instant.offsetIn(timeZone: TimeZone): UtcOffset =
    timeZone.offsetAt(toStdlibInstant())

/**
 * Returns an instant that corresponds to this civil datetime value in the specified [timeZone].
 *
 * Note that the conversion is not always well-defined. There can be the following possible situations:
 * - Only one instant has this datetime value in the [timeZone].
 *   In this case, the conversion is unambiguous.
 * - No instant has this datetime value in the [timeZone].
 *   Such a situation appears when the time zone experiences a transition from a lesser to a greater offset.
 *   In this case, the conversion is performed with the lesser (earlier) offset, as if the time gap didn't occur yet.
 * - Two possible instants can have these datetime components in the [timeZone].
 *   In this case, the earlier instant is returned.
 *
 * @see Instant.toLocalDateTime
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.localDateTimeToInstantInZone
 */
@Suppress("DEPRECATION_ERROR")
@Deprecated(
    "Explicitly pass a TransitionHandler to `toInstant` calls",
    replaceWith = ReplaceWith("this.toInstant(timeZone, TransitionHandler.USE_OFFSET_BEFORE)"),
    level = DeprecationLevel.WARNING,
)
public expect fun LocalDateTime.toInstant(timeZone: TimeZone, youShallNotPass: OverloadMarker = OverloadMarker.INSTANCE): Instant

/**
 * Returns an instant that corresponds to this civil datetime value in the time zone provided as the context parameter.
 *
 * For example, in `Europe/Berlin`,
 * `2026-05-27T03:21` corresponds to the [Instant] with the Unix epoch second value of `1779844860`,
 * with the UTC offset `+02:00`.
 * This function can be used to obtain that [Instant].
 *
 * Because of the changes to the UTC offset over time in a given [TimeZone]
 * (for example, when clocks are moved to account for daylight saving time),
 * the conversion from [LocalDateTime] to [Instant] is not well-defined.
 * [onTransition] is invoked in that case.
 *
 * [utcOffset] may additionally be passed to validate the full [TimeZone]/[LocalDateTime]/[UtcOffset] triple
 * or to help handle scenarios where the conversion from [LocalDateTime] to [Instant] is not well-defined.
 * An [IllegalArgumentException] will be thrown if the [utcOffset] is provided but does not match
 * the expected UTC offset values for that [LocalDateTime].
 *
 * ### Behavior specifics
 *
 * - If only a single [Instant] has this [LocalDateTime] value in the time zone provided as the [timeZone]
 *   context parameter, the conversion is unambiguous.
 *   An [IllegalArgumentException] is thrown if [utcOffset] is not `null` and isn't equal to
 *   [TimeZone.offsetAt] for the resulting value.
 * - If a transition corresponds to this [LocalDateTime] in the time zone provided as the [timeZone] context parameter,
 *   meaning either a [gap][LocalDateTimeOffsetInfo.Gap] or an [overlap][LocalDateTimeOffsetInfo.Overlap]
 *   has occurred, [onTransition] is invoked.
 *   [utcOffset] is passed to [TransitionHandler.resolveDateTime] as the `preferredOffset`.
 *   A non-`null` [utcOffset] must be equal to [LocalDateTimeOffsetInfo.Transition.offsetBefore]
 *   or [LocalDateTimeOffsetInfo.Transition.offsetAfter], or an [IllegalArgumentException] will be thrown.
 *   Exceptions thrown from [onTransition] are rethrown untouched.
 *
 * @see Instant.toLocalDateTime
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.toInstantWithContextParameter
 */
// Added after 0.8.0
context(timeZone: TimeZone)
public fun LocalDateTime.toInstant(
    onTransition: TransitionHandler, utcOffset: UtcOffset? = null
): Instant = toInstant(timeZone, onTransition, utcOffset)

/** @suppress */
// Added immediately deprecated in 0.9.0 as a migration helper for `class TimeZone { fun LocalDateTime.toInstant() }`
@Deprecated(
    "Explicitly pass a TransitionHandler to `toInstant` calls",
    replaceWith = ReplaceWith("this.toInstant(TransitionHandler.USE_OFFSET_BEFORE)"),
    level = DeprecationLevel.WARNING,
)
@Suppress("INVISIBLE_REFERENCE")
@kotlin.internal.LowPriorityInOverloadResolution
context(timeZone: TimeZone)
public fun LocalDateTime.toInstant(): Instant = toInstant(timeZone, TransitionHandler.USE_OFFSET_BEFORE)

/**
 * Returns an instant that corresponds to this civil datetime value in the specified [timeZone].
 *
 * For example, in `Europe/Berlin`,
 * `2026-05-27T03:21` corresponds to the [Instant] with the Unix epoch second value of `1779844860`,
 * with the UTC offset `+02:00`.
 * This function can be used to obtain that [Instant].
 *
 * Because of the changes to the UTC offset over time in a given [TimeZone]
 * (for example, when clocks are moved to account for daylight saving time),
 * the conversion from [LocalDateTime] to [Instant] is not well-defined.
 * [onTransition] is invoked in that case.
 *
 * [utcOffset] may additionally be passed to validate the full [TimeZone]/[LocalDateTime]/[UtcOffset] triple
 * or to help handle scenarios where the conversion from [LocalDateTime] to [Instant] is not well-defined.
 * An [IllegalArgumentException] will be thrown if the [utcOffset] is provided but does not match
 * the expected UTC offset values for that [LocalDateTime].
 *
 * ### Behavior specifics
 *
 * - If only a single [Instant] has this [LocalDateTime] value in the given [timeZone],
 *   the conversion is unambiguous.
 *   An [IllegalArgumentException] is thrown if [utcOffset] is not `null` and isn't equal to
 *   [TimeZone.offsetAt] for the resulting value.
 * - If a transition corresponds to this [LocalDateTime] in the given [timeZone],
 *   meaning either a [gap][LocalDateTimeOffsetInfo.Gap] or an [overlap][LocalDateTimeOffsetInfo.Overlap]
 *   has occurred, [onTransition] is invoked.
 *   [utcOffset] is passed to [TransitionHandler.resolveDateTime] as the `preferredOffset`.
 *   A non-`null` [utcOffset] must be equal to [LocalDateTimeOffsetInfo.Transition.offsetBefore]
 *   or [LocalDateTimeOffsetInfo.Transition.offsetAfter], or an [IllegalArgumentException] will be thrown.
 *   Exceptions thrown from [onTransition] are rethrown untouched.
 *
 * @see Instant.toLocalDateTime
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.localDateTimeToInstantInZone
 */
public fun LocalDateTime.toInstant(
    timeZone: TimeZone, onTransition: TransitionHandler, utcOffset: UtcOffset? = null
): Instant = when (val offsetInfo = timeZone.offsetInfoFor(this)) {
    is LocalDateTimeOffsetInfo.Regular -> {
        require(utcOffset == null || utcOffset == offsetInfo.offset) {
            "The supplied UTC offset $utcOffset did not match the actual UTC offset ${offsetInfo.offset} " +
                "at $this in the time zone $timeZone"
        }
        toInstant(offsetInfo.offset)
    }
    is LocalDateTimeOffsetInfo.Transition -> {
        require(utcOffset == null || utcOffset == offsetInfo.offsetBefore || utcOffset == offsetInfo.offsetAfter) {
            "The supplied UTC offset $utcOffset did not match any of the offset " +
                "surrounding the transition $offsetInfo at $this in the time zone $timeZone"
        }
        @OptIn(ExperimentalTransitionHandlerApi::class)
        onTransition.resolveDateTime(
            dateTime = this,
            transition = offsetInfo,
            preferredOffset = utcOffset,
        )
    }
}

/**
 * Returns an instant that corresponds to this civil datetime value in the specified fixed-offset [timeZone].
 *
 * For example, in `Etc/UTC+02`,
 * `2026-05-27T03:21` corresponds to the [Instant] with the Unix epoch second value of `1779844860`.
 * This function can be used to obtain that [Instant].
 *
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.localDateTimeToInstantInFixedOffsetZone
 */
public fun LocalDateTime.toInstant(timeZone: FixedOffsetTimeZone): Instant = toInstant(timeZone.offset)

/**
 * Returns an instant that corresponds to this civil datetime value in the specified fixed-offset [timeZone].
 *
 * For example, in `Etc/UTC+02`,
 * `2026-05-27T03:21` corresponds to the [Instant] with the Unix epoch second value of `1779844860`.
 * This function can be used to obtain that [Instant].
 *
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.localDateTimeToInstantInFixedOffsetZoneWithContextParameter
 */
context(timeZone: FixedOffsetTimeZone)
public fun LocalDateTime.toInstant(): Instant = toInstant(timeZone.offset)

/**
 * Returns the [offset information][LocalDateTimeOffsetInfo] corresponding to the given [dateTime][this] in
 * the [time zone][timeZone] specified in the context parameter.
 *
 * Equivalent to the non-context-parameter-based function [TimeZone.offsetInfoFor].
 *
 * See the [LocalDateTimeOffsetInfo] documentation for a detailed description.
 *
 * See [LocalDateTime.toInstant] together with [TransitionHandler] for a more streamlined way
 * to handle a subset of this function's use cases.
 *
 * @see TimeZone.offsetInfoFor
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.offsetInfoWithContextParameter
 */
context(timeZone: TimeZone)
public fun LocalDateTime.offsetInfo(): LocalDateTimeOffsetInfo =
    timeZone.offsetInfoFor(this)

@PublishedApi
@Suppress("INVISIBLE_REFERENCE", "DEPRECATION_ERROR")
@kotlin.internal.LowPriorityInOverloadResolution
@Deprecated("binary compatibility", level = DeprecationLevel.HIDDEN)
internal fun LocalDateTime.toInstant(offset: UtcOffset, youShallNotPass: OverloadMarker = OverloadMarker.INSTANCE): Instant =
    toInstant(offset)

/**
 * Returns an instant that corresponds to this civil datetime value that happens at the specified [UTC offset][offset].
 *
 * @see Instant.toLocalDateTime
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.localDateTimeToInstantInOffset
 */
public expect fun LocalDateTime.toInstant(offset: UtcOffset): Instant

/**
 * Returns an instant that corresponds to the start of this date in the specified [timeZone].
 *
 * Note that it's not equivalent to `atTime(0, 0).toInstant(timeZone)`
 * because a day does not always start at a fixed time 00:00:00.
 * For example, if, due to daylight saving time, clocks were shifted from 23:30
 * of one day directly to 00:30 of the next day, skipping the midnight, then
 * `atStartOfDayIn` would return the `Instant` corresponding to 00:30, whereas
 * `atTime(0, 0).toInstant(timeZone)` would return the `Instant` corresponding
 * to 01:00.
 *
 * @see atStartOfDay
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.atStartOfDayIn
 */
public fun LocalDate.atStartOfDayIn(timeZone: TimeZone): Instant {
    val ldt = atTime(LocalTime.MIN)
    return localDateTimeToInstantLenient(
        ldt, timeZone.offsetInfoFor(ldt), TransitionHandler.FIND_EARLIEST_VALID_TIME, preferred = null
    )
}

/**
 * Returns an instant that corresponds to the start of this date in the [timeZone] specified in the context parameter.
 *
 * Equivalent to the non-context-parameter-based function [LocalDate.atStartOfDayIn].
 *
 * Note that it's not equivalent to `atTime(0, 0).toInstant(timeZone)`
 * because a day does not always start at a fixed time 00:00:00.
 * For example, if, due to daylight saving time, clocks were shifted from 23:30
 * of one day directly to 00:30 of the next day, skipping the midnight, then
 * `atStartOfDayIn` would return the `Instant` corresponding to 00:30, whereas
 * `atTime(0, 0).toInstant(timeZone)` would return the `Instant` corresponding
 * to 01:00.
 *
 * @see atStartOfDayIn
 * @sample kotlinx.datetime.test.samples.TimeZoneSamples.atStartOfDayWithContextParameter
 */
context(timeZone: TimeZone)
public fun LocalDate.atStartOfDay(): Instant = atStartOfDayIn(timeZone)

@PublishedApi
@Suppress("INVISIBLE_REFERENCE", "DEPRECATION_ERROR")
@kotlin.internal.LowPriorityInOverloadResolution
internal fun LocalDate.atStartOfDayIn(timeZone: TimeZone, youShallNotPass: OverloadMarker = OverloadMarker.INSTANCE): Instant =
    atStartOfDayIn(timeZone)

// Convert dateTime to Instant in the given timeZone, use `preferred` on overlaps only, but it's okay for it to be invalid
internal fun localDateTimeToInstantLenient(
    dateTime: LocalDateTime, timeZone: TimeZone, handler: TransitionHandler, preferred: UtcOffset? = null
): Instant = localDateTimeToInstantLenient(dateTime, timeZone.offsetInfoFor(dateTime), handler, preferred)

internal fun localDateTimeToInstantLenient(
    dateTime: LocalDateTime,
    offsetInfo: LocalDateTimeOffsetInfo,
    handler: TransitionHandler,
    preferred: UtcOffset? = null
): Instant = when (offsetInfo) {
    is LocalDateTimeOffsetInfo.Regular -> dateTime.toInstant(offsetInfo.offset)
    is LocalDateTimeOffsetInfo.Transition -> {
        val actualPreferred = if (preferred == offsetInfo.offsetBefore || preferred == offsetInfo.offsetAfter) {
            preferred
        } else {
            null
        }
        @OptIn(ExperimentalTransitionHandlerApi::class)
        handler.resolveDateTime(dateTime, offsetInfo, actualPreferred)
    }
}
