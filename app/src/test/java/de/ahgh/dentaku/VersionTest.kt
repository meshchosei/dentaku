package de.ahgh.dentaku

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionTest {
    @Test fun versionIsOnePointOne() {
        assertEquals("1.1", BuildConfig.VERSION_NAME)
        assertEquals(2, BuildConfig.VERSION_CODE)
    }
}
