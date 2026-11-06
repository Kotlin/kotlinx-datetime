/*
 * Copyright 2019-2026 JetBrains s.r.o. and contributors.
 * Use of this source code is governed by the Apache 2.0 License that can be found in the LICENSE.txt file.
 */

package kotlinx.datetime.test

import kotlinx.datetime.*
import kotlinx.datetime.testing.*
import kotlin.time.Instant
import kotlin.test.*

actual val RELIABLE_TRANSITIONS = Instant.DISTANT_PAST..Instant.DISTANT_FUTURE
actual val STANDARD_OFFSET_INFO_PRECISION = StandardOffsetInfoPrecision.ACCURATE

class TimeZoneJvmTest {
    // Freely change this test. Any `toString()` implementation that includes the id is permitted by the contract.
    @Test
    fun testTimeZoneToString() {
        val regex = Regex("""Europe/Berlin\[JVM, version \d{4}[a-z]\]""")
        val tzString = TimeZoneContext.System.get("Europe/Berlin").toString()
        assertTrue(regex.matches(tzString), tzString)
    }
}
