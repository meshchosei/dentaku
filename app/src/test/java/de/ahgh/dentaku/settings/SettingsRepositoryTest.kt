package de.ahgh.dentaku.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRepositoryTest {
    private class MapStore : KeyValueStore {
        val map = mutableMapOf<String, String>()
        override fun getString(key: String) = map[key]
        override fun putString(key: String, value: String?) { if (value == null) map.remove(key) else map[key] = value }
    }

    @Test fun defaults() {
        val s = SettingsRepository(MapStore()).load()
        assertTrue("Ton standardmäßig an", s.soundOn)
        assertEquals(ThemeMode.SYSTEM, s.themeMode)
        assertEquals(PaletteId.BAUHAUS_CLASSIC, s.palette)
        assertNull(s.paperCream)
    }

    @Test fun soundSwitchIsPersisted() {
        val store = MapStore()
        SettingsRepository(store).save(AppSettings(soundOn = false))
        assertFalse(SettingsRepository(store).load().soundOn)
        SettingsRepository(store).save(AppSettings(soundOn = true))
        assertTrue(SettingsRepository(store).load().soundOn)
    }

    @Test fun roundTripAllFields() {
        val store = MapStore()
        val s = AppSettings(ThemeMode.DARK, soundOn = false, palette = PaletteId.MONOCHROME, paperCream = true)
        SettingsRepository(store).save(s)
        assertEquals(s, SettingsRepository(store).load())
        SettingsRepository(store).save(s.copy(paperCream = null))
        assertNull(SettingsRepository(store).load().paperCream)
    }

    @Test fun brokenValuesFallBackToDefaults() {
        val store = MapStore()
        store.map[SettingsRepository.K_THEME] = "PURPLE"
        store.map[SettingsRepository.K_SOUND] = "vielleicht"
        store.map[SettingsRepository.K_PALETTE] = "NEON"
        assertEquals(AppSettings(), SettingsRepository(store).load())
    }

    @Test fun themeAndPaperResolution() {
        assertTrue(AppSettings().isDark(systemDark = true))
        assertFalse(AppSettings(themeMode = ThemeMode.LIGHT).isDark(systemDark = true))
        assertTrue(AppSettings(themeMode = ThemeMode.DARK).isDark(systemDark = false))
        assertTrue(AppSettings().isPaperCream(dark = false))
        assertFalse(AppSettings().isPaperCream(dark = true))
        assertTrue(AppSettings(paperCream = true).isPaperCream(dark = true))
    }

    @Test fun paletteNames() {
        assertEquals(listOf("Bauhaus Classic", "Warm Paper", "High Contrast", "Monochrome"), PaletteId.entries.map { it.label })
    }

    // ---------------- einmaliger Start-Hinweis ----------------

    @Test fun tapeHintVisibleOnFirstStartAndGoneForeverAfterFirstDoubleTap() {
        val store = MapStore()
        // allererster Start: Hinweis auf leerem Bon sichtbar
        var s = SettingsRepository(store).load()
        assertFalse(s.hasSeenTapeHint)
        assertTrue(s.showTapeHint(tapeEmpty = true))
        assertFalse("nicht über Bon-Zeilen", s.showTapeHint(tapeEmpty = false))

        // erster Doppeltipp: Papier wechselt, Hinweis abgehakt und gespeichert
        val dark = true
        s = s.togglePaper(dark)
        assertTrue(s.isPaperCream(dark))
        assertTrue(s.hasSeenTapeHint)
        SettingsRepository(store).save(s)
        assertFalse(s.showTapeHint(tapeEmpty = true))

        // Neustart (und leerer Bon, z. B. nach der Schere): nie wieder sichtbar
        val reloaded = SettingsRepository(store).load()
        assertTrue(reloaded.hasSeenTapeHint)
        assertFalse(reloaded.showTapeHint(tapeEmpty = true))

        // weiteres Umschalten ändert nur das Papier
        val again = reloaded.togglePaper(dark)
        assertFalse(again.isPaperCream(dark))
        assertTrue(again.hasSeenTapeHint)
    }

    // ---------------- Matrix-Grün (Doppeltipp aufs Display) ----------------

    @Test fun displayGreenTogglesAndPersists() {
        val store = MapStore()
        var s = SettingsRepository(store).load()
        assertFalse("Standard: normale Displayfarbe", s.displayGreen)
        s = s.toggleDisplayGreen()
        assertTrue(s.displayGreen)
        SettingsRepository(store).save(s)
        assertTrue(SettingsRepository(store).load().displayGreen)
        s = SettingsRepository(store).load().toggleDisplayGreen()
        assertFalse(s.displayGreen)
        SettingsRepository(store).save(s)
        assertFalse(SettingsRepository(store).load().displayGreen)
    }

    // ---------------- Nachkommastellen & Rundung ----------------

    @Test fun decimalsAndRoundingDefaultsAndPersist() {
        val store = MapStore()
        val d = SettingsRepository(store).load()
        assertNull("Standard F", d.decimals)
        assertEquals(de.ahgh.dentaku.engine.Rounding.HALF_UP, d.rounding)
        listOf<Int?>(null, 0, 2, 3, 4).forEach { dec ->
            de.ahgh.dentaku.engine.Rounding.entries.forEach { r ->
                SettingsRepository(store).save(AppSettings(decimals = dec, rounding = r))
                val l = SettingsRepository(store).load()
                assertEquals(dec, l.decimals)
                assertEquals(r, l.rounding)
                assertEquals(de.ahgh.dentaku.engine.NumberMode(dec, r), l.numberMode)
            }
        }
        assertEquals("F", store.map[SettingsRepository.K_DECIMALS].let { SettingsRepository(store).save(AppSettings()); store.map[SettingsRepository.K_DECIMALS] })
    }

    @Test fun invalidDecimalsFallBackToFloating() {
        val store = MapStore()
        store.map[SettingsRepository.K_DECIMALS] = "7"
        store.map[SettingsRepository.K_ROUNDING] = "SIDEWAYS"
        val l = SettingsRepository(store).load()
        assertNull(l.decimals)
        assertEquals(de.ahgh.dentaku.engine.Rounding.HALF_UP, l.rounding)
    }
}
