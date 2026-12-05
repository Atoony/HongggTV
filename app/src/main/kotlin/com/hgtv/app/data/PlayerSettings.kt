package com.hgtv.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 弹幕渲染档位（票22 Q1-A/Q4-A：全局一份，默认=票19 硬编码现状值）。
 * 枚举 name 即存储串；未知串（未来版本新档）回落默认，不崩不脏。
 */
enum class DanmakuFontTier(val label: String, val sp: Float) {
    SMALL("小", 12f), STANDARD("标准", 15f), LARGE("大", 19f);

    companion object {
        val DEFAULT = STANDARD
        fun fromStored(s: String?): DanmakuFontTier = entries.firstOrNull { it.name == s } ?: DEFAULT
    }
}

enum class DanmakuAlphaTier(val label: String, val alphaPct: Float) {
    LIGHT("淡", 0.50f), MEDIUM("中", 0.75f), FULL("浓", 1f);

    companion object {
        val DEFAULT = FULL
        fun fromStored(s: String?): DanmakuAlphaTier = entries.firstOrNull { it.name == s } ?: DEFAULT
    }
}

enum class DanmakuAreaTier(val label: String, val factor: Float) {
    QUARTER("¼屏", 0.25f), HALF("½屏", 0.5f), THREE_QUARTERS("¾屏", 0.75f), FULL("全屏", 1f);

    companion object {
        val DEFAULT = HALF
        fun fromStored(s: String?): DanmakuAreaTier = entries.firstOrNull { it.name == s } ?: DEFAULT
    }
}

enum class DanmakuSpeedTier(val label: String, val crossMs: Long) {
    SLOW("慢", 12_000L), STANDARD("标准", 8_000L), FAST("快", 5_000L);

    companion object {
        val DEFAULT = STANDARD
        fun fromStored(s: String?): DanmakuSpeedTier = entries.firstOrNull { it.name == s } ?: DEFAULT
    }
}

private val Context.playerSettingsDataStore by preferencesDataStore(name = "player_settings")

/** 播放器设置（SPEC §3.4 态2'）：自动连播/倍速/弹幕及其渲染档位持久化，跨会话生效。 */
class PlayerSettingsStore(private val context: Context) {

    companion object {
        private val AUTO_NEXT = booleanPreferencesKey("auto_next")
        const val AUTO_NEXT_DEFAULT = true

        private val SPEED = floatPreferencesKey("playback_speed")
        const val SPEED_DEFAULT = 1.0f

        /** 票19：弹幕默认开（两轮拍板 Q5-A）。 */
        private val DANMAKU = booleanPreferencesKey("danmaku")
        const val DANMAKU_DEFAULT = true

        // 票22：弹幕渲染四项（string enum，与 danmaku/speed 键同构；默认=票19 现状档）
        private val DANMAKU_FONT = stringPreferencesKey("danmaku_font")
        private val DANMAKU_ALPHA = stringPreferencesKey("danmaku_alpha")
        private val DANMAKU_AREA = stringPreferencesKey("danmaku_area")
        private val DANMAKU_SPEED = stringPreferencesKey("danmaku_speed")
    }

    val autoNext: Flow<Boolean> = context.playerSettingsDataStore.data.map { prefs ->
        prefs[AUTO_NEXT] ?: AUTO_NEXT_DEFAULT
    }

    suspend fun setAutoNext(value: Boolean) {
        context.playerSettingsDataStore.edit { it[AUTO_NEXT] = value }
    }

    val speed: Flow<Float> = context.playerSettingsDataStore.data.map { prefs ->
        prefs[SPEED] ?: SPEED_DEFAULT
    }

    suspend fun setSpeed(value: Float) {
        context.playerSettingsDataStore.edit { it[SPEED] = value }
    }

    val danmaku: Flow<Boolean> = context.playerSettingsDataStore.data.map { prefs ->
        prefs[DANMAKU] ?: DANMAKU_DEFAULT
    }

    suspend fun setDanmaku(value: Boolean) {
        context.playerSettingsDataStore.edit { it[DANMAKU] = value }
    }

    val danmakuFont: Flow<DanmakuFontTier> = context.playerSettingsDataStore.data.map { prefs ->
        DanmakuFontTier.fromStored(prefs[DANMAKU_FONT])
    }

    suspend fun setDanmakuFont(value: DanmakuFontTier) {
        context.playerSettingsDataStore.edit { it[DANMAKU_FONT] = value.name }
    }

    val danmakuAlpha: Flow<DanmakuAlphaTier> = context.playerSettingsDataStore.data.map { prefs ->
        DanmakuAlphaTier.fromStored(prefs[DANMAKU_ALPHA])
    }

    suspend fun setDanmakuAlpha(value: DanmakuAlphaTier) {
        context.playerSettingsDataStore.edit { it[DANMAKU_ALPHA] = value.name }
    }

    val danmakuArea: Flow<DanmakuAreaTier> = context.playerSettingsDataStore.data.map { prefs ->
        DanmakuAreaTier.fromStored(prefs[DANMAKU_AREA])
    }

    suspend fun setDanmakuArea(value: DanmakuAreaTier) {
        context.playerSettingsDataStore.edit { it[DANMAKU_AREA] = value.name }
    }

    val danmakuSpeed: Flow<DanmakuSpeedTier> = context.playerSettingsDataStore.data.map { prefs ->
        DanmakuSpeedTier.fromStored(prefs[DANMAKU_SPEED])
    }

    suspend fun setDanmakuSpeed(value: DanmakuSpeedTier) {
        context.playerSettingsDataStore.edit { it[DANMAKU_SPEED] = value.name }
    }
}
