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
import com.er.forever.core.ui.theme.ErThemeMode
import com.er.forever.core.ui.theme.ErThemePalette
import com.er.forever.core.ui.theme.HomeCardStyle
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
    val themePalette: String = ErThemePalette.ROSE.name,
    val themeMode: String = ErThemeMode.SYSTEM.name,
    val amapPrivacyAgreed: Boolean = false,
    val pushEnabled: Boolean = true,
    val homeCardStyle: HomeCardStyle = HomeCardStyle(),
    val homeLayoutJson: String = "",
    val readAnnouncementIds: Set<String> = emptySet()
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
            themePalette = prefs[KEY_THEME_PALETTE] ?: ErThemePalette.ROSE.name,
            themeMode = prefs[KEY_THEME_MODE] ?: ErThemeMode.SYSTEM.name,
            amapPrivacyAgreed = prefs[KEY_AMAP_PRIVACY_AGREED] ?: false,
            pushEnabled = prefs[KEY_PUSH_ENABLED] ?: true,
            homeCardStyle = decodeHomeCardStyle(prefs[KEY_HOME_CARD_STYLE]),
            homeLayoutJson = prefs[KEY_HOME_LAYOUT].orEmpty(),
            readAnnouncementIds = prefs[KEY_READ_ANNOUNCEMENT_IDS].orEmpty()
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

    suspend fun updateBaseUrl(rawUrl: String) {
        val normalized = normalizeBaseUrl(rawUrl)
        currentBaseUrl = normalized
        context.sessionDataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = normalized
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

    suspend fun clearSession() {
        currentToken = ""
        context.sessionDataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_EMAIL)
            prefs.remove(KEY_NICKNAME)
            prefs.remove(KEY_COUPLE_ID)
        }
    }

    companion object {
        private val KEY_TOKEN = stringPreferencesKey("token")
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_EMAIL = stringPreferencesKey("email")
        private val KEY_NICKNAME = stringPreferencesKey("nickname")
        private val KEY_COUPLE_ID = stringPreferencesKey("couple_id")
        private val KEY_BASE_URL = stringPreferencesKey("base_url")
        private val KEY_THEME_PALETTE = stringPreferencesKey("theme_palette")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_AMAP_PRIVACY_AGREED = booleanPreferencesKey("amap_privacy_agreed")
        private val KEY_PUSH_ENABLED = booleanPreferencesKey("push_enabled")
        private val KEY_HOME_CARD_STYLE = stringPreferencesKey("home_card_style")
        private val KEY_HOME_LAYOUT = stringPreferencesKey("home_layout")
        private val KEY_READ_ANNOUNCEMENT_IDS = stringSetPreferencesKey("read_announcement_ids")
        private val styleJson = Json { ignoreUnknownKeys = true }

        private fun decodeHomeCardStyle(raw: String?): HomeCardStyle {
            if (raw.isNullOrBlank()) return HomeCardStyle()
            return runCatching {
                styleJson.decodeFromString(HomeCardStyle.serializer(), raw)
            }.getOrDefault(HomeCardStyle())
        }

        fun normalizeBaseUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return BuildConfig.DEFAULT_BASE_URL
            val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                trimmed
            } else {
                "https://$trimmed"
            }
            return if (withScheme.endsWith("/")) withScheme else "$withScheme/"
        }
    }
}
