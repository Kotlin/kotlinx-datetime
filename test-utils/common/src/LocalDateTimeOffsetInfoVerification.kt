package kotlinx.datetime.testing

import kotlinx.datetime.*
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.test.*
import kotlinx.datetime.LocalDateTimeOffsetInfo.*
import kotlinx.datetime.LocalDateTimeOffsetInfo.Companion.Transition
import kotlin.time.Instant

class TimeZoneObservableBehavior(
    val infoStartsAtFirstTransition: Boolean,
    val infoEndsAtLastTransition: Boolean,
    val types: List<Type>,
    /** Must be sorted by the Instant value */
    val transitions: List<Transition<Int /* index in `types` */>>
) {
    data class Type(val offset: UtcOffset, val standardOffset: UtcOffset)
    data class Transition<T>(val transitionInstant: Instant, val before: T, val after: T)

    fun limit(transitionRange: ClosedRange<Instant>): TimeZoneObservableBehavior {
        val cutBelow = transitions.first().transitionInstant < transitionRange.start
        val cutAbove = transitions.last().transitionInstant > transitionRange.endInclusive
        return if (!cutAbove && !cutBelow) {
            this
        } else {
            TimeZoneObservableBehavior(
                infoStartsAtFirstTransition = infoStartsAtFirstTransition && !cutBelow,
                infoEndsAtLastTransition = infoEndsAtLastTransition && !cutAbove,
                types = types, // don't bother filtering out types that we no longer need
                transitions = transitions
                    .dropWhile { it.transitionInstant < transitionRange.start }
                    .takeWhile { it.transitionInstant <= transitionRange.endInclusive },
            )
        }
    }
}

val europeBerlinBehavior by lazy {
    TimeZoneObservableBehavior(
        infoStartsAtFirstTransition = false,
        infoEndsAtLastTransition = false,
        types = listOf(
            TimeZoneObservableBehavior.Type(UtcOffset(1), standardOffset = UtcOffset(1)),
            TimeZoneObservableBehavior.Type(UtcOffset(2), standardOffset = UtcOffset(1)),
        ),
        transitions = listOf(
            TimeZoneObservableBehavior.Transition(Instant.parse("2018-03-25T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2018-10-28T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2019-03-31T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2019-10-27T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2020-03-29T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2020-10-25T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2021-03-28T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2021-10-31T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2022-03-27T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2022-10-30T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2023-03-26T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2023-10-29T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2024-03-31T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2024-10-27T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2025-03-30T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2025-10-26T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2026-03-29T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2026-10-25T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2027-03-28T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2027-10-31T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2028-03-26T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2028-10-29T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2029-03-25T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2029-10-28T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2030-03-31T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2030-10-27T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2031-03-30T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2031-10-26T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2032-03-28T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2032-10-31T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2033-03-27T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2033-10-30T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2034-03-26T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2034-10-29T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2035-03-25T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2035-10-28T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2036-03-30T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2036-10-26T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2037-03-29T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2037-10-25T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2038-03-28T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2038-10-31T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2039-03-27T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2039-10-30T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2040-03-25T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2040-10-28T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2041-03-31T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2041-10-27T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2042-03-30T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2042-10-26T01:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2043-03-29T01:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2043-10-25T01:00:00Z"), 1, 0),
        )
    )
}

val americaNewYorkBehavior by lazy {
    TimeZoneObservableBehavior(
        infoStartsAtFirstTransition = false,
        infoEndsAtLastTransition = false,
        types = listOf(
            TimeZoneObservableBehavior.Type(UtcOffset(-5), standardOffset = UtcOffset(-5)),
            TimeZoneObservableBehavior.Type(UtcOffset(-4), standardOffset = UtcOffset(-5))
        ),
        transitions = listOf(
            TimeZoneObservableBehavior.Transition(Instant.parse("2017-03-12T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2017-11-05T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2018-03-11T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2018-11-04T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2019-03-10T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2019-11-03T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2020-03-08T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2020-11-01T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2021-03-14T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2021-11-07T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2022-03-13T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2022-11-06T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2023-03-12T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2023-11-05T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2024-03-10T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2024-11-03T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2025-03-09T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2025-11-02T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2026-03-08T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2026-11-01T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2027-03-14T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2027-11-07T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2028-03-12T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2028-11-05T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2029-03-11T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2029-11-04T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2030-03-10T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2030-11-03T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2031-03-09T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2031-11-02T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2032-03-14T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2032-11-07T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2033-03-13T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2033-11-06T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2034-03-12T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2034-11-05T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2035-03-11T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2035-11-04T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2036-03-09T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2036-11-02T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2037-03-08T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2037-11-01T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2038-03-14T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2038-11-07T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2039-03-13T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2039-11-06T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2040-03-11T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2040-11-04T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2041-03-10T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2041-11-03T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2042-03-09T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2042-11-02T06:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2043-03-08T07:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2043-11-01T06:00:00Z"), 1, 0),
        )
    )
}

val australiaSydneyBehavior by lazy {
    TimeZoneObservableBehavior(
        infoStartsAtFirstTransition = false,
        infoEndsAtLastTransition = false,
        types = listOf(
            TimeZoneObservableBehavior.Type(UtcOffset(10), standardOffset = UtcOffset(10)),
            TimeZoneObservableBehavior.Type(UtcOffset(11), standardOffset = UtcOffset(10))
        ),
        transitions = listOf(
            TimeZoneObservableBehavior.Transition(Instant.parse("2017-04-01T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2017-09-30T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2018-03-31T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2018-10-06T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2019-04-06T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2019-10-05T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2020-04-04T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2020-10-03T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2021-04-03T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2021-10-02T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2022-04-02T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2022-10-01T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2023-04-01T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2023-09-30T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2024-04-06T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2024-10-05T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2025-04-05T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2025-10-04T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2026-04-04T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2026-10-03T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2027-04-03T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2027-10-02T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2028-04-01T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2028-09-30T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2029-03-31T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2029-10-06T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2030-04-06T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2030-10-05T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2031-04-05T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2031-10-04T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2032-04-03T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2032-10-02T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2033-04-02T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2033-10-01T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2034-04-01T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2034-09-30T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2035-03-31T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2035-10-06T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2036-04-05T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2036-10-04T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2037-04-04T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2037-10-03T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2038-04-03T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2038-10-02T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2039-04-02T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2039-10-01T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2040-03-31T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2040-10-06T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2041-04-06T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2041-10-05T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2042-04-05T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2042-10-04T16:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2043-04-04T16:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2043-10-03T16:00:00Z"), 0, 1),
        )
    )
}

val europeMoscowBehavior by lazy {
    TimeZoneObservableBehavior(
        infoStartsAtFirstTransition = false,
        infoEndsAtLastTransition = true,
        types = listOf(
            TimeZoneObservableBehavior.Type(UtcOffset(3), standardOffset = UtcOffset(3)),
            TimeZoneObservableBehavior.Type(UtcOffset(4), standardOffset = UtcOffset(3)),
            TimeZoneObservableBehavior.Type(UtcOffset(4), standardOffset = UtcOffset(4)),
        ),
        transitions = listOf(
            TimeZoneObservableBehavior.Transition(Instant.parse("2010-03-27T23:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("2010-10-30T23:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("2011-03-26T23:00:00Z"), 0, 2),
            TimeZoneObservableBehavior.Transition(Instant.parse("2014-10-25T22:00:00Z"), 2, 0),
        )
    )
}

val europeLondonBehavior by lazy {
    TimeZoneObservableBehavior(
        infoStartsAtFirstTransition = false,
        infoEndsAtLastTransition = false,
        types = listOf(
            TimeZoneObservableBehavior.Type(UtcOffset(0), standardOffset = UtcOffset(0)),
            TimeZoneObservableBehavior.Type(UtcOffset(1), standardOffset = UtcOffset(0)),
            TimeZoneObservableBehavior.Type(UtcOffset(1), standardOffset = UtcOffset(1)),
        ),
        transitions = listOf(
            TimeZoneObservableBehavior.Transition(Instant.parse("1965-10-24T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1966-03-20T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1966-10-23T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1967-03-19T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1967-10-29T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1968-02-18T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1968-10-26T23:00:00Z"), 1, 2),
            TimeZoneObservableBehavior.Transition(Instant.parse("1971-10-31T02:00:00Z"), 2, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1972-03-19T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1972-10-29T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1973-03-18T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1973-10-28T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1974-03-17T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1974-10-27T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1975-03-16T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1975-10-26T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1976-03-21T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1976-10-24T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1977-03-20T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1977-10-23T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1978-03-19T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1978-10-29T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1979-03-18T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1979-10-28T02:00:00Z"), 1, 0),
            TimeZoneObservableBehavior.Transition(Instant.parse("1980-03-16T02:00:00Z"), 0, 1),
            TimeZoneObservableBehavior.Transition(Instant.parse("1980-10-26T02:00:00Z"), 1, 0),
        )
    )
}

fun assertTimeZoneHasBehavior(
    timeZone: TimeZone,
    behavior: TimeZoneObservableBehavior,
    standardOffsetInfoPrecision: StandardOffsetInfoPrecision = StandardOffsetInfoPrecision.ACCURATE
) {
    val knownTransitions = behavior.transitions.mapNotNull {
        val offsetBefore = behavior.types[it.before].offset
        val offsetAfter = behavior.types[it.after].offset
        if (offsetBefore == offsetAfter) null else Transition(it.transitionInstant, offsetBefore, offsetAfter)
    }
    // Check transitions:
    for (transition in knownTransitions) {
        val ldt = transition.transitionInstant.toLocalDateTime(transition.offsetBefore.asTimeZone())
        try {
            when (transition) {
                is Gap -> checkGap(timeZone, ldt)
                is Overlap -> checkOverlap(timeZone, ldt)
            }
        } catch (e: Throwable) {
            throw AssertionError(
                "Not recognized transition $transition in $timeZone: was ${timeZone.offsetInfoFor(ldt)}", e
            )
        }
    }
    // Check regular times and standard offsets in between transitions:
    for (index in 0..(knownTransitions.size - 2)) {
        val transitionBefore = knownTransitions[index]
        val transitionAfter = knownTransitions[index + 1]
        val expectedOffset = transitionBefore.offsetAfter
        val startInstant = transitionBefore.transitionInstant
        val endInstant = transitionAfter.transitionInstant
        val steps = 5
        val delta = (endInstant - startInstant) / (steps + 2)
        var instant = startInstant + delta
        repeat(steps) {
            checkRegular(timeZone, instant.toLocalDateTime(expectedOffset.asTimeZone()), expectedOffset)
            instant += delta
        }
    }
    run {
        if (standardOffsetInfoPrecision == StandardOffsetInfoPrecision.ABSENT) return@run
        // Check standard offsets in between transitions:
        for (index in 0..(behavior.transitions.size - 2)) {
            val startInstant = behavior.transitions[index].transitionInstant
            val endInstant = behavior.transitions[index + 1].transitionInstant
            when {
                standardOffsetInfoPrecision != StandardOffsetInfoPrecision.SPLIT_BY_YEAR_BOUNDARIES ||
                behavior.types[behavior.transitions[index].after].standardOffset ==
                behavior.types[behavior.transitions[index + 1].after].standardOffset -> {
                    val steps = 5
                    val delta = (endInstant - startInstant) / (steps + 2)
                    var instant = startInstant + delta
                    repeat(steps) {
                        assertEquals(
                            behavior.types[behavior.transitions[index].after].standardOffset,
                            timeZone.standardOffsetAt(instant),
                            "standard offset in $timeZone at $instant"
                        )
                        instant += delta
                    }
                }
                else -> {
                    /* The registry only stores one standard offset per year, so in a year where the standard offset
                    changes, either the old or the new one may be used for the whole year.
                    Only check the years that are entirely inside the interval with the given standard offset. */
                    val standardOffsetBeforeFirst = behavior.types[behavior.transitions[index].before].standardOffset
                    val standardOffsetAfterFirst = behavior.types[behavior.transitions[index].after].standardOffset
                    val standardOffsetAfterSecond = behavior.types[behavior.transitions[index + 1].after].standardOffset
                    val startYear = startInstant.toLocalDateTime(timeZone).year.let {
                        if (standardOffsetBeforeFirst != standardOffsetAfterFirst) it + 1 else it
                    }
                    val endYear = endInstant.toLocalDateTime(timeZone).year.let {
                        if (standardOffsetAfterFirst != standardOffsetAfterSecond) it - 1 else it
                    }
                    for (year in startYear..endYear) {
                        // the midnight of Jan 2nd +0000 is in the same year in all time zones
                        val instant = LocalDateTime(year, Month.JANUARY, 2, 0, 0).toInstant(TimeZone.UTC)
                        assertEquals(
                            standardOffsetAfterFirst,
                            timeZone.standardOffsetAt(instant),
                            "standard offset in $timeZone at $instant"
                        )
                    }
                }
            }
        }
    }
    // Check various `transitionsAfter` subsequences:
    run {
        for (i in knownTransitions.indices) {
            // Starting from exactly a transition instant or right after it:
            for (start in listOf(Duration.ZERO, 1.nanoseconds, 500_000_000.nanoseconds)) {
                val seq = timeZone.transitionsAfter(knownTransitions[i].transitionInstant + start)
                val remainingKnownTransitions = knownTransitions.size - i - 1
                val transitions = if (behavior.infoEndsAtLastTransition) {
                    seq
                } else {
                    seq.take(remainingKnownTransitions)
                }
                assertEquals(knownTransitions.drop(i + 1), transitions.toList())
            }
            // Starting from right before a transition instant:
            for (start in listOf(1.nanoseconds, 500_000_000.nanoseconds)) {
                val seq = timeZone.transitionsAfter(knownTransitions[i].transitionInstant - start)
                val remainingKnownTransitions = knownTransitions.size - i
                val transitions = if (behavior.infoEndsAtLastTransition) {
                    seq
                } else {
                    seq.take(remainingKnownTransitions)
                }
                assertEquals(knownTransitions.drop(i), transitions.toList())
            }
        }
    }
    // Check various `transitionsBefore` subsequences:
    run {
        for (i in knownTransitions.indices) {
            // Starting from exactly a transition instant or right after it:
            for (start in listOf(Duration.ZERO, 1.nanoseconds, 500_000_000.nanoseconds)) {
                val seq = timeZone.transitionsBefore(knownTransitions[i].transitionInstant + start)
                val transitions = if (behavior.infoStartsAtFirstTransition) {
                    seq
                } else {
                    seq.take(i + 1)
                }
                assertEquals(knownTransitions.take(i + 1).asReversed(), transitions.toList())
            }
            // Starting from right before a transition instant:
            for (start in listOf(1.nanoseconds, 500_000_000.nanoseconds)) {
                val seq = timeZone.transitionsBefore(knownTransitions[i].transitionInstant - start)
                val transitions = if (behavior.infoStartsAtFirstTransition) {
                    seq
                } else {
                    seq.take(i)
                }
                assertEquals(knownTransitions.take(i).asReversed(), transitions.toList())
            }
        }
    }
}

enum class StandardOffsetInfoPrecision {
    ABSENT,
    ACCURATE,
    SPLIT_BY_YEAR_BOUNDARIES,
}

/**
 * [gapStart] is the first non-existent moment.
 */
fun checkGap(timeZone: TimeZone, gapStart: LocalDateTime) {
    val gap = assertIs<Gap>(timeZone.offsetInfoFor(gapStart))
    assertEquals(gap.transitionInstant, gapStart.toInstant(gap.offsetBefore))
    val before = assertIs<Regular>(
        timeZone.offsetInfoFor(gapStart.plusNominalSeconds(-1))
    )
    val after = assertIs<Regular>(
        timeZone.offsetInfoFor(gap.transitionInstant.toLocalDateTime(timeZone))
    )
    assertEquals(gap.offsetBefore, before.offset)
    assertEquals(gap.offsetAfter, after.offset)
}

/**
 * [overlapStart] is the first non-ambiguous date-time.
 */
fun checkOverlap(timeZone: TimeZone, overlapStart: LocalDateTime) {
    val after = assertIs<Regular>(timeZone.offsetInfoFor(overlapStart))
    val overlap = assertIs<Overlap>(
        timeZone.offsetInfoFor(overlapStart.plusNominalSeconds(-1))
    )
    val instantEnd = overlapStart.toInstant(timeZone, TransitionHandler.REJECT_TRANSITIONS)
    for (offsetBefore in listOf(
        (overlap.transitionInstant - 2.nanoseconds).offsetIn(timeZone),
        (overlap.transitionInstant - 1.nanoseconds).offsetIn(timeZone),
    )) {
        assertEquals(overlap.offsetBefore, offsetBefore)
    }
    for (offsetAfter in listOf(
        overlap.transitionInstant.offsetIn(timeZone),
        (overlap.transitionInstant + 1.nanoseconds).offsetIn(timeZone),
        instantEnd.offsetIn(timeZone),
        after.offset,
    )) {
        assertEquals(overlap.offsetAfter, offsetAfter)
    }
}

fun checkRegular(timeZone: TimeZone, dateTime: LocalDateTime, offset: UtcOffset) {
    val regular = assertIs<Regular>(timeZone.offsetInfoFor(dateTime))
    assertEquals(offset, regular.offset)
}

private fun LocalDateTime.plusNominalSeconds(seconds: Int): LocalDateTime =
    toInstant(TimeZone.UTC).plus(seconds, DateTimeUnit.SECOND).toLocalDateTime(TimeZone.UTC)
