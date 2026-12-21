/*
 * Copyright 2019-2020 JetBrains s.r.o.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

@file:JvmMultifileClass
@file:JvmName("TimeZoneKt")

package kotlinx.datetime

import kotlinx.datetime.internal.SuppressAnimalSniffer
import java.time.DateTimeException
import java.time.ZoneId
import java.time.zone.ZoneRulesProvider
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant

// compatibility with 0.8.0
@PublishedApi
@Suppress("EXTENSION_SHADOWED_BY_MEMBER")
internal fun TimeZone.offsetAt(instant: Instant): UtcOffset = offsetAt(instant)

internal actual fun Instant.toLocalDateTime(offset: UtcOffset): LocalDateTime = try {
    LocalDateTime(java.time.LocalDateTime.ofEpochSecond(epochSeconds, nanosecondsOfSecond, offset.zoneOffset))
} catch (e: DateTimeException) {
    throw DateTimeArithmeticException(e)
}

@Suppress("DEPRECATION_ERROR")
@Deprecated(
    "Explicitly pass a TransitionHandler to `toInstant` calls",
    replaceWith = ReplaceWith("this.toInstant(timeZone, TransitionHandler.USE_OFFSET_BEFORE)")
)
public actual fun LocalDateTime.toInstant(timeZone: TimeZone, youShallNotPass: OverloadMarker): Instant =
    toInstant(timeZone, TransitionHandler.USE_OFFSET_BEFORE)

public actual fun LocalDateTime.toInstant(offset: UtcOffset): Instant =
    Instant.fromEpochSeconds(this.value.toEpochSecond(offset.zoneOffset), this.nanosecond)

@OptIn(ExperimentalForInheritanceTimeZoneApi::class)
internal class JvmTimeZone(@JvmField val actualZoneId: ZoneId) : TimeZone() {
    override val id: String
        get() = actualZoneId.id

    override fun standardOffsetAt(instant: Instant): UtcOffset =
        actualZoneId.rules.getStandardOffset(instant.toJavaInstant()).let(::UtcOffset)

    override fun offsetAt(instant: Instant): UtcOffset =
        actualZoneId.rules.getOffset(instant.toJavaInstant()).let(::UtcOffset)

    override fun offsetInfoFor(dateTime: LocalDateTime): LocalDateTimeOffsetInfo {
        val rules = actualZoneId.rules
        val validOffsets = rules.getValidOffsets(dateTime.value)
        validOffsets.singleOrNull()?.let { offset ->
            // fast path for the common case of only a single offset: we're making only one call to the Java API
            return LocalDateTimeOffsetInfo.Regular(UtcOffset(offset))
        }
        val transition = rules.getTransition(dateTime.value)
        check(transition != null) { "Inconsistent reading: no transition at $dateTime, offsets: $validOffsets" }
        return LocalDateTimeOffsetInfo.Transition(
            transition.instant.toKotlinInstant(),
            transition.offsetBefore.let(::UtcOffset),
            transition.offsetAfter.let(::UtcOffset),
        )
    }

    override fun transitionsAfter(instant: Instant) = sequence {
        var current = instant.toJavaInstant().also {
            // old JDKs can't process instants larger than the max LocalDateTime
            if (it > maxSafeInstantForTransitionProcessing) return@sequence
        }
        val rules = actualZoneId.rules
        while (true) {
            val transition = rules.nextTransition(current) ?: break
            yield(LocalDateTimeOffsetInfo.Transition(
                transition.instant.toKotlinInstant(),
                transition.offsetBefore.toKotlinUtcOffset(),
                transition.offsetAfter.toKotlinUtcOffset(),
            ))
            current = transition.instant
        }
    }

    override fun transitionsBefore(instant: Instant) = sequence {
        var current = minOf( // old JDKs can't process instants larger than the max LocalDateTime
            instant.toJavaInstant(), maxSafeInstantForTransitionProcessing
        ).plusNanos(1) // `previousTransition` skips the transition exactly at `current`
        val rules = actualZoneId.rules
        while (true) {
            val transition = rules.previousTransition(current) ?: break
            yield(LocalDateTimeOffsetInfo.Transition(
                transition.instant.toKotlinInstant(),
                transition.offsetBefore.toKotlinUtcOffset(),
                transition.offsetAfter.toKotlinUtcOffset(),
            ))
            current = transition.instant
        }
    }

    override fun equals(other: Any?): Boolean =
        other is JvmTimeZone && actualZoneId == other.actualZoneId

    override fun hashCode(): Int = actualZoneId.hashCode()

    override fun toString(): String =
        "$actualZoneId[JVM, version ${zoneVersionProvider.zoneRulesVersion(actualZoneId)}]"
}

private val maxSafeInstantForTransitionProcessing: java.time.Instant by lazy {
    java.time.LocalDateTime.MAX.toInstant(java.time.ZoneOffset.UTC)
        .minus(19, java.time.temporal.ChronoUnit.HOURS) // 18 hours is the max UTC offset, + one hour of leeway
}

private val zoneVersionProvider: ZoneVersionProvider by lazy {
    try {
        // On Android, ZoneRulesProvider.getVersions is a hidden API.
        // We could call it, fail, and then go to a fallback branch,
        // but that would add an error to app's logs, so let's try to be more gentle here.
        val hasGetVersions = Class.forName("java.time.zone.ZoneRulesProvider")
            .declaredMethods.any { it.name == "getVersions" }
        if (hasGetVersions) {
            ZoneVersionProvider.ZoneRulesBasedProvider
        } else {
            // If we reached this point, ZoneRulesProvider exists, but has no getVersions.
            // No way that happened on JVM, so we're almost certainly on Android.
            // Let's try one more time to get a reliable source of zone version.
            androidIcuTZDataVersionOrNull()?.let {
                ZoneVersionProvider.FixedVersionProvider(it)
            } ?: ZoneVersionProvider.FallbackProvider
        }
    } catch (_: Throwable) {
        ZoneVersionProvider.FallbackProvider
    }
}

private fun androidIcuTZDataVersionOrNull(): String? {
    return try {
        // android.icu.util.TimeZone getTZDataVersion
        // The returned value does not change after the first call, so it's safe to cache it.
        Class.forName("android.icu.util.TimeZone")
            .getDeclaredMethod("getTZDataVersion")
            .invoke(null)?.toString()
    } catch (_: Throwable) {
        null
    }
}

private sealed interface ZoneVersionProvider {
    fun zoneRulesVersion(zoneId: ZoneId): String

    object ZoneRulesBasedProvider : ZoneVersionProvider {
        @SuppressAnimalSniffer
        override fun zoneRulesVersion(zoneId: ZoneId): String =
            ZoneRulesProvider.getVersions(zoneId.id).keys.lastOrNull() ?: "unknown"
    }

    class FixedVersionProvider(val version: String) : ZoneVersionProvider {
        override fun zoneRulesVersion(zoneId: ZoneId): String = version
    }

    object FallbackProvider : ZoneVersionProvider {
        override fun zoneRulesVersion(zoneId: ZoneId): String = "unavailable"
    }
}
