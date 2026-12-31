package com.er.forever.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.er.forever.BuildConfig
import com.er.forever.core.ui.component.ProBadgeStyle
import com.er.forever.core.ui.theme.AppBackgroundStyle
import com.er.forever.core.ui.theme.ErThemeMode
import com.er.forever.core.ui.theme.ErThemePalette
import com.er.forever.core.ui.theme.HomeCardStyle
import com.er.forever.core.ui.theme.LiquidGlassStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "er_session")

data class SessionState(
    val token: String = "",
    val userId: String = "",
    val email: String = "",
    val nickname: String = "",
    val coupleId: String = "",
    val baseUrl: String = BuildConfig.DEFAULT_BASE_URL,
    val remoteDefaultBaseUrl: String = BuildConfig.DEFAULT_BASE_URL,
    val isCustomServer: Boolean = false,
    val themePalette: String = ErThemePalette.ROSE.name,
    val themeMode: String = ErThemeMode.SYSTEM.name,
    val amapPrivacyAgreed: Boolean = false,
    val pushEnabled: Boolean = true,
    val homeCardStyle: HomeCardStyle = HomeCardStyle(),
    val appBackgroundStyle: AppBackgroundStyle = AppBackgroundStyle(),
    val liquidGlassEnabled: Boolean = false,
    val liquidGlassStyle: LiquidGlassStyle = LiquidGlassStyle(),
    val homeLayoutJson: String = "",
    val readAnnouncementIds: Set<String> = emptySet(),
    val appLanguage: String = "SYSTEM",
    val proBadgeStyle: String = ProBadgeStyle.BLACK_GOLD.key,
    val equippedBadge: String = "",
    val trialNoticeEnabled: Boolean = false
) {
    val isLoggedIn: Boolean get() = token.isNotBlank() && userId.isNotBlank()
}

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var currentToken: String = ""
        private set

    @Volatile
    var currentBaseUrl: String = normalizeBaseUrl(BuildConfig.DEFAULT_BASE_URL)
        private set

    val sessionFlow: Flow<SessionState> = context.sessionDataStore.data.map { prefs ->
        val state = SessionState(
            token = prefs[KEY_TOKEN].orEmpty(),
            userId = prefs[KEY_USER_ID].orEmpty(),
            email = prefs[KEY_EMAIL].orEmpty(),
            nickname = prefs[KEY_NICKNAME].orEmpty(),
            coupleId = prefs[KEY_COUPLE_ID].orEmpty(),
            baseUrl = normalizeBaseUrl(prefs[KEY_BASE_URL] ?: BuildConfig.DEFAULT_BASE_URL),
            remoteDefaultBaseUrl = normalizeBaseUrl(
                prefs[KEY_REMOTE_DEFAULT_BASE_URL] ?: BuildConfig.DEFAULT_BASE_URL
            ),
            isCustomServer = prefs[KEY_IS_CUSTOM_SERVER] ?: false,
            themePalette = prefs[KEY_THEME_PALETTE] ?: ErThemePalette.ROSE.name,
            themeMode = prefs[KEY_THEME_MODE] ?: ErThemeMode.SYSTEM.name,
            amapPrivacyAgreed = prefs[KEY_AMAP_PRIVACY_AGREED] ?: false,
            pushEnabled = prefs[KEY_PUSH_ENABLED] ?: true,
            homeCardStyle = decodeHomeCardStyle(prefs[KEY_HOME_CARD_STYLE]),
            appBackgroundStyle = decodeAppBackgroundStyle(prefs[KEY_APP_BACKGROUND_STYLE]),
            liquidGlassEnabled = decodeLiquidGlassStyle(
                prefs[KEY_LIQUID_GLASS_STYLE],
                prefs[KEY_LIQUID_GLASS_ENABLED] ?: false
            ).enabled,
            liquidGlassStyle = decodeLiquidGlassStyle(
                prefs[KEY_LIQUID_GLASS_STYLE],
                prefs[KEY_LIQUID_GLASS_ENABLED] ?: false
            ),
            homeLayoutJson = prefs[KEY_HOME_LAYOUT].orEmpty(),
            readAnnouncementIds = prefs[KEY_READ_ANNOUNCEMENT_IDS].orEmpty(),
            appLanguage = prefs[KEY_APP_LANGUAGE] ?: "SYSTEM",
            proBadgeStyle = prefs[KEY_PRO_BADGE_STYLE] ?: ProBadgeStyle.BLACK_GOLD.key,
            equippedBadge = prefs[KEY_EQUIPPED_BADGE].orEmpty(),
            trialNoticeEnabled = prefs[KEY_TRIAL_NOTICE_ENABLED] ?: false
        )
        currentToken = state.token
        currentBaseUrl = state.baseUrl
        state
    }

    init {
        scope.launch {
            sessionFlow.first()
        }
    }

    suspend fun saveAuth(
        token: String,
        userId: String,
        email: String,
        nickname: String,
        coupleId: String
    ) {
        currentToken = token
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_USER_ID] = userId
            prefs[KEY_EMAIL] = email
            prefs[KEY_NICKNAME] = nickname
            prefs[KEY_COUPLE_ID] = coupleId
        }
    }

    suspend fun updateCoupleId(coupleId: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_COUPLE_ID] = coupleId
        }
    }

    suspend fun updateBaseUrl(rawUrl: String, userCustomized: Boolean = true) {
        val normalized = normalizeBaseUrl(rawUrl)
        currentBaseUrl = normalized
        context.sessionDataStore.edit { prefs ->
            val prev = prefs[KEY_BASE_URL]
            if (prev != normalized) {
                prefs[KEY_TRIAL_NOTICE_ENABLED] = false
            }
            prefs[KEY_BASE_URL] = normalized
            if (userCustomized) {
                val builtInDefault = normalizeBaseUrl(BuildConfig.DEFAULT_BASE_URL)
                val remoteDefault = prefs[KEY_REMOTE_DEFAULT_BASE_URL]
                    ?.takeIf { it.isNotBlank() }
                    ?.let { normalizeBaseUrl(it) }
                    ?: builtInDefault
                prefs[KEY_IS_CUSTOM_SERVER] =
                    normalized != builtInDefault && normalized != remoteDefault
            }
        }
    }

    suspend fun applyRemoteDefaultBaseUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return
        val normalized = normalizeBaseUrl(trimmed)
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_REMOTE_DEFAULT_BASE_URL] = normalized
            val isCustom = prefs[KEY_IS_CUSTOM_SERVER] ?: false
            if (!isCustom) {
                val prev = prefs[KEY_BASE_URL]
                if (prev != normalized) {
                    prefs[KEY_TRIAL_NOTICE_ENABLED] = false
                }
                prefs[KEY_BASE_URL] = normalized
                currentBaseUrl = normalized
            }
        }
    }

    suspend fun resetToDefaultServer() {
        context.sessionDataStore.edit { prefs ->
            val builtInDefault = normalizeBaseUrl(BuildConfig.DEFAULT_BASE_URL)
            val target = prefs[KEY_REMOTE_DEFAULT_BASE_URL]
                ?.takeIf { it.isNotBlank() }
                ?.let { normalizeBaseUrl(it) }
                ?: builtInDefault
            val prev = prefs[KEY_BASE_URL]
            if (prev != target) {
                prefs[KEY_TRIAL_NOTICE_ENABLED] = false
            }
            prefs[KEY_IS_CUSTOM_SERVER] = false
            prefs[KEY_BASE_URL] = target
            currentBaseUrl = target
        }
    }

    suspend fun updateThemePalette(palette: ErThemePalette) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_THEME_PALETTE] = palette.name
        }
    }

    suspend fun updateThemeMode(mode: ErThemeMode) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.name
        }
    }

    suspend fun setAmapPrivacyAgreed(agreed: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_AMAP_PRIVACY_AGREED] = agreed
        }
    }

    suspend fun setPushEnabled(enabled: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_PUSH_ENABLED] = enabled
        }
    }

    suspend fun updateHomeCardStyle(style: HomeCardStyle) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_HOME_CARD_STYLE] = styleJson.encodeToString(HomeCardStyle.serializer(), style)
        }
    }

    suspend fun updateAppBackgroundStyle(style: AppBackgroundStyle) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_APP_BACKGROUND_STYLE] = styleJson.encodeToString(AppBackgroundStyle.serializer(), style)
        }
    }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_LIQUID_GLASS_ENABLED] = enabled
            val current = decodeLiquidGlassStyle(prefs[KEY_LIQUID_GLASS_STYLE], enabled)
            prefs[KEY_LIQUID_GLASS_STYLE] = styleJson.encodeToString(
                LiquidGlassStyle.serializer(),
                current.copy(enabled = enabled)
            )
        }
    }

    suspend fun updateLiquidGlassStyle(style: LiquidGlassStyle) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_LIQUID_GLASS_ENABLED] = style.enabled
            prefs[KEY_LIQUID_GLASS_STYLE] = styleJson.encodeToString(LiquidGlassStyle.serializer(), style)
        }
    }

    suspend fun updateHomeLayout(json: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_HOME_LAYOUT] = json
        }
    }

    suspend fun markAnnouncementsRead(ids: Collection<String>) {
        if (ids.isEmpty()) return
        context.sessionDataStore.edit { prefs ->
            val current = prefs[KEY_READ_ANNOUNCEMENT_IDS].orEmpty()
            prefs[KEY_READ_ANNOUNCEMENT_IDS] = current + ids
        }
    }

    suspend fun updateAppLanguage(languageKey: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = languageKey
        }
    }

    suspend fun updateProBadgeStyle(styleKey: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_PRO_BADGE_STYLE] = styleKey
        }
    }

    suspend fun updateEquippedBadge(badge: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_EQUIPPED_BADGE] = badge
        }
    }

    suspend fun updateTrialNoticeEnabled(enabled: Boolean) {
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_TRIAL_NOTICE_ENABLED] = enabled
        }
    }

    suspend fun clearSession() {
        currentToken = ""
        context.sessionDataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_EMAIL)
            prefs.remove(KEY_NICKNAME)
            prefs.remove(KEY_COUPLE_ID)
            prefs.remove(KEY_TRIAL_NOTICE_ENABLED)
        }
    }

    companion object {
        const val BADGE_EQUIPPED_NONE = "__NONE__"
        private val KEY_TOKEN = stringPreferencesKey("token")
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_EMAIL = stringPreferencesKey("email")
        private val KEY_NICKNAME = stringPreferencesKey("nickname")
        private val KEY_COUPLE_ID = stringPreferencesKey("couple_id")
        private val KEY_BASE_URL = stringPreferencesKey("base_url")
        private val KEY_REMOTE_DEFAULT_BASE_URL = stringPreferencesKey("remote_default_base_url")
        private val KEY_IS_CUSTOM_SERVER = booleanPreferencesKey("is_custom_server")
        private val KEY_THEME_PALETTE = stringPreferencesKey("theme_palette")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_AMAP_PRIVACY_AGREED = booleanPreferencesKey("amap_privacy_agreed")
        private val KEY_PUSH_ENABLED = booleanPreferencesKey("push_enabled")
        private val KEY_HOME_CARD_STYLE = stringPreferencesKey("home_card_style")
        private val KEY_APP_BACKGROUND_STYLE = stringPreferencesKey("app_background_style")
        private val KEY_LIQUID_GLASS_ENABLED = booleanPreferencesKey("liquid_glass_enabled")
        private val KEY_LIQUID_GLASS_STYLE = stringPreferencesKey("liquid_glass_style")
        private val KEY_HOME_LAYOUT = stringPreferencesKey("home_layout")
        private val KEY_READ_ANNOUNCEMENT_IDS = stringSetPreferencesKey("read_announcement_ids")
        private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language")
        private val KEY_PRO_BADGE_STYLE = stringPreferencesKey("pro_badge_style")
        private val KEY_EQUIPPED_BADGE = stringPreferencesKey("equipped_badge")
        private val KEY_TRIAL_NOTICE_ENABLED = booleanPreferencesKey("trial_notice_enabled")
        private val styleJson = Json { ignoreUnknownKeys = true }
        private val IPV4_OR_LOCAL_REGEX = Regex(
            """^(?:(?:\d{1,3}\.){3}\d{1,3}|localhost|\[[0-9a-fA-F:]+\])(?::\d+)?(?:[/?#].*)?$""",
            RegexOption.IGNORE_CASE
        )

        private fun decodeHomeCardStyle(raw: String?): HomeCardStyle {
            if (raw.isNullOrBlank()) return HomeCardStyle()
            val migrated = raw
                .replace("\"FROSTED_GLASS\"", "\"LIQUID_GLASS\"")
                .replace("\"ACRYLIC\"", "\"LIQUID_GLASS\"")
                .replace("\"TICKET\"", "\"CLASSIC\"")
            return runCatching {
                styleJson.decodeFromString(HomeCardStyle.serializer(), migrated)
            }.getOrDefault(HomeCardStyle())
        }

        private fun decodeAppBackgroundStyle(raw: String?): AppBackgroundStyle {
            if (raw.isNullOrBlank()) return AppBackgroundStyle()
            return runCatching {
                styleJson.decodeFromString(AppBackgroundStyle.serializer(), raw)
            }.getOrDefault(AppBackgroundStyle())
        }

        private fun decodeLiquidGlassStyle(raw: String?, fallbackEnabled: Boolean): LiquidGlassStyle {
            if (raw.isNullOrBlank()) return LiquidGlassStyle(enabled = fallbackEnabled)
            return runCatching {
                styleJson.decodeFromString(LiquidGlassStyle.serializer(), raw)
            }.getOrDefault(LiquidGlassStyle(enabled = fallbackEnabled))
        }

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return BuildConfig.DEFAULT_BASE_URL
            val withScheme = when {
                trimmed.startsWith("http://", ignoreCase = true) ||
                    trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                IPV4_OR_LOCAL_REGEX.matches(trimmed) -> "http://$trimmed"
                else -> "https://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}
