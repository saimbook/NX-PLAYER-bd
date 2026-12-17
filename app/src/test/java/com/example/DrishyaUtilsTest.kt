package com.example

import com.example.data.downloader.LinkLiftEngine
import com.example.data.downloader.LinkPlatform
import com.example.data.downloader.MediaDownloader
import com.example.data.repository.LiveTvCategory
import com.example.data.repository.LiveTvChannel
import com.example.data.repository.LiveTvRepository
import com.example.data.repository.RecommendationEngine
import com.example.model.DownloadStatus
import com.example.model.MediaType
import com.example.model.RepeatMode
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppThemeColor
import com.example.util.AppLocaleConfig
import com.example.util.formatDuration
import com.example.util.formatFileSize
import com.example.util.formatSignedDeltaSeconds
import com.example.util.formatSpeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DrishyaUtilsTest {
    @Test
    fun formatDuration_formatsMinutesAndHoursInBengali() {
        assertEquals("০০:০০", formatDuration(0L))
        assertEquals("০১:০৫", formatDuration(65_000L))
        assertEquals("১:০১:০১", formatDuration(3_661_000L))
    }

    @Test
    fun formatFileSize_formatsBytesAndMegabytesInBengali() {
        assertEquals("০ B", formatFileSize(0L))
        assertEquals("১.০ MB", formatFileSize(1024L * 1024L))
    }

    @Test
    fun formatSpeed_formatsCleanSpeedLabelsInBengali() {
        assertEquals("১.০x", formatSpeed(1.0f))
        assertEquals("১.৫x", formatSpeed(1.5f))
        assertEquals("১.২৫x", formatSpeed(1.25f))
    }

    @Test
    fun formatSignedDelta_formatsSeekOffsetInBengali() {
        assertEquals("+১০ সে.", formatSignedDeltaSeconds(10_000L))
        assertEquals("-১০ সে.", formatSignedDeltaSeconds(-10_000L))
    }

    @Test
    fun formatUtils_switchBetweenBengaliAndEnglishDigits() {
        val prev = AppLocaleConfig.useBengaliDigits
        try {
            AppLocaleConfig.useBengaliDigits = false
            assertEquals("01:05", formatDuration(65_000L))
            assertEquals("1.0 MB", formatFileSize(1024L * 1024L))
            assertEquals("+10s", formatSignedDeltaSeconds(10_000L))
            assertEquals("1.5x", formatSpeed(1.5f))
        } finally {
            AppLocaleConfig.useBengaliDigits = prev
        }
    }

    @Test
    fun extractHttpUrl_parsesDirectAndSharedUrls() {
        assertEquals(
            "https://example.com/media/song.mp3",
            MediaDownloader.extractHttpUrl("https://example.com/media/song.mp3"),
        )
        assertEquals(
            "http://cdn.example.org/video.mp4?id=42",
            MediaDownloader.extractHttpUrl("এই ভিডিওটি দেখুন (http://cdn.example.org/video.mp4?id=42)."),
        )
        assertNull(MediaDownloader.extractHttpUrl("ftp://example.com/file.mp4"))
        assertNull(MediaDownloader.extractHttpUrl("   "))
        assertNull(MediaDownloader.extractHttpUrl(null))
    }

    @Test
    fun linkLiftEngine_stripsTrackingAndDetectsPlatforms() {
        assertEquals(
            "https://youtu.be/dQw4w9WgXcQ",
            LinkLiftEngine.sanitizeSharedUrl("Watch: https://youtu.be/dQw4w9WgXcQ?si=abc123&utm_source=share"),
        )
        assertEquals(
            "https://www.instagram.com/reel/XYZ123/",
            LinkLiftEngine.sanitizeSharedUrl("https://www.instagram.com/reel/XYZ123/?igsh=MTR0"),
        )
        assertEquals(LinkPlatform.YOUTUBE, LinkLiftEngine.detectPlatform("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals(LinkPlatform.INSTAGRAM, LinkLiftEngine.detectPlatform("https://www.instagram.com/reel/XYZ123/"))
        assertEquals(LinkPlatform.DIRECT_MEDIA, LinkLiftEngine.detectPlatform("https://cdn.example.com/clip.mp4"))
    }

    @Test
    fun linkLiftEngine_extractsOpenGraphMediaFromHtml() {
        val html = """
            <html>
              <head>
                <meta property="og:title" content="Sample &amp; Clip" />
                <meta property="og:video:secure_url" content="/media/demo.mp4?token=1&amp;hd=1" />
              </head>
            </html>
        """.trimIndent()
        val probe = LinkLiftEngine.extractMediaCandidatesFromHtml(html, "https://example.com/watch")
        assertEquals("Sample & Clip", probe.pageTitle)
        assertEquals(listOf("https://example.com/media/demo.mp4?token=1&hd=1"), probe.mediaUrls)
    }

    @Test
    fun repeatAndDownloadAndThemeEnums_haveExpectedStates() {
        assertEquals(listOf(RepeatMode.OFF, RepeatMode.ALL, RepeatMode.ONE), RepeatMode.entries)
        assertEquals(
            listOf(
                DownloadStatus.PENDING,
                DownloadStatus.RUNNING,
                DownloadStatus.PAUSED,
                DownloadStatus.SUCCESSFUL,
                DownloadStatus.FAILED,
                DownloadStatus.CANCELLED,
            ),
            DownloadStatus.entries,
        )
        assertEquals(5, AppThemeColor.entries.size)
        assertEquals(listOf(AppLanguage.BENGALI, AppLanguage.ENGLISH), AppLanguage.entries)
    }

    @Test
    fun linkLiftEngine_infersQualityAndDetectsDrm() {
        assertEquals(
            "1080p HD",
            LinkLiftEngine.inferQualityLabel("https://cdn.example.com/video_1080p.mp4", MediaType.VIDEO, "video/mp4"),
        )
        assertEquals(
            "720p HD",
            LinkLiftEngine.inferQualityLabel("https://cdn.example.com/stream_720p.mp4", MediaType.VIDEO, "video/mp4"),
        )
        assertEquals(
            "অডিও (MP3)",
            LinkLiftEngine.inferQualityLabel("https://cdn.example.com/track.mp3", MediaType.AUDIO, "audio/mpeg"),
        )
        assertTrue(LinkLiftEngine.isDrmOrLoginProtected("""{"keySystem":"com.widevine.alpha"}"""))
        assertFalse(LinkLiftEngine.isDrmOrLoginProtected("""<html><video src="demo.mp4"/></html>"""))
    }

    @Test
    fun liveTvRepository_matchesCategoriesAndFavorites() {
        val bdNews = LiveTvChannel(
            id = "ch1",
            name = "Test News",
            streamUrl = "https://example.invalid/live.m3u8",
            category = "বাংলাদেশ • সংবাদ",
        )
        val sports = LiveTvChannel(
            id = "ch2",
            name = "Test Sports",
            streamUrl = "https://example.invalid/sports.m3u8",
            category = "খেলা",
        )
        assertTrue(LiveTvRepository.matchesCategory(bdNews, LiveTvCategory.ALL, emptySet()))
        assertTrue(LiveTvRepository.matchesCategory(bdNews, LiveTvCategory.BANGLADESH, emptySet()))
        assertTrue(LiveTvRepository.matchesCategory(bdNews, LiveTvCategory.NEWS, emptySet()))
        assertFalse(LiveTvRepository.matchesCategory(bdNews, LiveTvCategory.SPORTS, emptySet()))
        assertTrue(LiveTvRepository.matchesCategory(sports, LiveTvCategory.SPORTS, emptySet()))
        assertTrue(LiveTvRepository.matchesCategory(bdNews, LiveTvCategory.FAVORITES, setOf("ch1")))
        assertFalse(LiveTvRepository.matchesCategory(sports, LiveTvCategory.FAVORITES, setOf("ch1")))
    }

    @Test
    fun recommendationEngine_returnsEmptyWhenNoHistoryOrFavorites() {
        assertTrue(RecommendationEngine.suggestForYou(emptyList(), emptyList(), emptySet()).isEmpty())
    }
}
