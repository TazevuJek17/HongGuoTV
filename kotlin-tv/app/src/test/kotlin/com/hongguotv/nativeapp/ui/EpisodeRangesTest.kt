package com.hongguotv.nativeapp.ui

import com.hongguotv.nativeapp.ui.screens.EpisodeRanges
import com.hongguotv.nativeapp.ui.screens.EpisodeSelection
import org.junit.Assert.*
import org.junit.Test

class EpisodeRangesTest {
    @Test fun shortSeriesKeepThirtyEpisodeGroups() {
        val short = EpisodeRanges(60)
        assertEquals(listOf("1-30", "31-60"), (0 until short.count).map(short::label))
        assertEquals("61-67", EpisodeRanges(67).label(2))
        assertEquals(1, EpisodeRanges(30).count)
        assertEquals(0, EpisodeRanges(0).count)
    }
    @Test fun thousandEpisodesUseFiveRanges() {
        val long = EpisodeRanges(1000)
        assertEquals(5, long.count)
        assertEquals("801-1000", long.label(4))
        assertEquals(4, EpisodeSelection(long, 999).page)
        assertEquals(0, long.pageOf(199))
        assertEquals(1, long.pageOf(200))
    }
    @Test fun noGapsOrDuplicatesAcrossBoundaries() {
        for (total in listOf(0,1,30,31,59,60,67,120,121,300,301,500,501,655,999,1000,1001)) {
            val groups = EpisodeRanges(total)
            assertEquals((0 until total).toList(), (0 until groups.count).flatMap { groups.indices(it) })
            for (index in 0 until total) assertTrue(index in groups.indices(groups.pageOf(index)))
        }
    }
    @Test fun everyLengthUpToTenThousandHasContiguousReachableRanges() {
        for (total in 1..10_000) {
            val groups = EpisodeRanges(total)
            var next = 0
            for (page in 0 until groups.count) {
                val range = groups.indices(page)
                assertEquals(next, range.first)
                assertFalse(range.isEmpty())
                assertEquals(page, groups.pageOf(range.first))
                assertEquals(page, groups.pageOf(range.last))
                assertEquals(if (page + 1 == groups.count) total - next else groups.size, range.count())
                next = range.last + 1
            }
            assertEquals(total, next)
            assertEquals(total - 1, groups.parseEpisode(total.toString()))
            assertNull(groups.parseEpisode((total + 1).toString()))
        }
    }
    @Test fun boundaryLengthsAndFinalSingleton() {
        for ((total, expected) in listOf(120 to 30, 121 to 50, 300 to 50, 301 to 100, 500 to 100, 501 to 200)) {
            assertEquals(expected, EpisodeRanges(total).size)
        }
        assertEquals("31", EpisodeRanges(31).label(1))
        assertEquals("601", EpisodeRanges(601).label(3))
        assertEquals("1001", EpisodeRanges(1001).label(5))
        assertEquals("601-655", EpisodeRanges(655).label(3))
    }
    @Test fun jumpUsesOneBasedInput() {
        val groups = EpisodeRanges(1000)
        for (s in listOf("", "0", "-1", "1001", "abc", "123456789012345")) assertNull(groups.parseEpisode(s))
        assertEquals(0, groups.parseEpisode("1"))
        assertEquals(999, groups.parseEpisode("1000"))
    }

    @Test fun continuousGridUsesAbsoluteIndicesAcrossRangeBoundaries() {
        for (total in listOf(31, 60, 67, 121, 195, 300, 301, 500, 501, 1000, 1001, 10000)) {
            val ranges = EpisodeRanges(total)
            for (columns in 3..12) {
                for (page in 0 until ranges.count) {
                    val first = ranges.indices(page).first
                    val rowStart = first / columns * columns
                    assertEquals(page, ranges.visiblePage(rowStart, columns, false))
                    if (page > 0) assertEquals(page - 1, ranges.visiblePage(rowStart - columns, columns, false))
                }
                assertEquals(ranges.count - 1, ranges.visiblePage(total - 25, columns, true))
            }
        }
    }

    @Test fun crossingFiftyKeepsBothEpisodesOnTheSameRow() {
        val ranges = EpisodeRanges(195)
        assertEquals(0, ranges.visiblePage(42, 6, false))
        assertEquals(1, ranges.visiblePage(48, 6, false))
        assertEquals(0, ranges.visiblePage(42, 6, false))
        assertEquals(2, ranges.visiblePage(96, 6, false))
        assertEquals(3, ranges.visiblePage(150, 6, false))
    }

    @Test fun shortTailKeepsTappedGroupUntilUserScrollsAgain() {
        val selection = EpisodeSelection(EpisodeRanges(72), 0)
        assertEquals(30, selection.jump(1))
        selection.onViewport(2, false)
        assertEquals(1, selection.page)
        assertEquals(60, selection.jump(2))
        assertEquals(2, selection.page)
        selection.onViewport(1, true)
        selection.onViewport(0, false)
        assertEquals(0, selection.page)
    }
}
