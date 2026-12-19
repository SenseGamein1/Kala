package com.kala.lunar.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kala.lunar.domain.model.AiProvider
import com.kala.lunar.domain.model.DailyWisdomBundle
import com.kala.lunar.domain.model.ShareSummaryAnalysis
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

private val Context.kalaDataStore: DataStore<Preferences> by preferencesDataStore(name = "kala_prefs")

enum class AppIconStyle(
    val aliasClassName: String,
    val title: String,
    val subtitle: String
) {
    KALA("com.kala.lunar.LauncherKala", "Kalā", "Crescent & pearl"),
    TITHI("com.kala.lunar.LauncherTithi", "Tithi", "Lunar calendar"),
    ALMANAC("com.kala.lunar.LauncherAlmanac", "Almanac", "Compass star"),
    SKYNOTES("com.kala.lunar.LauncherSkyNotes", "SkyNotes", "Constellation")
}

enum class AppThemeMode(val title: String, val subtitle: String) {
    COSMIC_VELVET("Velvet Twilight", "Luminous indigo sky & glowing accents"),
    WARM_PEARL("Soft Dawn", "Bright peach-blush & lavender editorial")
}

data class KalaSettings(
    val cloudAiEnabled: Boolean = false,
    val aiProvider: AiProvider = AiProvider.GEMINI,
    val geminiApiKey: String = "",
    val openAiApiKey: String = "",
    val openRouterApiKey: String = "",
    val aiModelId: String = AiProvider.GEMINI.defaultModel,
    val customAiBaseUrl: String = "",
    val autoLodgeAiLogs: Boolean = true,
    val activeIconStyle: AppIconStyle = AppIconStyle.KALA,
    val themeMode: AppThemeMode = AppThemeMode.COSMIC_VELVET,
    val notificationsEnabled: Boolean = true,
    val ultraDiscreetNotifications: Boolean = true,
    val customNotificationText: String = "",
    val notificationHour: Int = 20,
    val biometricLockEnabled: Boolean = false,
    val pinHash: String = "",
    val flagSecureEnabled: Boolean = false,
    val showChandraKalaCard: Boolean = true,
    val driveBackupEnabled: Boolean = false,
    val driveAccountEmail: String = "",
    val driveWifiOnly: Boolean = true,
    val lastBackupEpochMs: Long = 0L,
    val lastBackupStatus: String = "Not synced yet",
    val onboardingCompleted: Boolean = false,
    val strictOfflineMode: Boolean = false,
    val piiSanitizerEnabled: Boolean = true,
    val piiCustomTerms: String = "",
    val lastUpdateCheckMs: Long = 0L,
    val cachedWisdom: DailyWisdomBundle? = null,
    val cachedShareAnalysis: ShareSummaryAnalysis? = null
)

@Singleton
class KalaPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val CLOUD_AI_ENABLED = booleanPreferencesKey("cloud_ai_enabled")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
        val OPENROUTER_API_KEY = stringPreferencesKey("openrouter_api_key")
        val AI_MODEL_ID = stringPreferencesKey("ai_model_id")
        val CUSTOM_AI_BASE_URL = stringPreferencesKey("custom_ai_base_url")
        val AUTO_LODGE_AI_LOGS = booleanPreferencesKey("auto_lodge_ai_logs")
        val ACTIVE_ICON_STYLE = stringPreferencesKey("active_alias")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ULTRA_DISCREET_NOTIF = booleanPreferencesKey("ultra_discreet_notif")
        val CUSTOM_NOTIF_TEXT = stringPreferencesKey("custom_notif_text")
        val NOTIF_HOUR = intPreferencesKey("notif_hour")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val FLAG_SECURE = booleanPreferencesKey("flag_secure")
        val SHOW_CHANDRA_KALA = booleanPreferencesKey("show_chandra_kala")
        val DRIVE_BACKUP_ENABLED = booleanPreferencesKey("drive_backup_enabled")
        val DRIVE_ACCOUNT_EMAIL = stringPreferencesKey("drive_account_email")
        val DRIVE_WIFI_ONLY = booleanPreferencesKey("drive_wifi_only")
        val LAST_BACKUP_MS = longPreferencesKey("last_backup_ms")
        val LAST_BACKUP_STATUS = stringPreferencesKey("last_backup_status")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val STRICT_OFFLINE = booleanPreferencesKey("strict_offline_mode")
        val PII_SANITIZER = booleanPreferencesKey("pii_sanitizer_enabled")
        val PII_CUSTOM_TERMS = stringPreferencesKey("pii_custom_terms")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val CACHED_WISDOM_JSON = stringPreferencesKey("cached_wisdom_json")
        val CACHED_SHARE_ANALYSIS_JSON = stringPreferencesKey("cached_share_analysis_json")
    }

    val settingsFlow: Flow<KalaSettings> = context.kalaDataStore.data.map { p ->
        val provider = runCatching {
            AiProvider.valueOf(p[Keys.AI_PROVIDER] ?: AiProvider.GEMINI.name)
        }.getOrDefault(AiProvider.GEMINI)
        val rawModel = (p[Keys.AI_MODEL_ID] ?: provider.defaultModel).trim()
        val migratedModel = migrateRetiredModelId(provider, rawModel)
        val iconStyle = runCatching {
            AppIconStyle.valueOf(p[Keys.ACTIVE_ICON_STYLE] ?: AppIconStyle.KALA.name)
        }.getOrDefault(AppIconStyle.KALA)
        val themeMode = runCatching {
            AppThemeMode.valueOf(p[Keys.THEME_MODE] ?: AppThemeMode.COSMIC_VELVET.name)
        }.getOrDefault(AppThemeMode.COSMIC_VELVET)
        val wisdom = p[Keys.CACHED_WISDOM_JSON]?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { json.decodeFromString<DailyWisdomBundle>(raw) }.getOrNull()
        }
        val shareAnalysis = p[Keys.CACHED_SHARE_ANALYSIS_JSON]?.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { json.decodeFromString<ShareSummaryAnalysis>(raw) }.getOrNull()
        }

        KalaSettings(
            cloudAiEnabled = p[Keys.CLOUD_AI_ENABLED] ?: false,
            aiProvider = provider,
            geminiApiKey = p[Keys.GEMINI_API_KEY] ?: "",
            openAiApiKey = p[Keys.OPENAI_API_KEY] ?: "",
            openRouterApiKey = p[Keys.OPENROUTER_API_KEY] ?: "",
            aiModelId = migratedModel,
            customAiBaseUrl = p[Keys.CUSTOM_AI_BASE_URL] ?: "",
            autoLodgeAiLogs = p[Keys.AUTO_LODGE_AI_LOGS] ?: true,
            activeIconStyle = iconStyle,
            themeMode = themeMode,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            ultraDiscreetNotifications = p[Keys.ULTRA_DISCREET_NOTIF] ?: true,
            customNotificationText = p[Keys.CUSTOM_NOTIF_TEXT] ?: "",
            notificationHour = p[Keys.NOTIF_HOUR] ?: 20,
            biometricLockEnabled = p[Keys.BIOMETRIC_LOCK] ?: false,
            pinHash = p[Keys.PIN_HASH] ?: "",
            flagSecureEnabled = p[Keys.FLAG_SECURE] ?: false,
            showChandraKalaCard = p[Keys.SHOW_CHANDRA_KALA] ?: true,
            driveBackupEnabled = p[Keys.DRIVE_BACKUP_ENABLED] ?: false,
            driveAccountEmail = p[Keys.DRIVE_ACCOUNT_EMAIL] ?: "",
            driveWifiOnly = p[Keys.DRIVE_WIFI_ONLY] ?: true,
            lastBackupEpochMs = p[Keys.LAST_BACKUP_MS] ?: 0L,
            lastBackupStatus = p[Keys.LAST_BACKUP_STATUS] ?: "Not synced yet",
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            strictOfflineMode = p[Keys.STRICT_OFFLINE] ?: false,
            piiSanitizerEnabled = p[Keys.PII_SANITIZER] ?: true,
            piiCustomTerms = p[Keys.PII_CUSTOM_TERMS] ?: "",
            lastUpdateCheckMs = p[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            cachedWisdom = wisdom,
            cachedShareAnalysis = shareAnalysis
        )
    }

    private fun migrateRetiredModelId(provider: AiProvider, modelId: String): String {
        if (modelId.isBlank()) return provider.defaultModel
        val lower = modelId.lowercase()
        return when (provider) {
            AiProvider.GEMINI -> if (lower in setOf("gemini-2.5-flash", "gemini-2.0-flash", "gemini-1.5-flash", "gemini-1.5-pro", "models/gemini-2.5-flash")) {
                AiProvider.GEMINI.defaultModel
            } else modelId.removePrefix("models/")
            AiProvider.OPENAI -> if (lower in setOf("gpt-4.1-mini", "gpt-3.5-turbo")) {
                AiProvider.OPENAI.defaultModel
            } else modelId
            AiProvider.OPENROUTER -> if (lower == "google/gemini-2.0-flash-exp:free") {
                AiProvider.OPENROUTER.defaultModel
            } else modelId
        }
    }

    suspend fun updateAiConfig(
        enabled: Boolean,
        provider: AiProvider,
        geminiKey: String,
        openAiKey: String,
        openRouterKey: String,
        modelId: String,
        customBaseUrl: String = ""
    ) {
        context.kalaDataStore.edit { p ->
            p[Keys.CLOUD_AI_ENABLED] = enabled
            p[Keys.AI_PROVIDER] = provider.name
            p[Keys.GEMINI_API_KEY] = geminiKey.trim()
            p[Keys.OPENAI_API_KEY] = openAiKey.trim()
            p[Keys.OPENROUTER_API_KEY] = openRouterKey.trim()
            p[Keys.AI_MODEL_ID] = modelId.trim().ifBlank { provider.defaultModel }
            p[Keys.CUSTOM_AI_BASE_URL] = customBaseUrl.trim()
        }
    }

    suspend fun setActiveIconStyle(style: AppIconStyle) {
        context.kalaDataStore.edit { it[Keys.ACTIVE_ICON_STYLE] = style.name }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.kalaDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutoLodgeAiLogs(enabled: Boolean) {
        context.kalaDataStore.edit { it[Keys.AUTO_LODGE_AI_LOGS] = enabled }
    }

    suspend fun saveCachedShareAnalysis(analysis: ShareSummaryAnalysis) {
        context.kalaDataStore.edit { it[Keys.CACHED_SHARE_ANALYSIS_JSON] = json.encodeToString(analysis) }
    }

    suspend fun updateNotifications(enabled: Boolean, ultraDiscreet: Boolean, customText: String) {
        context.kalaDataStore.edit { p ->
            p[Keys.NOTIFICATIONS_ENABLED] = enabled
            p[Keys.ULTRA_DISCREET_NOTIF] = ultraDiscreet
            p[Keys.CUSTOM_NOTIF_TEXT] = customText
        }
    }

    suspend fun setBiometricLock(enabled: Boolean) {
        context.kalaDataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setPin(pin: String) {
        context.kalaDataStore.edit { p ->
            p[Keys.PIN_HASH] = if (pin.isBlank()) "" else hashPin(pin)
        }
    }

    suspend fun setFlagSecure(enabled: Boolean) {
        context.kalaDataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun setShowChandraKalaCard(show: Boolean) {
        context.kalaDataStore.edit { it[Keys.SHOW_CHANDRA_KALA] = show }
    }

    suspend fun updateDriveConfig(enabled: Boolean, email: String, wifiOnly: Boolean) {
        context.kalaDataStore.edit { p ->
            p[Keys.DRIVE_BACKUP_ENABLED] = enabled
            p[Keys.DRIVE_ACCOUNT_EMAIL] = email
            p[Keys.DRIVE_WIFI_ONLY] = wifiOnly
        }
    }

    suspend fun recordBackupResult(timestampMs: Long, status: String) {
        context.kalaDataStore.edit { p ->
            if (timestampMs > 0L) p[Keys.LAST_BACKUP_MS] = timestampMs
            p[Keys.LAST_BACKUP_STATUS] = status
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.kalaDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setStrictOfflineMode(enabled: Boolean) {
        context.kalaDataStore.edit { it[Keys.STRICT_OFFLINE] = enabled }
    }

    suspend fun updatePiiSanitizer(enabled: Boolean, customTerms: String) {
        context.kalaDataStore.edit { p ->
            p[Keys.PII_SANITIZER] = enabled
            p[Keys.PII_CUSTOM_TERMS] = customTerms
        }
    }

    suspend fun setLastUpdateCheckMs(ts: Long) {
        context.kalaDataStore.edit { it[Keys.LAST_UPDATE_CHECK_MS] = ts }
    }

    suspend fun saveCachedWisdom(bundle: DailyWisdomBundle) {
        context.kalaDataStore.edit { it[Keys.CACHED_WISDOM_JSON] = json.encodeToString(bundle) }
    }

    fun verifyPin(rawPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return false
        return hashPin(rawPin) == storedHash
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest("kala:$pin".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
