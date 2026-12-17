package com.example.data.downloader

import android.webkit.MimeTypeMap
import com.example.model.MediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

enum class LinkPlatform(val label: String) {
    DIRECT_MEDIA("ডাইরেক্ট লিংক"),
    YOUTUBE("YouTube"),
    INSTAGRAM("Instagram"),
    FACEBOOK("Facebook"),
    WEB_PAGE("ওয়েব লিংক"),
}

data class LinkQualityVariant(
    val id: String,
    val label: String,
    val url: String,
    val mimeType: String,
    val mediaType: MediaType,
    val contentLengthBytes: Long = 0L,
)

data class LinkPreview(
    val originalUrl: String,
    val resolvedUrl: String,
    val title: String,
    val mimeType: String,
    val mediaType: MediaType,
    val contentLengthBytes: Long,
    val platform: LinkPlatform,
    val variants: List<LinkQualityVariant> = emptyList(),
)

data class HtmlMediaProbe(
    val pageTitle: String?,
    val mediaUrls: List<String>,
)

sealed interface LinkAnalysisResult {
    data class Ready(val preview: LinkPreview) : LinkAnalysisResult
    data class RequiresExternalEngine(
        val platform: LinkPlatform,
        val cleanedUrl: String,
        val pageTitle: String?,
        val message: String,
    ) : LinkAnalysisResult
    data class Error(val message: String) : LinkAnalysisResult
}

/**
 * LinkLift-inspired URL parser, tracking-param sanitizer, and OkHttp stream analyzer.
 * Adapted for NX প্লেয়ার under the MIT License (Copyright (c) 2026 RajnishOne).
 */
object LinkLiftEngine {

    private val urlRegex = Regex("https?://[^\\s\"'<>]+", RegexOption.IGNORE_CASE)
    private val trackingParams = setOf(
        "si",
        "igsh",
        "igshid",
        "fbclid",
        "feature",
        "ref",
        "ref_src",
    )
    private val audioExtensions = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "wma")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp", "ts", "m4v")
    private val qualityRegex = Regex("(2160p|1440p|1080p|720p|480p|360p|240p|144p|4k|uhd|fhd|hd|sd)", RegexOption.IGNORE_CASE)

    private val metaTagPatterns = listOf(
        Regex("""<meta[^>]+property=["']og:video:secure_url["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:video:secure_url["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+property=["']og:video:url["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:video:url["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+property=["']og:video["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:video["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+property=["']og:audio["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+name=["']twitter:player:stream["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<(?:video|audio|source)[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
    )
    private val ogTitleRegex = Regex(
        """<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val htmlTitleRegex = Regex(
        """<title[^>]*>([^<]+)</title>""",
        RegexOption.IGNORE_CASE,
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun sanitizeSharedUrl(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val match = urlRegex.find(rawText.trim()) ?: return null
        val rawUrl = match.value.trimEnd('.', ',', ';', ')', ']')
        return stripTrackingParams(rawUrl)
    }

    fun stripTrackingParams(url: String): String {
        val qIdx = url.indexOf('?')
        if (qIdx < 0) return url
        val base = url.substring(0, qIdx)
        val query = url.substring(qIdx + 1)
        if (query.isBlank()) return base

        val kept = query.split('&').filter { part ->
            if (part.isBlank()) return@filter false
            val key = part.substringBefore('=').lowercase()
            !key.startsWith("utm_") && key !in trackingParams
        }
        return if (kept.isEmpty()) base else "$base?${kept.joinToString("&")}"
    }

    fun detectPlatform(url: String): LinkPlatform {
        val host = runCatching { URI(url).host.orEmpty().lowercase() }.getOrDefault("")
        return when {
            host.contains("youtube.com") || host.contains("youtu.be") -> LinkPlatform.YOUTUBE
            host.contains("instagram.com") || host.contains("instagr.am") -> LinkPlatform.INSTAGRAM
            host.contains("facebook.com") || host.contains("fb.watch") || host.contains("fb.com") ->
                LinkPlatform.FACEBOOK
            hasDirectMediaExtension(url) -> LinkPlatform.DIRECT_MEDIA
            else -> LinkPlatform.WEB_PAGE
        }
    }

    fun hasDirectMediaExtension(url: String): Boolean {
        val cleanPath = url.substringBefore('?').substringBefore('#').lowercase()
        val ext = cleanPath.substringAfterLast('.', "")
        return ext in videoExtensions || ext in audioExtensions
    }

    fun isDrmOrLoginProtected(html: String): Boolean {
        val lower = html.lowercase()
        return lower.contains("com.widevine.alpha") ||
            lower.contains("org.w3.clearkey") ||
            lower.contains("media-drm") ||
            lower.contains("fairplay") ||
            lower.contains("encrypted-media")
    }

    fun inferQualityLabel(url: String, mediaType: MediaType, mimeType: String): String {
        if (mediaType == MediaType.AUDIO) {
            val ext = url.substringBefore('?').substringAfterLast('.', "").uppercase()
            return if (ext in listOf("MP3", "M4A", "AAC", "FLAC", "OPUS", "OGG")) {
                "অডিও ($ext)"
            } else {
                "অডিও (${mimeType.substringAfter('/').uppercase()})"
            }
        }
        val tag = qualityRegex.find(url)?.groupValues?.getOrNull(1)?.uppercase()
        return when (tag) {
            "2160P", "4K", "UHD" -> "4K (2160p)"
            "1440P" -> "2K (1440p)"
            "1080P", "FHD" -> "1080p HD"
            "720P", "HD" -> "720p HD"
            "480P", "SD" -> "480p"
            "360P" -> "360p"
            "240P" -> "240p"
            "144P" -> "144p"
            else -> "মূল কোয়ালিটি"
        }
    }

    fun extractMediaCandidatesFromHtml(html: String, baseUrl: String?): HtmlMediaProbe {
        val rawTitle = ogTitleRegex.find(html)?.groupValues?.getOrNull(1)
            ?: htmlTitleRegex.find(html)?.groupValues?.getOrNull(1)
        val cleanTitle = rawTitle?.let(::unescapeHtml)?.trim()?.takeIf { it.isNotBlank() }

        val candidates = LinkedHashSet<String>()
        val baseUri = baseUrl?.let { runCatching { URI(it) }.getOrNull() }

        for (pattern in metaTagPatterns) {
            pattern.findAll(html).forEach { match ->
                val raw = match.groupValues.getOrNull(1)?.let(::unescapeHtml)?.trim().orEmpty()
                if (raw.isBlank() || raw.startsWith("data:", ignoreCase = true)) return@forEach
                val resolved = resolveUrl(baseUri, raw)
                if (resolved != null && (resolved.startsWith("http://") || resolved.startsWith("https://"))) {
                    val lower = resolved.substringBefore('?').lowercase()
                    if (!lower.endsWith(".html") && !lower.endsWith(".htm") && !lower.endsWith(".m3u8")) {
                        candidates.add(resolved)
                    }
                }
            }
        }

        return HtmlMediaProbe(
            pageTitle = cleanTitle,
            mediaUrls = candidates.toList(),
        )
    }

    suspend fun analyzeLink(rawInput: String): LinkAnalysisResult = withContext(Dispatchers.IO) {
        val cleanUrl = sanitizeSharedUrl(rawInput)
            ?: return@withContext LinkAnalysisResult.Error("সঠিক http:// বা https:// লিংক দিন")

        val platform = detectPlatform(cleanUrl)

        val headResult = runCatching { probeHead(cleanUrl) }.getOrNull()
        if (headResult != null && isPlayableContentType(headResult.mimeType, headResult.resolvedUrl)) {
            return@withContext LinkAnalysisResult.Ready(
                buildPreview(
                    originalUrl = cleanUrl,
                    resolvedUrl = headResult.resolvedUrl,
                    mimeType = headResult.mimeType,
                    disposition = headResult.contentDisposition,
                    contentLength = headResult.contentLength,
                    platform = if (platform == LinkPlatform.WEB_PAGE) LinkPlatform.DIRECT_MEDIA else platform,
                ),
            )
        }

        val getProbe = runCatching { probePartialGet(cleanUrl) }.getOrNull()
            ?: return@withContext buildFallbackOrNetworkError(cleanUrl, platform)

        if (isPlayableContentType(getProbe.mimeType, getProbe.resolvedUrl)) {
            return@withContext LinkAnalysisResult.Ready(
                buildPreview(
                    originalUrl = cleanUrl,
                    resolvedUrl = getProbe.resolvedUrl,
                    mimeType = getProbe.mimeType,
                    disposition = getProbe.contentDisposition,
                    contentLength = getProbe.contentLength,
                    platform = if (platform == LinkPlatform.WEB_PAGE) LinkPlatform.DIRECT_MEDIA else platform,
                ),
            )
        }

        val htmlText = getProbe.snippetText
        if (!htmlText.isNullOrBlank()) {
            if (isDrmOrLoginProtected(htmlText)) {
                return@withContext LinkAnalysisResult.Error(
                    "এই স্ট্রিমটি DRM-সুরক্ষিত। নীতি অনুযায়ী DRM বা লগইন-সুরক্ষিত ভিডিও বাইপাস করা হয় না।",
                )
            }

            val extracted = extractMediaCandidatesFromHtml(htmlText, getProbe.resolvedUrl)
            val variants = ArrayList<LinkQualityVariant>()
            var primaryProbe: HttpProbe? = null
            var primaryMime = ""

            for ((idx, candidate) in extracted.mediaUrls.take(6).withIndex()) {
                val candHead = runCatching { probeHead(candidate) }.getOrNull()
                val candMime = candHead?.mimeType?.ifBlank { inferMimeFromUrl(candidate) }
                    ?: inferMimeFromUrl(candidate)
                if (isPlayableContentType(candMime, candidate)) {
                    val resolvedCand = candHead?.resolvedUrl ?: candidate
                    val effectiveMime = candMime.ifBlank { inferMimeFromUrl(resolvedCand).ifBlank { "video/mp4" } }
                    val mediaType = if (effectiveMime.startsWith("audio/") ||
                        resolvedCand.substringBefore('?').substringAfterLast('.', "").lowercase() in audioExtensions
                    ) MediaType.AUDIO else MediaType.VIDEO
                    val label = inferQualityLabel(resolvedCand, mediaType, effectiveMime)
                    variants += LinkQualityVariant(
                        id = "var_$idx",
                        label = label,
                        url = resolvedCand,
                        mimeType = effectiveMime,
                        mediaType = mediaType,
                        contentLengthBytes = (candHead?.contentLength ?: 0L).coerceAtLeast(0L),
                    )
                    if (primaryProbe == null) {
                        primaryProbe = candHead ?: HttpProbe(resolvedCand, effectiveMime, null, -1L)
                        primaryMime = effectiveMime
                    }
                }
            }

            if (variants.isNotEmpty() && primaryProbe != null) {
                val basePreview = buildPreview(
                    originalUrl = cleanUrl,
                    resolvedUrl = primaryProbe.resolvedUrl,
                    mimeType = primaryMime,
                    disposition = primaryProbe.contentDisposition,
                    contentLength = primaryProbe.contentLength,
                    platform = platform,
                    preferredTitle = extracted.pageTitle,
                )
                return@withContext LinkAnalysisResult.Ready(
                    basePreview.copy(variants = variants.distinctBy { it.url }),
                )
            }

            if (platform == LinkPlatform.YOUTUBE || platform == LinkPlatform.INSTAGRAM || platform == LinkPlatform.FACEBOOK) {
                return@withContext LinkAnalysisResult.RequiresExternalEngine(
                    platform = platform,
                    cleanedUrl = cleanUrl,
                    pageTitle = extracted.pageTitle,
                    message = "${platform.label} পেজে সরাসরি ডাউনলোডযোগ্য পাবলিক MP4/M4A স্ট্রিম পাওয়া যায়নি। Android অ্যাপে Chaquopy/yt-dlp সাবমডিউল না থাকায় সুরক্ষিত বা ডাইনামিক JS স্ট্রিম নামানো যায় না; সরাসরি পাবলিক .mp4/.mp3/.m4a লিংক ব্যবহার করুন।",
                )
            }

            return@withContext LinkAnalysisResult.Error("এই ওয়েব পেজে সরাসরি ভিডিও বা অডিও ফাইলের লিংক পাওয়া যায়নি")
        }

        buildFallbackOrNetworkError(cleanUrl, platform)
    }

    private fun buildFallbackOrNetworkError(cleanUrl: String, platform: LinkPlatform): LinkAnalysisResult {
        if (platform == LinkPlatform.YOUTUBE || platform == LinkPlatform.INSTAGRAM || platform == LinkPlatform.FACEBOOK) {
            return LinkAnalysisResult.RequiresExternalEngine(
                platform = platform,
                cleanedUrl = cleanUrl,
                pageTitle = null,
                message = "${platform.label} থেকে সরাসরি স্ট্রিম আনতে ডাইনামিক এক্সট্র্যাক্টর (yt-dlp/JS runtime) প্রয়োজন। লগইন বা DRM সুরক্ষা বাইপাস করা হয় না; সরাসরি পাবলিক মিডিয়া লিংক দিলে দ্রুত ডাউনলোড করা যাবে।",
            )
        }
        return LinkAnalysisResult.Error("লিংকটি পরীক্ষা করা যায়নি — ইন্টারনেট সংযোগ বা লিংকটি দেখুন")
    }

    private data class HttpProbe(
        val resolvedUrl: String,
        val mimeType: String,
        val contentDisposition: String?,
        val contentLength: Long,
        val snippetText: String? = null,
    )

    private fun probeHead(url: String): HttpProbe {
        val req = Request.Builder()
            .url(url)
            .head()
            .header("User-Agent", USER_AGENT)
            .build()
        client.newCall(req).execute().use { resp ->
            val mime = resp.header("Content-Type")
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
                .orEmpty()
            val length = resp.header("Content-Length")?.toLongOrNull() ?: -1L
            return HttpProbe(
                resolvedUrl = resp.request.url.toString(),
                mimeType = mime,
                contentDisposition = resp.header("Content-Disposition"),
                contentLength = length,
            )
        }
    }

    private fun probePartialGet(url: String): HttpProbe {
        val req = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", USER_AGENT)
            .header("Range", "bytes=0-196607")
            .build()
        client.newCall(req).execute().use { resp ->
            val mime = resp.header("Content-Type")
                ?.substringBefore(';')
                ?.trim()
                ?.lowercase()
                .orEmpty()
            val length = resp.header("Content-Length")?.toLongOrNull() ?: -1L
            val isHtmlOrText = mime.contains("html") || mime.startsWith("text/")
            val snippet = if (isHtmlOrText) {
                val bytes = resp.body?.source()?.let { src ->
                    val maxBytes = 200_000L
                    src.request(maxBytes)
                    src.buffer.readByteArray(minOf(src.buffer.size, maxBytes))
                }
                bytes?.toString(Charsets.UTF_8)
            } else {
                null
            }
            return HttpProbe(
                resolvedUrl = resp.request.url.toString(),
                mimeType = mime,
                contentDisposition = resp.header("Content-Disposition"),
                contentLength = length,
                snippetText = snippet,
            )
        }
    }

    private fun isPlayableContentType(mimeType: String, url: String): Boolean {
        if (mimeType.startsWith("video/") || mimeType.startsWith("audio/")) return true
        if ((mimeType == "application/octet-stream" || mimeType.isBlank()) && hasDirectMediaExtension(url)) {
            return true
        }
        return false
    }

    private fun inferMimeFromUrl(url: String): String {
        val ext = url.substringBefore('?').substringBefore('#').substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: if (ext in audioExtensions) "audio/mpeg" else if (ext in videoExtensions) "video/mp4" else ""
    }

    private fun buildPreview(
        originalUrl: String,
        resolvedUrl: String,
        mimeType: String,
        disposition: String?,
        contentLength: Long,
        platform: LinkPlatform,
        preferredTitle: String? = null,
    ): LinkPreview {
        val effectiveMime = mimeType.ifBlank { inferMimeFromUrl(resolvedUrl).ifBlank { "video/mp4" } }
        val isAudio = effectiveMime.startsWith("audio/") ||
            resolvedUrl.substringBefore('?').substringAfterLast('.', "").lowercase() in audioExtensions
        val extFromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(effectiveMime)
            ?: if (isAudio) "m4a" else "mp4"

        val dispName = parseContentDispositionFilename(disposition)
        val urlSegment = resolvedUrl.substringBefore('?').substringAfterLast('/').takeIf { it.isNotBlank() }
        val rawTitle = dispName ?: preferredTitle ?: urlSegment ?: "nx_media_${System.currentTimeMillis()}"
        val sanitized = rawTitle.replace(Regex("[^\\p{L}\\p{N}._-]"), "_").trim('_').take(80)
        val finalName = when {
            sanitized.isBlank() -> "nx_media_${System.currentTimeMillis()}.$extFromMime"
            sanitized.contains('.') -> sanitized
            else -> "$sanitized.$extFromMime"
        }

        val mediaType = if (isAudio) MediaType.AUDIO else MediaType.VIDEO
        val defaultVariant = LinkQualityVariant(
            id = "default",
            label = inferQualityLabel(resolvedUrl, mediaType, effectiveMime),
            url = resolvedUrl,
            mimeType = effectiveMime,
            mediaType = mediaType,
            contentLengthBytes = contentLength.coerceAtLeast(0L),
        )

        return LinkPreview(
            originalUrl = originalUrl,
            resolvedUrl = resolvedUrl,
            title = finalName,
            mimeType = effectiveMime,
            mediaType = mediaType,
            contentLengthBytes = contentLength.coerceAtLeast(0L),
            platform = platform,
            variants = listOf(defaultVariant),
        )
    }

    private fun parseContentDispositionFilename(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val utf8Match = Regex("""filename\*\s*=\s*UTF-8''([^;]+)""", RegexOption.IGNORE_CASE).find(disposition)
        if (utf8Match != null) {
            return runCatching { URLDecoder.decode(utf8Match.groupValues[1], "UTF-8") }.getOrNull()
        }
        val basicMatch = Regex("""filename\s*=\s*"?([^";]+)"?""", RegexOption.IGNORE_CASE).find(disposition)
        return basicMatch?.groupValues?.getOrNull(1)?.trim()
    }

    private fun resolveUrl(baseUri: URI?, candidate: String): String? {
        return runCatching {
            if (baseUri != null) baseUri.resolve(candidate).toString() else candidate
        }.getOrNull()
    }

    private fun unescapeHtml(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
    }

    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
}
