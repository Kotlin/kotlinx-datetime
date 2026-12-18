/*
 * Copyright 2019-2025 JetBrains s.r.o. and contributors.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

package kotlinx.datetime.zoneinfo

import kotlinx.datetime.*
import kotlinx.datetime.internal.*

/**
 * A synonym for [BundledTimeZoneContext].
 */
public val TimeZoneContext.Companion.Bundled: BundledTimeZoneContext
    get() = BundledTimeZoneContext

/**
 * A [TimeZoneContext] that uses the timezone database from the `kotlinx-datetime-zoneinfo` artifact.
 *
 * This [TimeZoneContext] is a drop-in replacement for [TimeZoneContext.System] for cases where
 * the system timezone database is likely outdated.
 */
@OptIn(ExperimentalForInheritanceTimeZoneApi::class)
public object BundledTimeZoneContext : TimeZoneContext {
    /**
     * Returns the time zone identified by the provided [id].
     *
     * The supported variants of time zone identifiers:
     * - `Z`, `UTC`, `UT` or `GMT` —
     *   identifies the fixed-offset time zone [TimeZone.UTC],
     * - a string starting with `+`, `-`, `UTC+`, `UTC-`, `UT+`, `UT-`, `GMT+`, `GMT-` —
     *   identifies the time zone with the fixed offset specified after `+` or `-`,
     * - all other strings are treated as region-based zone identifiers.
     *   In the IANA Time Zone Database (TZDB) which is used
     *   as the source of time zones,
     *   these ids are usually in the form `area/city`, for example,
     *   `Europe/Berlin` or `America/Los_Angeles`.
     *
     * It is guaranteed that passing any value from [availableZoneIds]
     * to this function will return a valid time zone.
     *
     * The [standard offsets][TimeZone.standardOffsetAt] of the returned time zones are guaranteed to be defined,
     * and negative DST is supported.
     *
     * @throws IllegalTimeZoneException if [id] has an invalid format or a time zone
     * with the identifier [id] is not found.
     * @see getOrNull for a function that returns `null` if a time zone is not available.
     */
    override fun get(id: String): TimeZone = impl.get(id)

    /**
     * Returns the time zone identified by the provided [id], or `null` if it's not found.
     *
     * This is optimized shorthand for `try { get(id) } catch (_: IllegalTimeZoneException) { null }`.
     * Please see the documentation for [get].
     *
     * It is guaranteed that this function never throws an exception for [BundledTimeZoneContext].
     */
    override fun getOrNull(id: String): TimeZone? = impl.getOrNull(id)

    /**
     * Returns the set of identifiers of the time zones whose data is bundled in this timezone database.
     *
     * Most of the fixed-offset time zones recognized by [get] and [getOrNull] are not included in this set.
     */
    override fun availableZoneIds(): Set<String> = impl.availableZoneIds()

    /**
     * Equivalent to [TimeZoneContext.System.currentTimeZoneId].
     */
    override fun currentTimeZoneId(): String = TimeZoneContext.System.currentTimeZoneId()

    /**
     * Get the current system time zone.
     *
     * Equivalent to `get(currentTimeZoneId())`.
     *
     * @throws IllegalTimeZoneException if the identifier returned by [currentTimeZoneId]
     * is not recognized by this database.
     */
    override fun currentTimeZone(): TimeZone {
        val id = currentTimeZoneId()
        return getOrNull(id) ?: throw IllegalTimeZoneException(
            "Zone ID '$id', which is the current system timezone, " +
                    "was not recognized by the bundled timezone database (version $timeZoneDatabaseVersion)."
        )
    }

    /** @suppress */
    override fun toString(): String = "TimeZoneContext.Bundled"
}

@Suppress("INVISIBLE_REFERENCE")
private val impl: TimeZoneDatabase = TimeZoneDatabaseWrapperWithFixedOffsetTimeZones(RawBundledTimeZoneDatabase)

@Suppress("INVISIBLE_REFERENCE")
@OptIn(ExperimentalForInheritanceTimeZoneApi::class)
internal object RawBundledTimeZoneDatabase: TimeZoneDatabase {
    override fun get(id: String): TimeZone = getOrNull(id)
        ?: throw IllegalTimeZoneException(
            "Zone ID '$id' was not recognized by the bundled timezone database (version $timeZoneDatabaseVersion)."
        )

    override fun getOrNull(id: String): TimeZone? {
        val data = zoneDataByNameOrNull(id) ?: return null
        return RuleBasedTimeZone(readTzFileToRules(data), id, this)
    }

    override fun availableZoneIds(): Set<String> = timeZones

    override fun toString(): String = "TimeZoneContext.Bundled"
}

internal expect fun zoneDataByNameOrNull(name: String): ByteArray?

internal expect val timeZones: Set<String>

internal val timeZoneDatabaseVersion: String = kotlinx.datetime.timezones.tzData.timeZoneDatabaseVersion
