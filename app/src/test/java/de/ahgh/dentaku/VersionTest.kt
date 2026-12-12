package de.ahgh.dentaku

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionTest {
    @Test fun versionIsOnePointTwo() {
        assertEquals("1.2.0", BuildConfig.VERSION_NAME)
        assertEquals(120, BuildConfig.VERSION_CODE)
    }
}
