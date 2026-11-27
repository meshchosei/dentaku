package de.ahgh.dentaku

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionTest {
    @Test fun versionIsOnePointZero() {
        assertEquals("1.0", BuildConfig.VERSION_NAME)
        assertEquals(1, BuildConfig.VERSION_CODE)
    }
}
