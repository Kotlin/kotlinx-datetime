package kotlinx.datetime.test

import kotlinx.datetime.*
import kotlin.test.*

class TzdbOnFilesystemTest {
    // Freely change this test. Any `toString()` implementation that includes the id is permitted by the contract.
    @Test
    fun testTimeZoneToString() {
        val regex = Regex("""Europe/Berlin\[TzdbOnFilesystem\(tzdbPath=.*,tzdataHeader=\d{4}[a-z].*\)\]""")
        val tzString = TimeZoneContext.System.get("Europe/Berlin").toString()
        assertTrue(regex.matches(tzString), tzString)
    }
}
