package com.reachnivi.focus.core

import java.time.ZoneId

/** Short-video feeds Focus can switch off while leaving the rest of the app usable. */
enum class ShortFormFeed(val pkg: String, val appName: String, val feedName: String) {
    YOUTUBE_SHORTS("com.google.android.youtube", "YouTube", "Shorts"),
    INSTAGRAM_REELS("com.instagram.android", "Instagram", "Reels"),
}

enum class ShortFormMode { ALWAYS, WITH_BLOCK_LIST }

data class ShortFormSettings(
    val enabled: Set<ShortFormFeed> = emptySet(),
    val mode: ShortFormMode = ShortFormMode.ALWAYS,
)

/**
 * Recognises a short-video screen from what the accessibility tree shows. Apps change their
 * layouts, so the signatures live in one table that's easy to update.
 */
object ShortFormDetector {

    private data class Signature(val viewIds: Set<String>, val selectedTabLabels: Set<String>)

    private val signatures = mapOf(
        ShortFormFeed.YOUTUBE_SHORTS to Signature(
            viewIds = setOf("reel_player_page_container", "reel_recycler", "shorts_player_container", "reel_watch_player"),
            selectedTabLabels = setOf("shorts"),
        ),
        ShortFormFeed.INSTAGRAM_REELS to Signature(
            viewIds = setOf("clips_viewer_view_pager", "clips_viewer_container", "clips_video_container", "root_clips_layout"),
            selectedTabLabels = setOf("reels"),
        ),
    )

    fun feedFor(pkg: String): ShortFormFeed? = ShortFormFeed.entries.firstOrNull { it.pkg == pkg }

    /**
     * @param viewIds resource names of visible nodes, e.g. "com.google.android.youtube:id/reel_recycler"
     * @param selectedLabels text or content descriptions of *selected* nodes (e.g. the active bottom tab)
     */
    fun detect(pkg: String, viewIds: Collection<String>, selectedLabels: Collection<String>): ShortFormFeed? {
        val feed = feedFor(pkg) ?: return null
        val sig = signatures.getValue(feed)
        val idHit = viewIds.any { full -> full.substringAfter(":id/", full) in sig.viewIds }
        val tabHit = selectedLabels.any { it.trim().lowercase() in sig.selectedTabLabels }
        return if (idHit || tabHit) feed else null
    }
}

object ShortFormRules {
    fun shouldBlock(feed: ShortFormFeed, settings: ShortFormSettings, policy: PolicySnapshot, now: Long, zone: ZoneId): Boolean {
        if (feed !in settings.enabled) return false
        return when (settings.mode) {
            ShortFormMode.ALWAYS -> true
            ShortFormMode.WITH_BLOCK_LIST -> BlockPolicyEngine.blockListDecision(policy, now, zone) != null
        }
    }
}
