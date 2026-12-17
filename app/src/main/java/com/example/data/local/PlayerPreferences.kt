package com.example.data.local

import android.content.Context
import com.example.model.DecoderMode
import java.security.MessageDigest

class PlayerPreferences(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("drishya_player_settings", Context.MODE_PRIVATE)

    fun getDecoderMode(): DecoderMode {
        val raw = prefs.getString(KEY_DECODER_MODE, DecoderMode.AUTO.name)
        return DecoderMode.entries.firstOrNull { it.name == raw } ?: DecoderMode.AUTO
    }

    fun setDecoderMode(mode: DecoderMode) {
        prefs.edit().putString(KEY_DECODER_MODE, mode.name).apply()
    }

    fun getSubtitleFontSize(): Int = prefs.getInt(KEY_SUB_SIZE, 18).coerceIn(12, 34)

    fun setSubtitleFontSize(size: Int) {
        prefs.edit().putInt(KEY_SUB_SIZE, size.coerceIn(12, 34)).apply()
    }

    fun getSubtitleColorRgb(): Int = prefs.getInt(KEY_SUB_COLOR, 0xFFFFFF)

    fun setSubtitleColorRgb(rgb: Int) {
        prefs.edit().putInt(KEY_SUB_COLOR, rgb and 0xFFFFFF).apply()
    }

    fun isEqualizerEnabled(): Boolean = prefs.getBoolean(KEY_EQ_ENABLED, false)

    fun setEqualizerEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EQ_ENABLED, enabled).apply()
    }

    fun getEqualizerPresetIndex(): Int = prefs.getInt(KEY_EQ_PRESET, 0)

    fun setEqualizerPresetIndex(index: Int) {
        prefs.edit().putInt(KEY_EQ_PRESET, index).apply()
    }

    fun getVolumeBoostPercent(): Int = prefs.getInt(KEY_VOLUME_BOOST, 100).coerceIn(0, 200)

    fun setVolumeBoostPercent(percent: Int) {
        prefs.edit().putInt(KEY_VOLUME_BOOST, percent.coerceIn(0, 200)).apply()
    }

    fun hasPrivatePin(): Boolean = !prefs.getString(KEY_PRIVATE_PIN_HASH, null).isNullOrBlank()

    fun savePrivatePin(pin: String) {
        prefs.edit().putString(KEY_PRIVATE_PIN_HASH, sha256(pin)).apply()
    }

    fun verifyPrivatePin(pin: String): Boolean {
        val stored = prefs.getString(KEY_PRIVATE_PIN_HASH, null) ?: return false
        return stored == sha256(pin)
    }

    fun isShuffleEnabled(): Boolean = prefs.getBoolean(KEY_SHUFFLE_ENABLED, false)

    fun setShuffleEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHUFFLE_ENABLED, enabled).apply()
    }

    fun getRepeatMode(): com.example.model.RepeatMode {
        val raw = prefs.getString(KEY_REPEAT_MODE, com.example.model.RepeatMode.OFF.name)
        return com.example.model.RepeatMode.entries.firstOrNull { it.name == raw }
            ?: com.example.model.RepeatMode.OFF
    }

    fun setRepeatMode(mode: com.example.model.RepeatMode) {
        prefs.edit().putString(KEY_REPEAT_MODE, mode.name).apply()
    }

    fun isEyeComfortEnabled(): Boolean = prefs.getBoolean(KEY_EYE_COMFORT_ENABLED, false)

    fun setEyeComfortEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EYE_COMFORT_ENABLED, enabled).apply()
    }

    fun getEyeComfortIntensity(): Float =
        prefs.getFloat(KEY_EYE_COMFORT_LEVEL, 0.38f).coerceIn(0.15f, 0.75f)

    fun setEyeComfortIntensity(level: Float) {
        prefs.edit().putFloat(KEY_EYE_COMFORT_LEVEL, level.coerceIn(0.15f, 0.75f)).apply()
    }

    fun hasKidsPin(): Boolean = !prefs.getString(KEY_KIDS_PIN_HASH, null).isNullOrBlank()

    fun saveKidsPin(pin: String) {
        prefs.edit().putString(KEY_KIDS_PIN_HASH, sha256(pin)).apply()
    }

    fun verifyKidsPin(pin: String): Boolean {
        val stored = prefs.getString(KEY_KIDS_PIN_HASH, null) ?: return false
        return stored == sha256(pin)
    }

    fun getThemeColor(): com.example.ui.theme.AppThemeColor {
        val raw = prefs.getString(KEY_THEME_COLOR, com.example.ui.theme.AppThemeColor.AMBER.name)
        return com.example.ui.theme.AppThemeColor.entries.firstOrNull { it.name == raw }
            ?: com.example.ui.theme.AppThemeColor.AMBER
    }

    fun setThemeColor(color: com.example.ui.theme.AppThemeColor) {
        prefs.edit().putString(KEY_THEME_COLOR, color.name).apply()
    }

    fun getAppLanguage(): com.example.ui.theme.AppLanguage {
        val raw = prefs.getString(KEY_APP_LANGUAGE, com.example.ui.theme.AppLanguage.BENGALI.name)
        return com.example.ui.theme.AppLanguage.entries.firstOrNull { it.name == raw }
            ?: com.example.ui.theme.AppLanguage.BENGALI
    }

    fun setAppLanguage(language: com.example.ui.theme.AppLanguage) {
        prefs.edit().putString(KEY_APP_LANGUAGE, language.name).apply()
    }

    fun hasCompletedOnboarding(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingCompleted(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply()
    }

    fun isRecommendationsEnabled(): Boolean = prefs.getBoolean(KEY_FOR_YOU_ENABLED, true)

    fun setRecommendationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOR_YOU_ENABLED, enabled).apply()
    }

    fun getFavoriteChannelIds(): Set<String> =
        prefs.getStringSet(KEY_FAV_TV_CHANNELS, emptySet())?.toSet() ?: emptySet()

    fun toggleFavoriteChannelId(channelId: String): Set<String> {
        val next = getFavoriteChannelIds().toMutableSet()
        if (!next.add(channelId)) {
            next.remove(channelId)
        }
        prefs.edit().putStringSet(KEY_FAV_TV_CHANNELS, next).apply()
        return next
    }

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_DECODER_MODE = "decoder_mode"
        private const val KEY_SUB_SIZE = "subtitle_font_size"
        private const val KEY_SUB_COLOR = "subtitle_color_rgb"
        private const val KEY_EQ_ENABLED = "eq_enabled"
        private const val KEY_EQ_PRESET = "eq_preset"
        private const val KEY_VOLUME_BOOST = "volume_boost_percent"
        private const val KEY_PRIVATE_PIN_HASH = "private_pin_hash"
        private const val KEY_SHUFFLE_ENABLED = "shuffle_enabled"
        private const val KEY_REPEAT_MODE = "repeat_mode"
        private const val KEY_EYE_COMFORT_ENABLED = "eye_comfort_enabled"
        private const val KEY_EYE_COMFORT_LEVEL = "eye_comfort_level"
        private const val KEY_KIDS_PIN_HASH = "kids_pin_hash"
        private const val KEY_THEME_COLOR = "theme_color"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_FOR_YOU_ENABLED = "for_you_enabled"
        private const val KEY_FAV_TV_CHANNELS = "fav_tv_channels"
    }
}
