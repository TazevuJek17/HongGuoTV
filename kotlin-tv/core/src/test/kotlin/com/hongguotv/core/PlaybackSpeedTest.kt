package com.hongguotv.core

import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class PlaybackSpeedTest {
    @Test fun allPhoneSpeedsRoundTripWithReadableLabels() {
        val speeds = listOf(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f, 3f)
        assertEquals(speeds, PlaybackSpeed.options)
        assertEquals(speeds, speeds.map(PlaybackSpeed::normalize))
        assertEquals(listOf("0.5×", "0.75×", "1×", "1.25×", "1.5×", "1.75×", "2×", "3×"),
            speeds.map(PlaybackSpeed::label))
    }

    @Test fun seriesSpeedsRoundTripSeparatelyFromDefaultAndClearWithHistory() {
        val source = LibraryDisk.decode(mapOf("playbackSpeed" to 1.25f))
        assertNull(source.seriesSpeed("first"))
        assertTrue(source.setSeriesSpeed("first", SeriesSpeed(1.75f)))
        assertFalse(source.setSeriesSpeed("first", SeriesSpeed(1.75f)))
        assertTrue(source.setSeriesSpeed("second", SeriesSpeed(3f)))
        val snapshot = source.speedOverrides()
        assertTrue(source.setSeriesSpeed("second", null))
        assertNull(source.seriesSpeed("second"))
        val disk = LibraryDisk.decode(mapOf("playbackSpeed" to 1.25f,
            LibraryDisk.SERIES_SPEEDS to LibraryDisk.speeds(snapshot)))
        assertEquals(1.25f, disk.settings.speed)
        assertEquals(1.75f, disk.seriesSpeed("first")?.speed)
        assertEquals(3f, disk.seriesSpeed("second")?.speed)
        disk.removeHistory("first")
        assertNull(disk.seriesSpeed("first"))
        assertEquals(3f, disk.seriesSpeed("second")?.speed)
        disk.clearHistory()
        assertTrue(disk.speedOverrides().isEmpty())
        assertEquals(1.25f, disk.settings.speed)
    }

    @Test fun invalidEntriesAreIgnoredWithoutDiscardingOtherPreferences() {
        val raw = """{"":2,"first":0,"second":1.25,"third":9,"fourth":"3","fifth":null}"""
        val data = LibraryDisk.decode(mapOf(LibraryDisk.SERIES_SPEEDS to raw))
        assertEquals(mapOf("second" to SeriesSpeed(1.25f)), data.speedOverrides())
        assertFalse(data.setSeriesSpeed("second", SeriesSpeed(Float.NaN)))
        assertFalse(data.setSeriesSpeed("second", SeriesSpeed(2.5f)))
        assertEquals(1.25f, data.seriesSpeed("second")?.speed)
        assertTrue(LibraryDisk.decode(mapOf(LibraryDisk.SERIES_SPEEDS to "{")).speedOverrides().isEmpty())
    }

    @Test fun oldSelectionsStayManualAndLocksRetainPreviousOrDefault() {
        val data = LibraryDisk.decode(mapOf(LibraryDisk.SERIES_SPEEDS to """{"old":2,"other":3}"""))
        assertEquals(SeriesSpeed(2f), data.seriesSpeed("old"))
        assertEquals(SeriesSpeed(3f), data.seriesSpeed("other"))
        data.setSeriesSpeed("manual", SeriesSpeed(2f, locked = true, previous = .75f))
        data.setSeriesSpeed("default", SeriesSpeed(3f, locked = true))
        val snapshot = data.speedOverrides()
        val disk = LibraryDisk.decode(mapOf(LibraryDisk.SERIES_SPEEDS to LibraryDisk.speeds(snapshot)))
        assertEquals(snapshot, disk.speedOverrides())
        assertTrue(disk.setSeriesSpeed("manual", SeriesSpeed(2f)))
        assertEquals(SeriesSpeed(2f), disk.seriesSpeed("manual"))
        disk.removeHistory("default")
        assertNull(disk.seriesSpeed("default"))
    }

    @Test fun corruptedLocksCannotOverrideValidSpeeds() {
        val raw = """{"bad":{"locked":0.5},"bad2":{"locked":2,"previous":5},"bad3":{"locked":3,"previous":"x"},"ok":1.5}"""
        val data = LibraryDisk.decode(mapOf(LibraryDisk.SERIES_SPEEDS to raw))
        assertEquals(mapOf("ok" to SeriesSpeed(1.5f)), data.speedOverrides())
    }

    @Test fun invalidSavedSpeedsResetToNormal() {
        for(value in listOf(Float.NaN,Float.POSITIVE_INFINITY,0f,-1f,2.5f,4f)) {
            assertEquals(1f,PlaybackSpeed.normalize(value))
        }
        assertEquals(1.5f,PlaybackSpeed.normalize(1.5f))
    }

    @Test fun labelsRemainReadableAcrossDeviceLocales() {
        val original=Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("1×",PlaybackSpeed.label(1f))
            assertEquals("1.25×",PlaybackSpeed.label(1.25f))
        } finally { Locale.setDefault(original) }
    }

    @Test fun missingOrUnknownContentPreferenceDefaultsToShort() {
        assertEquals(ContentType.SHORT,ContentType.fromStored(null))
        assertEquals(ContentType.SHORT,ContentType.fromStored("unknown"))
        assertEquals(ContentType.SHORT,ContentType.fromStored("short"))
        assertEquals(ContentType.COMIC,ContentType.fromStored("comic"))
    }
}
