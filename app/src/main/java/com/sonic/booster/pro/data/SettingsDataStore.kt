package com.sonic.booster.pro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sonic.booster.pro.core.AppConstants
import com.sonic.booster.pro.core.AppSettings
import com.sonic.booster.pro.core.BassPreset
import com.sonic.booster.pro.core.GainMode
import com.sonic.booster.pro.core.RepeatModeSetting
import com.sonic.booster.pro.core.ThemeAccent
import com.sonic.booster.pro.core.VisualizerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.sonicDataStore: DataStore<Preferences> by preferencesDataStore(
    name = AppConstants.DATASTORE_NAME
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_ACCENT = stringPreferencesKey("theme_accent")
        val MASTER_GAIN = intPreferencesKey("master_gain_percent")
        val GAIN_MODE = stringPreferencesKey("gain_mode")
        val MAX_DIGITAL_GAIN_LIMIT = intPreferencesKey("max_digital_gain_limit")
        val SOFT_LIMITER = booleanPreferencesKey("soft_limiter_enabled")
        val AUDIO_ENGINE_ENABLED = booleanPreferencesKey("audio_engine_enabled")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val BASS_ENABLED = booleanPreferencesKey("bass_enabled")
        val BASS_STRENGTH = intPreferencesKey("bass_strength")
        val BASS_PRESET = stringPreferencesKey("bass_preset")
        val LOUDNESS_ENABLED = booleanPreferencesKey("loudness_enabled")
        val LOUDNESS_GAIN_MB = intPreferencesKey("loudness_gain_mb")
        val SPATIAL_ENABLED = booleanPreferencesKey("spatial_enabled")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val VISUALIZER_FPS = intPreferencesKey("visualizer_fps")
        val VISUALIZER_PERF_MODE = booleanPreferencesKey("visualizer_perf_mode")
        val SHUFFLE = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val PAUSE_ON_DISCONNECT = booleanPreferencesKey("pause_on_disconnect")
        val AUTO_DUCK = booleanPreferencesKey("auto_duck_on_focus_loss")
    }

    val settingsFlow: Flow<AppSettings> = context.sonicDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs -> prefs.toAppSettings() }

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.sonicDataStore.edit { prefs ->
            val current = prefs.toAppSettings()
            val updated = transform(current)
            prefs[Keys.THEME_ACCENT] = updated.themeAccent.name
            prefs[Keys.MASTER_GAIN] = updated.masterGainPercent.coerceIn(0, AppConstants.ABSOLUTE_MAX_BOOST_PERCENT)
            prefs[Keys.GAIN_MODE] = updated.gainMode.name
            prefs[Keys.MAX_DIGITAL_GAIN_LIMIT] = updated.maxDigitalGainLimitPercent.coerceIn(100, AppConstants.ABSOLUTE_MAX_BOOST_PERCENT)
            prefs[Keys.SOFT_LIMITER] = updated.softLimiterEnabled
            prefs[Keys.AUDIO_ENGINE_ENABLED] = updated.audioEngineEnabled
            prefs[Keys.EQ_ENABLED] = updated.equalizerEnabled
            prefs[Keys.EQ_PRESET] = updated.equalizerPreset
            prefs[Keys.EQ_BANDS_CSV] = updated.customBandGainsDb.joinToString(",") { "%.2f".format(it) }
            prefs[Keys.BASS_ENABLED] = updated.bassBoostEnabled
            prefs[Keys.BASS_STRENGTH] = updated.bassStrength.coerceIn(0, AppConstants.BASS_STRENGTH_MAX)
            prefs[Keys.BASS_PRESET] = updated.bassPreset.name
            prefs[Keys.LOUDNESS_ENABLED] = updated.loudnessEnabled
            prefs[Keys.LOUDNESS_GAIN_MB] = updated.loudnessGainMb.coerceIn(0, AppConstants.MAX_LOUDNESS_MB)
            prefs[Keys.SPATIAL_ENABLED] = updated.spatialEnhancementEnabled
            prefs[Keys.VISUALIZER_STYLE] = updated.visualizerStyle.name
            prefs[Keys.VISUALIZER_FPS] = updated.visualizerFps
            prefs[Keys.VISUALIZER_PERF_MODE] = updated.visualizerPerformanceMode
            prefs[Keys.SHUFFLE] = updated.shuffleEnabled
            prefs[Keys.REPEAT_MODE] = updated.repeatMode.name
            prefs[Keys.PAUSE_ON_DISCONNECT] = updated.pauseOnHeadphoneDisconnect
            prefs[Keys.AUTO_DUCK] = updated.autoDuckOnFocusLoss
        }
    }

    suspend fun reset() {
        context.sonicDataStore.edit { it.clear() }
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val default = AppSettings()
        val bands = this[Keys.EQ_BANDS_CSV]
            ?.split(",")
            ?.mapNotNull { it.trim().toFloatOrNull() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { raw ->
                List(AppConstants.DEFAULT_EQ_BAND_COUNT) { idx ->
                    raw.getOrNull(idx)?.coerceIn(AppConstants.MIN_EQ_DB, AppConstants.MAX_EQ_DB) ?: 0f
                }
            } ?: default.customBandGainsDb

        return AppSettings(
            themeAccent = parseEnum(this[Keys.THEME_ACCENT], default.themeAccent),
            masterGainPercent = (this[Keys.MASTER_GAIN] ?: default.masterGainPercent)
                .coerceIn(0, AppConstants.ABSOLUTE_MAX_BOOST_PERCENT),
            gainMode = parseEnum(this[Keys.GAIN_MODE], default.gainMode),
            maxDigitalGainLimitPercent = (this[Keys.MAX_DIGITAL_GAIN_LIMIT] ?: default.maxDigitalGainLimitPercent)
                .coerceIn(100, AppConstants.ABSOLUTE_MAX_BOOST_PERCENT),
            softLimiterEnabled = this[Keys.SOFT_LIMITER] ?: default.softLimiterEnabled,
            audioEngineEnabled = this[Keys.AUDIO_ENGINE_ENABLED] ?: default.audioEngineEnabled,
            equalizerEnabled = this[Keys.EQ_ENABLED] ?: default.equalizerEnabled,
            equalizerPreset = this[Keys.EQ_PRESET] ?: default.equalizerPreset,
            customBandGainsDb = bands,
            bassBoostEnabled = this[Keys.BASS_ENABLED] ?: default.bassBoostEnabled,
            bassStrength = (this[Keys.BASS_STRENGTH] ?: default.bassStrength)
                .coerceIn(0, AppConstants.BASS_STRENGTH_MAX),
            bassPreset = parseEnum(this[Keys.BASS_PRESET], default.bassPreset),
            loudnessEnabled = this[Keys.LOUDNESS_ENABLED] ?: default.loudnessEnabled,
            loudnessGainMb = (this[Keys.LOUDNESS_GAIN_MB] ?: default.loudnessGainMb)
                .coerceIn(0, AppConstants.MAX_LOUDNESS_MB),
            spatialEnhancementEnabled = this[Keys.SPATIAL_ENABLED] ?: default.spatialEnhancementEnabled,
            visualizerStyle = parseEnum(this[Keys.VISUALIZER_STYLE], default.visualizerStyle),
            visualizerFps = this[Keys.VISUALIZER_FPS] ?: default.visualizerFps,
            visualizerPerformanceMode = this[Keys.VISUALIZER_PERF_MODE] ?: default.visualizerPerformanceMode,
            shuffleEnabled = this[Keys.SHUFFLE] ?: default.shuffleEnabled,
            repeatMode = parseEnum(this[Keys.REPEAT_MODE], default.repeatMode),
            pauseOnHeadphoneDisconnect = this[Keys.PAUSE_ON_DISCONNECT] ?: default.pauseOnHeadphoneDisconnect,
            autoDuckOnFocusLoss = this[Keys.AUTO_DUCK] ?: default.autoDuckOnFocusLoss
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(value: String?, fallback: T): T =
        value?.let { name -> runCatching { enumValueOf<T>(name) }.getOrNull() } ?: fallback

    companion object {
        fun encodeToJson(settings: AppSettings): String {
            val bands = JSONArray()
            settings.customBandGainsDb.forEach { bands.put(it.toDouble()) }
            return JSONObject().apply {
                put("schemaVersion", AppConstants.SETTINGS_SCHEMA_VERSION)
                put("themeAccent", settings.themeAccent.name)
                put("masterGainPercent", settings.masterGainPercent)
                put("gainMode", settings.gainMode.name)
                put("maxDigitalGainLimitPercent", settings.maxDigitalGainLimitPercent)
                put("softLimiterEnabled", settings.softLimiterEnabled)
                put("audioEngineEnabled", settings.audioEngineEnabled)
                put("equalizerEnabled", settings.equalizerEnabled)
                put("equalizerPreset", settings.equalizerPreset)
                put("customBandGainsDb", bands)
                put("bassBoostEnabled", settings.bassBoostEnabled)
                put("bassStrength", settings.bassStrength)
                put("bassPreset", settings.bassPreset.name)
                put("loudnessEnabled", settings.loudnessEnabled)
                put("loudnessGainMb", settings.loudnessGainMb)
                put("spatialEnhancementEnabled", settings.spatialEnhancementEnabled)
                put("visualizerStyle", settings.visualizerStyle.name)
                put("visualizerFps", settings.visualizerFps)
                put("visualizerPerformanceMode", settings.visualizerPerformanceMode)
                put("shuffleEnabled", settings.shuffleEnabled)
                put("repeatMode", settings.repeatMode.name)
                put("pauseOnHeadphoneDisconnect", settings.pauseOnHeadphoneDisconnect)
                put("autoDuckOnFocusLoss", settings.autoDuckOnFocusLoss)
            }.toString(2)
        }

        fun decodeFromJson(json: String): Result<AppSettings> = runCatching {
            val obj = JSONObject(json)
            val bandsArray = obj.optJSONArray("customBandGainsDb")
            val bands = List(AppConstants.DEFAULT_EQ_BAND_COUNT) { idx ->
                val raw = bandsArray?.optDouble(idx, 0.0)?.toFloat() ?: 0f
                raw.coerceIn(AppConstants.MIN_EQ_DB, AppConstants.MAX_EQ_DB)
            }
            AppSettings(
                themeAccent = runCatching { ThemeAccent.valueOf(obj.optString("themeAccent")) }
                    .getOrDefault(ThemeAccent.NEON_CYAN),
                masterGainPercent = obj.optInt("masterGainPercent", 80)
                    .coerceIn(0, AppConstants.ABSOLUTE_MAX_BOOST_PERCENT),
                gainMode = runCatching { GainMode.valueOf(obj.optString("gainMode")) }
                    .getOrDefault(GainMode.NORMAL),
                maxDigitalGainLimitPercent = obj.optInt("maxDigitalGainLimitPercent", AppConstants.BOOST_MODE_MAX_GAIN_PERCENT)
                    .coerceIn(100, AppConstants.ABSOLUTE_MAX_BOOST_PERCENT),
                softLimiterEnabled = obj.optBoolean("softLimiterEnabled", true),
                audioEngineEnabled = obj.optBoolean("audioEngineEnabled", true),
                equalizerEnabled = obj.optBoolean("equalizerEnabled", true),
                equalizerPreset = obj.optString("equalizerPreset", AppConstants.PRESET_NORMAL),
                customBandGainsDb = bands,
                bassBoostEnabled = obj.optBoolean("bassBoostEnabled", false),
                bassStrength = obj.optInt("bassStrength", 350).coerceIn(0, AppConstants.BASS_STRENGTH_MAX),
                bassPreset = runCatching { BassPreset.valueOf(obj.optString("bassPreset")) }
                    .getOrDefault(BassPreset.LOW),
                loudnessEnabled = obj.optBoolean("loudnessEnabled", false),
                loudnessGainMb = obj.optInt("loudnessGainMb", 250).coerceIn(0, AppConstants.MAX_LOUDNESS_MB),
                spatialEnhancementEnabled = obj.optBoolean("spatialEnhancementEnabled", false),
                visualizerStyle = runCatching { VisualizerStyle.valueOf(obj.optString("visualizerStyle")) }
                    .getOrDefault(VisualizerStyle.SPECTRUM),
                visualizerFps = obj.optInt("visualizerFps", AppConstants.DEFAULT_VISUALIZER_FPS)
                    .let { if (it in AppConstants.SUPPORTED_VISUALIZER_FPS) it else AppConstants.DEFAULT_VISUALIZER_FPS },
                visualizerPerformanceMode = obj.optBoolean("visualizerPerformanceMode", false),
                shuffleEnabled = obj.optBoolean("shuffleEnabled", false),
                repeatMode = runCatching { RepeatModeSetting.valueOf(obj.optString("repeatMode")) }
                    .getOrDefault(RepeatModeSetting.OFF),
                pauseOnHeadphoneDisconnect = obj.optBoolean("pauseOnHeadphoneDisconnect", true),
                autoDuckOnFocusLoss = obj.optBoolean("autoDuckOnFocusLoss", true)
            )
        }
    }
}
