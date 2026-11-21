package com.reachnivi.focus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneOffset

class ShortFormTest {
    private val yt = "com.google.android.youtube"
    private val ig = "com.instagram.android"

    @Test
    fun `detects shorts and reels by view id`() {
        assertEquals(ShortFormFeed.YOUTUBE_SHORTS, ShortFormDetector.detect(yt, listOf("$yt:id/toolbar", "$yt:id/reel_recycler"), emptyList()))
        assertEquals(ShortFormFeed.INSTAGRAM_REELS, ShortFormDetector.detect(ig, listOf("$ig:id/clips_viewer_view_pager"), emptyList()))
        assertNull(ShortFormDetector.detect(yt, listOf("$yt:id/watch_player", "$yt:id/search_box"), emptyList()))
    }

    @Test
    fun `selected tab label is a fallback, an unselected one is not`() {
        assertEquals(ShortFormFeed.YOUTUBE_SHORTS, ShortFormDetector.detect(yt, emptyList(), listOf(" Shorts ")))
        assertEquals(ShortFormFeed.INSTAGRAM_REELS, ShortFormDetector.detect(ig, emptyList(), listOf("Reels")))
        assertNull(ShortFormDetector.detect(ig, emptyList(), listOf("Home")))
    }

    @Test
    fun `other apps are ignored even with matching ids`() {
        assertNull(ShortFormDetector.detect("com.example", listOf("com.example:id/reel_recycler"), listOf("Shorts")))
        assertNull(ShortFormDetector.detect(ig, listOf("$ig:id/reel_recycler"), emptyList())) // youtube id in instagram
    }

    @Test
    fun `rules follow mode and the block list`() {
        val zone = ZoneOffset.UTC
        val noon = LocalDateTime.of(2026, 11, 23, 12, 0).toInstant(zone).toEpochMilli() // a Monday
        val work = ScheduleRule(name = "Work", days = DayOfWeek.entries.take(5).toSet(), startMinute = 9 * 60, endMinute = 17 * 60)
        val scheduled = PolicySnapshot(mode = BlockMode.SCHEDULED, schedules = listOf(work))
        val off = ShortFormSettings(enabled = emptySet())
        val always = ShortFormSettings(enabled = setOf(ShortFormFeed.YOUTUBE_SHORTS))
        val withList = always.copy(mode = ShortFormMode.WITH_BLOCK_LIST)

        assertFalse(ShortFormRules.shouldBlock(ShortFormFeed.YOUTUBE_SHORTS, off, scheduled, noon, zone))
        assertTrue(ShortFormRules.shouldBlock(ShortFormFeed.YOUTUBE_SHORTS, always, PolicySnapshot(mode = BlockMode.FOCUS_ONLY), noon, zone))
        assertFalse(ShortFormRules.shouldBlock(ShortFormFeed.INSTAGRAM_REELS, always, scheduled, noon, zone))
        assertTrue(ShortFormRules.shouldBlock(ShortFormFeed.YOUTUBE_SHORTS, withList, scheduled, noon, zone))
        val evening = noon + 8 * 3_600_000L
        assertFalse(ShortFormRules.shouldBlock(ShortFormFeed.YOUTUBE_SHORTS, withList, scheduled, evening, zone))
    }
}
