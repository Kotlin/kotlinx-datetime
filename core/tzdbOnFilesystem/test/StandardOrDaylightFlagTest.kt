package kotlinx.datetime.test

import kotlinx.datetime.*
import kotlin.test.*
import kotlin.time.Instant

/** The tests in this class are LLM-generated. They were obtained by searching for scenarios where
[kotlinx.datetime.internal.StandardOffsetInformation.StandardOrDaylightFlag] would have given the wrong response
to the [TimeZone.standardOffsetAt] query if not for a specifically implemented heuristic.
Different choices of heuristics could make some of these tests fail. This is expected and should be handled on a
case-by-case basis. */
class StandardOrDaylightFlagTest {
    /*
     * `tzfile` does not store standard offsets, only whether each offset is a DST one,
     * so the standard offset is inferred heuristically.
     * The tests below check the heuristics on historical data where each of them is needed for a correct answer.
     * Negative-DST zones (like Europe/Dublin) are deliberately avoided, as the system timezone database may use
     * either the main or the rearguard format, which disagree on which offsets are standard there.
     */

    /** The offset in effect is a standard one: it is returned as is. */
    @Test
    fun standardOffsetWhenCurrentOffsetIsStandard() {
        // Turkey adopted its summer time (+03) as the permanent standard time on 2016-09-07.
        // The rollback from the last transition must not find the preceding DST or the old +02 standard offset.
        val zone = TimeZoneContext.System.get("Europe/Istanbul")
        assertStandardOffset(zone, "2016-07-01T00:00:00Z", offset = UtcOffset(3), standardOffset = UtcOffset(2))
        assertStandardOffset(zone, "2017-01-01T00:00:00Z", offset = UtcOffset(3), standardOffset = UtcOffset(3))
        assertStandardOffset(zone, "2025-01-01T00:00:00Z", offset = UtcOffset(3), standardOffset = UtcOffset(3))
    }

    /**
     * `DST(u1); |DST(u2)|; STD(u3)`: the standard offset changed while DST was in effect,
     * so the following standard offset is the right one, not the preceding one.
     */
    @Test
    fun standardOffsetChangedDuringDst() {
        // On 1990-07-01, Ukraine switched from Moscow summer time (+04, standard +03) to
        // Eastern European summer time (+03, standard +02), staying on DST until 1991-09-29.
        // Rolling back to the preceding standard offset would incorrectly give +03.
        val zone = TimeZoneContext.System.get("Europe/Kyiv")
        assertStandardOffset(zone, "1990-05-01T00:00:00Z", offset = UtcOffset(4), standardOffset = UtcOffset(3))
        assertStandardOffset(zone, "1991-01-15T00:00:00Z", offset = UtcOffset(3), standardOffset = UtcOffset(2))
        assertStandardOffset(zone, "1991-12-01T00:00:00Z", offset = UtcOffset(2), standardOffset = UtcOffset(2))
    }

    /**
     * `STD(u1); |DST(u1)|; STD(u2)`: the clocks did not move,
     * but the old standard offset started being treated as the daylight saving time,
     * so the following standard offset is the right one.
     */
    @Test
    fun standardOffsetBecameDaylightSavingTime() {
        // On 1996-03-31, Portugal moved from Central European time (+01) to Western European time
        // by declaring +01 to be the summer time, and switched to the standard +00 on 1996-10-27.
        // Rolling back to the preceding standard offset would incorrectly give +01.
        val zone = TimeZoneContext.System.get("Europe/Lisbon")
        assertStandardOffset(zone, "1996-01-15T00:00:00Z", offset = UtcOffset(1), standardOffset = UtcOffset(1))
        assertStandardOffset(zone, "1996-07-01T00:00:00Z", offset = UtcOffset(1), standardOffset = UtcOffset(0))
        assertStandardOffset(zone, "1996-12-01T00:00:00Z", offset = UtcOffset(0), standardOffset = UtcOffset(0))
    }

    /**
     * The default behavior: roll back to the last standard offset,
     * skipping any number of DST offsets in between.
     */
    @Test
    fun standardOffsetIsTheLastNonDstOne() {
        // From 1941 to 1945, the UK used British Summer Time (+01) in winter and
        // British Double Summer Time (+02) in summer, both of them DST relative to the standard +00.
        // A rollback that only looks at the immediately preceding offset would give +01.
        val zone = TimeZoneContext.System.get("Europe/London")
        assertStandardOffset(zone, "1943-01-15T00:00:00Z", offset = UtcOffset(1), standardOffset = UtcOffset(0))
        assertStandardOffset(zone, "1943-06-15T00:00:00Z", offset = UtcOffset(2), standardOffset = UtcOffset(0))
        // An ordinary DST period, where the preceding offset is the standard one.
        val newYork = TimeZoneContext.System.get("America/New_York")
        assertStandardOffset(newYork, "2000-07-01T00:00:00Z", offset = UtcOffset(-4), standardOffset = UtcOffset(-5))
    }

    private fun assertStandardOffset(zone: TimeZone, instant: String, offset: UtcOffset, standardOffset: UtcOffset) {
        val moment = Instant.parse(instant)
        // Checking the actual offset to detect changes to the system timezone database that invalidate the scenario.
        assertEquals(offset, zone.offsetAt(moment), "offset in ${zone.id} at $instant")
        assertEquals(standardOffset, zone.standardOffsetAt(moment), "standard offset in ${zone.id} at $instant")
    }
}
