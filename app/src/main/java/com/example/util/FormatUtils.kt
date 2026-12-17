package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AppLocaleConfig {
    @Volatile
    var useBengaliDigits: Boolean = true
}

private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun String.toBengaliDigits(): String {
    if (!AppLocaleConfig.useBengaliDigits) return this
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') {
            sb.append(bengaliDigits[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

fun Int.toBengali(): String = toString().toBengaliDigits()

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00".toBengaliDigits()
    val totalSeconds = ms / 1000L
    val seconds = totalSeconds % 60L
    val minutes = (totalSeconds / 60L) % 60L
    val hours = totalSeconds / 3600L
    val formatted = if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
    return formatted.toBengaliDigits()
}

fun formatSignedDeltaSeconds(deltaMs: Long): String {
    val sign = if (deltaMs >= 0L) "+" else "-"
    val absSeconds = kotlin.math.abs(deltaMs) / 1000L
    val minutes = absSeconds / 60L
    val seconds = absSeconds % 60L
    val unit = if (AppLocaleConfig.useBengaliDigits) " সে." else "s"
    val body = if (minutes > 0L) {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    } else {
        "${seconds}$unit"
    }
    return (sign + body).toBengaliDigits()
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B".toBengaliDigits()
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    val raw = when {
        bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
        bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
        bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
        else -> "$bytes B"
    }
    return raw.toBengaliDigits()
}

fun formatDateSec(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    val locale = if (AppLocaleConfig.useBengaliDigits) Locale.forLanguageTag("bn-BD") else Locale.US
    val formatter = SimpleDateFormat("dd MMM yyyy", locale)
    return formatter.format(Date(epochSeconds * 1000L)).toBengaliDigits()
}

fun formatSpeed(speed: Float): String {
    val num = if (speed % 1f == 0f) {
        "${speed.toInt()}.0"
    } else {
        String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.')
    }
    return "${num}x".toBengaliDigits()
}
