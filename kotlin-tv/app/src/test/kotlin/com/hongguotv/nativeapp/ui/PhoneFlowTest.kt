// SPDX-License-Identifier: GPL-3.0-only
package com.hongguotv.nativeapp.ui

import com.hongguotv.core.Detail
import com.hongguotv.core.Series
import com.hongguotv.core.ResumePolicy
import com.hongguotv.nativeapp.ui.data.SearchState
import com.hongguotv.nativeapp.ui.data.canPlayEpisodes
import com.hongguotv.nativeapp.ui.nav.CollectionKind
import com.hongguotv.nativeapp.ui.nav.Route
import com.hongguotv.nativeapp.ui.player.PlaybackGate
import org.junit.Assert.*
import org.junit.Test

class PhoneFlowTest {
    private val first = Series("s1", "第一季")
    private val second = Series("s2", "第二季")
    private val player = Route.Player(first, listOf("ep1"), 0)

    @Test fun backKeepsParentAndUsesActualPlayingSeason() {
        for (source in listOf(Route.Search, Route.ActorRank, Route.Collection(CollectionKind.HISTORY), null)) {
            val back = player.copy(detailFrom = source).backTarget(second) as Route.Detail
            assertEquals(source, back.from)
            assertEquals(second, back.seed)
            assertEquals(second.id, back.seriesId)
            assertFalse(back.autoplay)
        }
    }

    @Test fun startupPlaybackStillExitsToHome() {
        assertEquals(Route.Main, player.copy(startupCandidates = listOf(first)).backTarget())
    }

    @Test fun oneEpisodeIsPlayableUnlessItIsAnUpcomingPlaceholder() {
        assertTrue(Detail(first, listOf("ep1")).canPlayEpisodes())
        assertFalse(Detail(first, listOf(first.id)).canPlayEpisodes())
        assertFalse(Detail(first, emptyList()).canPlayEpisodes())
    }

    @Test fun editClearsStaleResultsAndPagingState() {
        val edited = SearchState(submitted = true, query = "旧", page = 3, results = listOf(first),
            searching = true, error = "失败").editing("新")
        assertFalse(edited.searching || edited.submitted)
        assertTrue(edited.results.isEmpty())
        assertNull(edited.error)
        assertEquals("新", edited.query)
        assertEquals(1, edited.page)
    }

    @Test fun pagingDeduplicatesAndStopsAtRepeatedPage() {
        val page = SearchState(results = listOf(first)).appendPage(listOf(first, second), true)
        assertEquals(listOf(first, second), page.results)
        assertTrue(page.hasMore)
        assertFalse(page.appendPage(listOf(second), true).hasMore)
    }

    @Test fun emptyEpisodeListNeverResumesAnOldTimestamp() {
        assertEquals(0 to 0L, ResumePolicy.pointOf(false, 2, 2345L, 0))
    }

    @Test fun bufferingAndLateStreamsCannotStartUntilForeground() {
        val gate = PlaybackGate()
        gate.background(true)
        assertFalse(gate.requestPlay())
        gate.background(false)
        assertTrue(gate.foreground())
        assertFalse(gate.foreground())
        gate.background(false)
        assertFalse(gate.requestPlay())
        assertTrue(gate.foreground())
    }

    @Test fun pauseAndSleepTimerCancelAutoResume() {
        val gate = PlaybackGate()
        gate.background(false)
        assertFalse(gate.foreground())
        gate.background(true)
        gate.pause()
        assertFalse(gate.foreground())
        assertTrue(gate.requestPlay())
    }
}
