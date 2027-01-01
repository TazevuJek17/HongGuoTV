// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui

import com.hongguotv.core.SeriesSpeed
import com.hongguotv.nativeapp.ui.player.PlaybackRates
import org.junit.Assert.*
import org.junit.Test

class PlaybackRatesTest {
    private val saved = mutableMapOf<String, SeriesSpeed>()
    private val applied = mutableListOf<Float>()

    private fun open(id: String = "A", default: Float = 1.25f) = PlaybackRates(
        id, default, saved::get,
        write = { key, value -> if (value == null) saved.remove(key) else saved[key] = value },
        applyRate = { applied += it },
    )

    @Test fun temporarySpeedNeverWritesOrChangesAnExplicitRate() {
        val rates = open()
        rates.select(1.75f)
        rates.beginHold()
        assertEquals(2f, rates.effective)
        assertEquals(1.75f, rates.fixed)
        rates.updateHold(triple = true, lock = false)
        assertEquals(3f, rates.effective)
        assertEquals(1.75f, open().effective)
        rates.finishHold(true)
        assertEquals(1.75f, rates.effective)
        assertEquals(listOf(1.75f, 2f, 3f, 1.75f), applied)
        assertNull(rates.locked)
    }

    @Test fun speedFollowsSeriesAcrossPlayersAndOnlyOptInOverridesSurviveNewDefault() {
        val rates = open()
        rates.select(.75f)
        rates.enterSeries("A")
        assertEquals(.75f, rates.effective)
        rates.enterSeries("B")
        assertTrue(rates.followsDefault)
        assertEquals(1.25f, rates.effective)
        rates.select(3f)
        rates.enterSeries("A")
        assertEquals(.75f, rates.effective)
        assertEquals(.75f, open(default = 2f).effective)
        rates.select(null)
        assertEquals(2f, open(default = 2f).effective)
        assertEquals(3f, open("B").effective)
    }

    @Test fun interruptedGestureNeverCommitsEvenIfLockWasArmed() {
        val rates = open()
        rates.beginHold()
        rates.updateHold(triple = true, lock = true)
        rates.cancelHold()
        rates.finishHold(true)
        assertTrue(saved.isEmpty())
        assertEquals(1.25f, rates.effective)
        assertNull(rates.locked)
        assertNull(rates.hold)
    }

    @Test fun lockAndUndoRestoreTheOriginalPreferenceIncludingFollowDefault() {
        for (previous in listOf(null, .5f, 1.25f)) {
            val rates = open()
            rates.select(previous)
            rates.beginHold()
            rates.updateHold(triple = true, lock = true)
            assertEquals(previous, saved["A"]?.speed)
            rates.finishHold(true)
            assertEquals(3f, open().effective)
            rates.undoLock(requireNotNull(rates.locked))
            assertEquals(previous == null, rates.followsDefault)
            assertEquals(previous, saved["A"]?.speed)
            assertEquals(previous ?: 1.25f, applied.last())
        }
    }

    @Test fun newEpisodeGroupCannotInheritTransientStateOrStaleUndo() {
        val rates = open()
        rates.beginHold()
        rates.updateHold(triple = false, lock = true)
        rates.finishHold(true)
        val stale = requireNotNull(rates.locked)
        rates.enterSeries("B")
        rates.undoLock(stale)
        assertNull(rates.locked)
        assertEquals(mapOf("A" to SeriesSpeed(2f, locked = true)), saved)
        rates.beginHold()
        rates.updateHold(triple = true, lock = true)
        rates.enterSeries("A")
        rates.finishHold(true)
        assertNull(rates.hold)
        assertEquals(2f, applied.last())
        assertEquals(mapOf("A" to SeriesSpeed(2f, locked = true)), saved)
    }

    @Test fun clearingFeedbackHasNoDeadlineForUnlocking() {
        val rates = open()
        rates.select(.75f)
        rates.beginHold()
        rates.updateHold(triple = false, lock = true)
        rates.finishHold(true)
        val lock = requireNotNull(rates.locked)
        rates.clearNotice()
        assertNull(rates.notice)
        assertSame(lock, rates.locked)
        rates.undoLock(lock)
        assertEquals(.75f, rates.effective)
        assertEquals(PlaybackRates.Notice.RESTORED, rates.notice)
        assertNull(rates.locked)
        assertEquals(.75f, open().effective)
    }

    @Test fun undoAfterReopeningFollowsDefaultAndStaleGesturesAreIgnored() {
        val rates = open()
        rates.beginHold()
        rates.updateHold(triple = true, lock = true)
        rates.finishHold(true)
        val first = requireNotNull(rates.locked)
        rates.enterSeries("B")
        rates.enterSeries("A")
        rates.undoLock(first)
        assertEquals(3f, rates.effective)
        val reopened = open(default = 1.5f)
        reopened.undoLock(requireNotNull(reopened.locked))
        assertEquals(1.5f, reopened.effective)
        assertTrue(reopened.followsDefault)
        assertTrue(saved.isEmpty())
    }

    @Test fun selectingSameSpeedManuallyClearsLockAndOldGestureCannotUndoIt() {
        val rates = open()
        rates.beginHold()
        rates.updateHold(triple = false, lock = true)
        rates.finishHold(true)
        val lock = requireNotNull(rates.locked)
        rates.select(2f)
        rates.undoLock(lock)
        assertNull(rates.locked)
        assertNull(open().locked)
        assertEquals(2f, open().effective)
    }

    @Test fun holdNeverSlowsTripleSpeedAndUnknownSpeedsHaveNoEffect() {
        val rates = open()
        rates.select(3f)
        rates.beginHold()
        assertEquals(3f, rates.effective)
        rates.finishHold(true)
        rates.select(4f)
        assertEquals(3f, rates.effective)
        assertEquals(3f, open().effective)
    }
}
