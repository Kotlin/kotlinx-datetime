/*
 * Copyright 2019-2026 JetBrains s.r.o. and contributors.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

package kotlinx.datetime.internal

import kotlinx.datetime.*
import kotlin.time.Instant

@OptIn(ExperimentalForInheritanceTimeZoneApi::class)
internal class RuleBasedTimeZone(val rules: TimeZoneRules, override val id: String, val origin: Any) : TimeZone() {
    override fun offsetAt(instant: Instant): UtcOffset = rules.infoAtInstant(instant)

    override fun standardOffsetAt(instant: Instant): UtcOffset = rules.standardOffsetInfoAtInstant(instant)

    override fun offsetInfoFor(dateTime: LocalDateTime): LocalDateTimeOffsetInfo =
        rules.infoAtDatetime(dateTime)

    override fun transitionsAfter(instant: Instant) = rules.transitionsAfter(instant)

    override fun transitionsBefore(instant: Instant) = rules.transitionsBefore(instant)

    override fun equals(other: Any?): Boolean =
        other is RuleBasedTimeZone && id == other.id && origin == other.origin

    override fun hashCode(): Int = id.hashCode()

    override fun toString(): String = "$id[$origin]"
}
