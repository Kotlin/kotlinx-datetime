package kotlinx.datetime.test

import kotlinx.datetime.*
import kotlin.test.*

class TzdbInRegistryTest {
    // Freely change this test. Any `toString()` implementation that includes the id is permitted by the contract.
    @Test
    fun testTimeZoneToString() {
        val regex = Regex("""Europe/Berlin\[WinAPI registry data\]""")
        val tzString = TimeZoneContext.System.get("Europe/Berlin").toString()
        assertTrue(regex.matches(tzString), tzString)
    }
}
