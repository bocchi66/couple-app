package com.er.forever.feature.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.imageLoader
import com.er.forever.BuildConfig
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.i18n.AppLanguage
import com.er.forever.core.model.CustomMoodItem
import com.er.forever.core.model.HomeModuleConfig
import com.er.forever.core.model.PersonalizationDefaults
import com.er.forever.core.network.NetworkErrorMapper
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.dto.AppVersionDto
import com.er.forever.core.network.dto.BackupPreviewSummary
import com.er.forever.core.network.dto.ExportBackupRequest
import com.er.forever.core.push.PushManager
import com.er.forever.core.ui.component.ProBadgeStyle
import com.er.forever.core.ui.theme.AppBackgroundStyle
import com.er.forever.core.ui.theme.AppBackgroundType
import com.er.forever.core.ui.theme.ErThemeMode
import com.er.forever.core.ui.theme.ErThemePalette
import com.er.forever.core.ui.theme.HomeCardBgType
import com.er.forever.core.ui.theme.HomeCardStyle
import com.er.forever.core.ui.theme.LiquidGlassStyle
import com.er.forever.core.update.UpdateManager
import com.er.forever.core.util.AvatarUtils
import com.er.forever.core.util.BackupZipHelper
import com.er.forever.core.util.DateCalculator
import com.er.forever.data.repository.AuthRepository
import com.er.forever.data.repository.DiaryRepository
import com.er.forever.data.repository.HomeRepository
import com.er.forever.data.repository.HouseRepository
import com.er.forever.data.repository.PinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named

data class ProfileUiState(
    val selfNickname: String = "",
    val selfEmail: String = "",
    val selfAvatarUrl: String? = null,
    val selfBirthday: String = "",
    val selfBirthdayLunar: Boolean = false,
    val selfIsPro: Boolean = false,
    val selfBadgeText: String = "",
    val availableBadges: List<String> = emptyList(),
    val equippedBadgePreference: String = "",
    val proBadgeStyle: ProBadgeStyle = ProBadgeStyle.BLACK_GOLD,
    val trialNoticeEnabled: Boolean = false,
    val trialRemainingDays: Int? = null,
    val partnerNickname: String = "",
    val partnerEmail: String = "",
    val partnerAvatarUrl: String? = null,
    val partnerBirthday: String = "",
    val partnerBirthdayLunar: Boolean = false,
    val partnerIsPro: Boolean = false,
    val partnerBadgeText: String = "",
    val partnerEquippedBadge: String = "",
    val partnerProBadgeStyle: ProBadgeStyle = ProBadgeStyle.BLACK_GOLD,
    val isBotPartner: Boolean = false,
    val homeTitle: String = "我们俩",
    val baseUrl: String = "",
    val themePalette: ErThemePalette = ErThemePalette.ROSE,
    val themeMode: ErThemeMode = ErThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val homeCardStyle: HomeCardStyle = HomeCardStyle(),
    val appBackgroundStyle: AppBackgroundStyle = AppBackgroundStyle(),
    val liquidGlassEnabled: Boolean = false,
    val liquidGlassStyle: LiquidGlassStyle = LiquidGlassStyle(),
    val homeLayout: List<HomeModuleConfig> = PersonalizationDefaults.DEFAULT_HOME_LAYOUT,
    val customMoods: List<CustomMoodItem> = PersonalizationDefaults.DEFAULT_HOME_MOODS,
    val diaryMoodTags: List<String> = PersonalizationDefaults.DEFAULT_DIARY_MOOD_TAGS,
    val diaryWeatherTags: List<String> = PersonalizationDefaults.DEFAULT_DIARY_WEATHER_TAGS,
    val pushEnabled: Boolean = true,
    val cacheSizeText: String = "0.0 MB",
    val versionText: String = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
    val availableUpdate: AppVersionDto? = null,
    val isCheckingUpdate: Boolean = false,
    val passwordCodeCountdown: Int = 0,
    val isSendingPasswordCode: Boolean = false,
    val isBackupBusy: Boolean = false,
    val backupProgressText: String? = null,
    val importPreview: BackupPreviewSummary? = null,
    val isSaving: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
) {
    val hasBadge: Boolean get() = availableBadges.isNotEmpty()
    val equippedBadgeText: String?
        get() {
            if (availableBadges.isEmpty()) return null
            if (equippedBadgePreference == SessionManager.BADGE_EQUIPPED_NONE) return null
            if (equippedBadgePreference.isNotBlank() && equippedBadgePreference in availableBadges) {
                return equippedBadgePreference
            }
            // 默认优先展示 PRO（若无 PRO 则展示第一个特殊铭牌）
            return availableBadges.first()
        }
    val initialEquippedSelection: String
        get() = if (equippedBadgePreference == SessionManager.BADGE_EQUIPPED_NONE) {
            SessionManager.BADGE_EQUIPPED_NONE
        } else {
            equippedBadgeText ?: availableBadges.firstOrNull().orEmpty()
        }
    val displayBadgeText: String get() = equippedBadgeText ?: availableBadges.firstOrNull() ?: "PRO"
    val showFreeTrialBadge: Boolean get() = trialNoticeEnabled && !hasBadge && trialRemainingDays != null
    val partnerDisplayBadgeText: String?
        get() {
            val list = mutableListOf<String>()
            if (partnerIsPro) list.add("PRO")
            partnerBadgeText.split(Regex("[,，\\n\\r]+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .forEach { badge ->
                    if (list.none { it.equals(badge, ignoreCase = true) }) {
                        list.add(badge)
                    }
                }
            if (list.isEmpty()) return null
            if (partnerEquippedBadge == SessionManager.BADGE_EQUIPPED_NONE) return null
            if (partnerEquippedBadge.isNotBlank() && partnerEquippedBadge in list) {
                return partnerEquippedBadge
            }
            return list.first()
        }
}

private data class ProfileControlState(
    val cacheSizeText: String = "计算中...",
    val availableUpdate: AppVersionDto? = null,
    val isCheckingUpdate: Boolean = false,
    val passwordCodeCountdown: Int = 0,
    val isSendingPasswordCode: Boolean = false,
    val isBackupBusy: Boolean = false,
    val backupProgressText: String? = null,
    val importPreview: BackupPreviewSummary? = null,
    val isSaving: Boolean = false,
    val isUploadingAvatar: Boolean = false,
    val message: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
    private val pushManager: PushManager,
    private val api: PocketBaseApi,
    @Named("plain") private val plainOkHttpClient: OkHttpClient,
    private val homeRepository: HomeRepository,
    private val diaryRepository: DiaryRepository,
    private val houseRepository: HouseRepository,
    private val pinRepository: PinRepository,
    val updateManager: UpdateManager
) : ViewModel() {

    private val controlState = MutableStateFlow(ProfileControlState())
    private var passwordCountdownJob: Job? = null

    init {
        refreshCacheSize()
    }

    private val dataFlow = combine(
        authRepository.sessionFlow,
        authRepository.selfUserFlow,
        authRepository.partnerUserFlow,
        authRepository.coupleFlow
    ) { session, selfUser, partnerUser, couple ->
        val avatarUrl = AvatarUtils.buildAvatarUrl(
            baseUrl = session.baseUrl,
            userId = selfUser?.id ?: session.userId,
            avatar = selfUser?.avatar.orEmpty(),
            avatarKey = selfUser?.avatarKey.orEmpty()
        )
        val isPro = selfUser?.isPro == true
        val rawBadgeText = selfUser?.badgeText.orEmpty()
        val availableBadges = buildAvailableBadges(isPro = isPro, rawBadgeText = rawBadgeText)
        ProfileUiState(
            selfNickname = selfUser?.nickname?.ifBlank { session.nickname } ?: session.nickname,
            selfEmail = selfUser?.email?.ifBlank { session.email } ?: session.email,
            selfAvatarUrl = avatarUrl,
            selfBirthday = selfUser?.birthday.orEmpty(),
            selfBirthdayLunar = selfUser?.birthdayLunar ?: false,
            selfIsPro = isPro,
            selfBadgeText = rawBadgeText,
            availableBadges = availableBadges,
            equippedBadgePreference = session.equippedBadge,
            proBadgeStyle = ProBadgeStyle.fromKey(session.proBadgeStyle),
            trialNoticeEnabled = session.trialNoticeEnabled,
            trialRemainingDays = computeTrialRemainingDays(selfUser?.created.orEmpty()),
            partnerNickname = partnerUser?.nickname.orEmpty(),
            partnerEmail = partnerUser?.email.orEmpty(),
            partnerAvatarUrl = AvatarUtils.buildAvatarUrl(
                baseUrl = session.baseUrl,
                userId = partnerUser?.id.orEmpty(),
                avatar = partnerUser?.avatar.orEmpty(),
                avatarKey = partnerUser?.avatarKey.orEmpty()
            ),
            partnerBirthday = partnerUser?.birthday.orEmpty(),
            partnerBirthdayLunar = partnerUser?.birthdayLunar ?: false,
            partnerIsPro = partnerUser?.isPro == true,
            partnerBadgeText = partnerUser?.badgeText.orEmpty(),
            partnerEquippedBadge = partnerUser?.equippedBadge.orEmpty(),
            partnerProBadgeStyle = ProBadgeStyle.fromKey(partnerUser?.proBadgeStyle),
            isBotPartner = couple?.isBotPartner == true || partnerUser?.isBot == true,
            homeTitle = couple?.homeTitle?.ifBlank { "我们俩" } ?: "我们俩",
            baseUrl = session.baseUrl,
            themePalette = ErThemePalette.fromKey(session.themePalette),
            themeMode = ErThemeMode.fromKey(session.themeMode),
            appLanguage = AppLanguage.fromKey(session.appLanguage),
            homeCardStyle = session.homeCardStyle,
            appBackgroundStyle = session.appBackgroundStyle,
            liquidGlassEnabled = session.liquidGlassStyle.enabled,
            liquidGlassStyle = session.liquidGlassStyle,
            homeLayout = PersonalizationDefaults.decodeHomeLayout(session.homeLayoutJson),
            customMoods = PersonalizationDefaults.decodeCustomMoods(couple?.customMoodsJson.orEmpty()),
            diaryMoodTags = PersonalizationDefaults.decodeStringTags(
                couple?.diaryMoodTagsJson.orEmpty(),
                PersonalizationDefaults.DEFAULT_DIARY_MOOD_TAGS
            ),
            diaryWeatherTags = PersonalizationDefaults.decodeStringTags(
                couple?.diaryWeatherTagsJson.orEmpty(),
                PersonalizationDefaults.DEFAULT_DIARY_WEATHER_TAGS
            ),
            pushEnabled = session.pushEnabled
        )
    }

    val uiState: StateFlow<ProfileUiState> = combine(
        dataFlow,
        controlState
    ) { data, ctrl ->
        data.copy(
            cacheSizeText = ctrl.cacheSizeText,
            availableUpdate = ctrl.availableUpdate,
            isCheckingUpdate = ctrl.isCheckingUpdate,
            passwordCodeCountdown = ctrl.passwordCodeCountdown,
            isSendingPasswordCode = ctrl.isSendingPasswordCode,
            isBackupBusy = ctrl.isBackupBusy,
            backupProgressText = ctrl.backupProgressText,
            importPreview = ctrl.importPreview,
            isSaving = ctrl.isSaving,
            isUploadingAvatar = ctrl.isUploadingAvatar,
            message = ctrl.message,
            errorMessage = ctrl.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun refreshUserStatus() {
        viewModelScope.launch {
            authRepository.fetchCoupleMe()
        }
    }

    fun uploadAvatar(uri: Uri) {
        viewModelScope.launch {
            controlState.update { it.copy(isUploadingAvatar = true, message = null, errorMessage = null) }
            authRepository.uploadAvatar(uri)
                .onSuccess {
                    controlState.update { it.copy(isUploadingAvatar = false, message = "头像已更新") }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isUploadingAvatar = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun updateBotPartner(nickname: String, avatarUri: Uri?) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            authRepository.updateBotPartner(nickname = nickname, avatarUri = avatarUri)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "人机伴侣资料已更新") }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun updateProfile(
        nickname: String,
        birthday: String,
        birthdayLunar: Boolean,
        avatarUri: Uri? = null,
        proBadgeStyle: ProBadgeStyle? = null,
        equippedBadge: String? = null,
        onDone: () -> Unit
    ) {
        if (nickname.isBlank()) {
            controlState.update { it.copy(errorMessage = "昵称不能为空") }
            return
        }
        val trimmedBirthday = birthday.trim()
        if (trimmedBirthday.isNotEmpty() && DateCalculator.parseLocalDateOrNull(trimmedBirthday) == null) {
            controlState.update { it.copy(errorMessage = "生日格式需为 YYYY-MM-DD") }
            return
        }

        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            runCatching {
                val badgeToSave = if (uiState.value.hasBadge) {
                    equippedBadge ?: uiState.value.equippedBadgePreference
                } else {
                    null
                }
                val styleToSave = if (uiState.value.hasBadge) {
                    (proBadgeStyle ?: uiState.value.proBadgeStyle).key
                } else {
                    null
                }
                if (badgeToSave != null) {
                    sessionManager.updateEquippedBadge(badgeToSave)
                }
                if (styleToSave != null) {
                    sessionManager.updateProBadgeStyle(styleToSave)
                }
                if (avatarUri != null) {
                    authRepository.uploadAvatar(avatarUri).getOrThrow()
                }
                authRepository.updateProfile(
                    nickname = nickname,
                    birthday = birthday,
                    birthdayLunar = birthdayLunar,
                    equippedBadge = badgeToSave,
                    proBadgeStyle = styleToSave
                ).getOrThrow()
            }.onSuccess {
                controlState.update { it.copy(isSaving = false, message = "个人信息已保存") }
                onDone()
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = NetworkErrorMapper.toMessage(throwable)
                    )
                }
            }
        }
    }

    fun selectThemePalette(palette: ErThemePalette) {
        viewModelScope.launch {
            sessionManager.updateThemePalette(palette)
        }
    }

    fun selectThemeMode(mode: ErThemeMode) {
        viewModelScope.launch {
            sessionManager.updateThemeMode(mode)
        }
    }

    fun selectLanguage(language: AppLanguage) {
        viewModelScope.launch {
            sessionManager.updateAppLanguage(language.name)
        }
    }

    fun updateHomeCardStyle(style: HomeCardStyle) {
        viewModelScope.launch {
            sessionManager.updateHomeCardStyle(style)
        }
    }

    fun updateAppBackgroundStyle(style: AppBackgroundStyle) {
        viewModelScope.launch {
            sessionManager.updateAppBackgroundStyle(style)
        }
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        viewModelScope.launch {
            sessionManager.setLiquidGlassEnabled(enabled)
        }
    }

    fun updateLiquidGlassStyle(style: LiquidGlassStyle) {
        viewModelScope.launch {
            sessionManager.updateLiquidGlassStyle(style)
        }
    }

    fun saveCustomAppBackgroundImage(uri: Uri, currentStyle: AppBackgroundStyle) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            runCatching {
                val filePath = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("无法读取所选图片")
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                    var sample = 1
                    while (maxDim / sample > 2048) sample *= 2
                    val decoded = BitmapFactory.decodeByteArray(
                        bytes,
                        0,
                        bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    ) ?: throw IllegalStateException("图片解码失败")

                    val scale = minOf(1600f / decoded.width, 1600f / decoded.height, 1f)
                    val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                    val scaled = if (scale < 1f) {
                        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                            if (it != decoded) decoded.recycle()
                        }
                    } else {
                        decoded
                    }

                    context.filesDir.listFiles()?.forEach { f ->
                        if (f.name.startsWith("app_bg_custom_") && f.name.endsWith(".jpg")) {
                            f.delete()
                        }
                    }
                    val outFile = File(context.filesDir, "app_bg_custom_${System.currentTimeMillis()}.jpg")
                    outFile.outputStream().use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    }
                    scaled.recycle()
                    outFile.absolutePath
                }

                sessionManager.updateAppBackgroundStyle(
                    currentStyle.copy(
                        type = AppBackgroundType.CUSTOM_IMAGE,
                        customImagePath = filePath
                    )
                )
            }.onSuccess {
                controlState.update { it.copy(isSaving = false, message = "已应用本地背景图片") }
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = throwable.message ?: "保存背景图片失败"
                    )
                }
            }
        }
    }

    fun saveHomeCardImage(uri: Uri, currentStyle: HomeCardStyle) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            runCatching {
                val (filePath, luminance) = withContext(Dispatchers.IO) {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("无法读取所选图片")
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
                    var sample = 1
                    while (maxDim / sample > 2048) sample *= 2
                    val decoded = BitmapFactory.decodeByteArray(
                        bytes,
                        0,
                        bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    ) ?: throw IllegalStateException("图片解码失败")

                    val scale = minOf(1280f / decoded.width, 1280f / decoded.height, 1f)
                    val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
                    val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
                    val scaled = if (scale < 1f) {
                        Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                            if (it != decoded) decoded.recycle()
                        }
                    } else {
                        decoded
                    }

                    val lum = computeBitmapLuminance(scaled)
                    context.filesDir.listFiles()?.forEach { f ->
                        if (f.name.startsWith("home_card_bg_") && f.name.endsWith(".jpg")) {
                            f.delete()
                        }
                    }
                    val outFile = File(context.filesDir, "home_card_bg_${System.currentTimeMillis()}.jpg")
                    outFile.outputStream().use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                    }
                    scaled.recycle()
                    Pair(outFile.absolutePath, lum)
                }

                sessionManager.updateHomeCardStyle(
                    currentStyle.copy(
                        bgType = HomeCardBgType.IMAGE,
                        imagePath = filePath,
                        imageLuminance = luminance
                    )
                )
            }.onSuccess {
                controlState.update { it.copy(isSaving = false, message = "已应用相册背景图") }
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = throwable.message ?: "保存背景图失败"
                    )
                }
            }
        }
    }

    private fun computeBitmapLuminance(bitmap: Bitmap): Float {
        val sample = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        var sum = 0.0
        val count = 24 * 24
        for (y in 0 until 24) {
            for (x in 0 until 24) {
                val pixel = sample.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                sum += (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
            }
        }
        if (sample != bitmap) sample.recycle()
        return (sum / count).toFloat().coerceIn(0f, 1f)
    }

    fun updateHomeTitle(title: String, onDone: () -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            authRepository.updateHomeTitle(title)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "首页顶栏文字已同步更新") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun setPushEnabled(enabled: Boolean) {
        viewModelScope.launch {
            pushManager.setPushEnabled(enabled)
                .onSuccess {
                    controlState.update {
                        it.copy(message = if (enabled) "已开启推送通知" else "已关闭推送通知")
                    }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    fun sendTestPush() {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            pushManager.sendTestPush()
                .onSuccess { res ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            message = if (res.ok) "测试推送已发出，请留意通知栏" else "推送未成功：${res.detail}"
                        )
                    }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun refreshCacheSize() {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                dirSize(File(context.cacheDir, "image_cache")) +
                    dirSize(File(context.cacheDir, "updates"))
            }
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            controlState.update {
                it.copy(cacheSizeText = String.format(Locale.US, "%.1f MB", mb))
            }
        }
    }

    fun clearImageCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { context.imageLoader.diskCache?.clear() }
                File(context.cacheDir, "image_cache").deleteRecursively()
                File(context.cacheDir, "updates").deleteRecursively()
            }
            runCatching { context.imageLoader.memoryCache?.clear() }
            refreshCacheSize()
            controlState.update { it.copy(message = "本地图片缓存已清理") }
        }
    }

    fun checkForUpdate() {
        viewModelScope.launch {
            controlState.update { it.copy(isCheckingUpdate = true, message = null, errorMessage = null) }
            updateManager.checkForUpdate()
                .onSuccess { dto ->
                    if (dto != null) {
                        controlState.update { it.copy(isCheckingUpdate = false, availableUpdate = dto) }
                    } else {
                        controlState.update { it.copy(isCheckingUpdate = false, message = "当前已是最新版本") }
                    }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun dismissUpdateDialog() {
        controlState.update { it.copy(availableUpdate = null) }
    }

    fun updateBaseUrl(rawUrl: String, onDone: () -> Unit) {
        if (rawUrl.isBlank()) {
            controlState.update { it.copy(errorMessage = "服务器地址不能为空") }
            return
        }
        viewModelScope.launch {
            sessionManager.updateBaseUrl(rawUrl)
            controlState.update { it.copy(message = "服务器地址已更新") }
            onDone()
        }
    }

    fun unbindCouple(onDone: () -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, errorMessage = null) }
            authRepository.unbindCouple()
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "已解除伴侣绑定") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun sendChangePasswordCode() {
        val ctrl = controlState.value
        if (ctrl.isSendingPasswordCode || ctrl.passwordCodeCountdown > 0) return

        viewModelScope.launch {
            controlState.update { it.copy(isSendingPasswordCode = true, message = null, errorMessage = null) }
            authRepository.sendEmailCode(email = "", purpose = "change_password")
                .onSuccess { msg ->
                    controlState.update {
                        it.copy(
                            isSendingPasswordCode = false,
                            message = "$msg（10 分钟内有效）"
                        )
                    }
                    passwordCountdownJob?.cancel()
                    passwordCountdownJob = viewModelScope.launch {
                        for (sec in 60 downTo 1) {
                            controlState.update { it.copy(passwordCodeCountdown = sec) }
                            delay(1_000)
                        }
                        controlState.update { it.copy(passwordCodeCountdown = 0) }
                    }
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSendingPasswordCode = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    fun changePassword(
        code: String,
        newPassword: String,
        confirmPassword: String,
        onDone: () -> Unit
    ) {
        if (code.trim().length != 6) {
            controlState.update { it.copy(errorMessage = "请输入 6 位邮箱验证码") }
            return
        }
        if (newPassword.length < 8) {
            controlState.update { it.copy(errorMessage = "新密码长度至少需要 8 位") }
            return
        }
        if (newPassword != confirmPassword) {
            controlState.update { it.copy(errorMessage = "两次输入的新密码不一致") }
            return
        }

        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            authRepository.changePasswordWithCode(code = code.trim(), newPassword = newPassword)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "密码已修改") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = NetworkErrorMapper.toMessage(throwable)
                        )
                    }
                }
        }
    }

    private fun dirSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSize(it) } ?: 0L
    }

    fun showMessage(msg: String) {
        controlState.update { it.copy(message = msg, errorMessage = null) }
    }

    fun clearMessage() {
        controlState.update { it.copy(message = null, errorMessage = null) }
    }

    fun exportBackupToUri(uri: Uri, modules: List<String>, onDone: () -> Unit) {
        if (modules.isEmpty()) {
            controlState.update { it.copy(errorMessage = "请至少选择一个导出模块") }
            return
        }
        viewModelScope.launch {
            controlState.update { it.copy(isBackupBusy = true, message = null, errorMessage = null) }
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    api.exportBackup(ExportBackupRequest(modules)).string()
                }
                val formatted = JSONObject(raw).toString(2)
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(formatted.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("无法写入所选文件")
                }
            }.onSuccess {
                controlState.update { it.copy(isBackupBusy = false, message = "备份已导出保存") }
                onDone()
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isBackupBusy = false,
                        errorMessage = NetworkErrorMapper.toMessage(throwable)
                    )
                }
            }
        }
    }

    fun exportBackupZipToUri(uri: Uri, modules: List<String>, onDone: () -> Unit) {
        if (modules.isEmpty()) {
            controlState.update { it.copy(errorMessage = "请至少选择一个导出模块") }
            return
        }
        viewModelScope.launch {
            controlState.update {
                it.copy(
                    isBackupBusy = true,
                    backupProgressText = "正在导出备份数据...",
                    message = null,
                    errorMessage = null
                )
            }
            runCatching {
                val raw = withContext(Dispatchers.IO) {
                    api.exportBackup(ExportBackupRequest(modules)).string()
                }
                withContext(Dispatchers.IO) {
                    BackupZipHelper.writeZipBackup(
                        context = context,
                        uri = uri,
                        rawJson = raw,
                        plainClient = plainOkHttpClient,
                        onProgress = { progress ->
                            controlState.update { it.copy(backupProgressText = progress) }
                        }
                    )
                }
            }.onSuccess { stats ->
                val tip = if (stats.failedCount > 0) {
                    "ZIP 备份已保存（${stats.downloadedCount} 个媒体成功，${stats.failedCount} 个跳过）"
                } else if (stats.downloadedCount > 0) {
                    "ZIP 备份已保存（含 ${stats.downloadedCount} 个媒体文件）"
                } else {
                    "ZIP 备份已导出保存"
                }
                controlState.update {
                    it.copy(isBackupBusy = false, backupProgressText = null, message = tip)
                }
                onDone()
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isBackupBusy = false,
                        backupProgressText = null,
                        errorMessage = NetworkErrorMapper.toMessage(throwable)
                    )
                }
            }
        }
    }

    fun parseBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            controlState.update {
                it.copy(
                    isBackupBusy = true,
                    backupProgressText = "正在解析备份文件...",
                    message = null,
                    errorMessage = null
                )
            }
            runCatching {
                val parsed = withContext(Dispatchers.IO) {
                    BackupZipHelper.readAndInspectBackup(context, uri)
                }
                val root = JSONObject(parsed.rawJson)
                if (root.optInt("schema_version", 0) != 1 || !root.has("data")) {
                    throw IllegalStateException("不支持的备份文件格式")
                }
                val data = root.getJSONObject("data")
                val counts = buildList {
                    data.optJSONArray("anniversaries")?.let { add("纪念日" to it.length()) }
                    data.optJSONArray("moods")?.let { add("心情记录" to it.length()) }
                    data.optJSONArray("diaries")?.let { add("日记" to it.length()) }
                    data.optJSONArray("diary_comments")?.let { add("日记评论" to it.length()) }
                    data.optJSONArray("pins")?.let { add("地图足迹" to it.length()) }
                    data.optJSONArray("todos")?.let { add("待办事项" to it.length()) }
                    data.optJSONArray("chore_logs")?.let { add("家务打卡" to it.length()) }
                    data.optJSONArray("rewards")?.let { add("奖励商品" to it.length()) }
                    data.optJSONArray("coupons")?.let { add("券包记录" to it.length()) }
                    data.optJSONArray("points_ledger")?.let { add("积分流水" to it.length()) }
                }
                BackupPreviewSummary(
                    rawJson = parsed.rawJson,
                    exportedAt = DateCalculator.formatUtcToLocalDateTime(
                        root.optString("exported_at"),
                        "yyyy-MM-dd HH:mm:ss"
                    ),
                    moduleCounts = counts,
                    totalRecords = counts.sumOf { it.second },
                    isZip = parsed.isZip,
                    sourceUri = if (parsed.isZip) uri else null,
                    mediaCount = parsed.mediaCount
                )
            }.onSuccess { preview ->
                controlState.update {
                    it.copy(isBackupBusy = false, backupProgressText = null, importPreview = preview)
                }
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isBackupBusy = false,
                        backupProgressText = null,
                        errorMessage = throwable.message ?: "解析备份文件失败"
                    )
                }
            }
        }
    }

    fun dismissImportPreview() {
        controlState.update { it.copy(importPreview = null) }
    }

    fun confirmImportBackup(onDone: () -> Unit) {
        val preview = controlState.value.importPreview ?: return
        viewModelScope.launch {
            controlState.update {
                it.copy(
                    isBackupBusy = true,
                    backupProgressText = if (preview.isZip) "准备上传备份媒体..." else "正在导入数据...",
                    message = null,
                    errorMessage = null
                )
            }
            runCatching {
                val finalJson = if (preview.isZip && preview.sourceUri != null) {
                    withContext(Dispatchers.IO) {
                        BackupZipHelper.prepareZipImportJson(
                            context = context,
                            uri = preview.sourceUri,
                            rawJson = preview.rawJson,
                            api = api,
                            plainClient = plainOkHttpClient,
                            onProgress = { progress ->
                                controlState.update { it.copy(backupProgressText = progress) }
                            }
                        )
                    }
                } else {
                    preview.rawJson
                }
                controlState.update { it.copy(backupProgressText = "正在写入恢复数据...") }
                val body = finalJson.toRequestBody("application/json; charset=utf-8".toMediaType())
                val res = api.importBackup(body)
                coroutineScope {
                    listOf(
                        async { runCatching { homeRepository.refreshHomeData() } },
                        async { runCatching { diaryRepository.refreshDiaries() } },
                        async { runCatching { houseRepository.refreshAll() } },
                        async { runCatching { pinRepository.refreshPins() } }
                    ).awaitAll()
                }
                res
            }.onSuccess { res ->
                controlState.update {
                    it.copy(
                        isBackupBusy = false,
                        backupProgressText = null,
                        importPreview = null,
                        message = res.detail.ifBlank { "导入完成：新增 ${res.totalImported} 条，跳过重复 ${res.totalSkipped} 条" }
                    )
                }
                onDone()
            }.onFailure { throwable ->
                controlState.update {
                    it.copy(
                        isBackupBusy = false,
                        backupProgressText = null,
                        errorMessage = NetworkErrorMapper.toMessage(throwable)
                    )
                }
            }
        }
    }

    fun toggleHomeModuleVisibility(key: String) {
        val updated = uiState.value.homeLayout.map {
            if (it.key == key) it.copy(visible = !it.visible) else it
        }
        viewModelScope.launch {
            sessionManager.updateHomeLayout(PersonalizationDefaults.encodeHomeLayout(updated))
        }
    }

    fun moveHomeModule(key: String, delta: Int) {
        val current = uiState.value.homeLayout.toMutableList()
        val idx = current.indexOfFirst { it.key == key }
        val target = idx + delta
        if (idx == -1 || target !in current.indices) return
        val item = current.removeAt(idx)
        current.add(target, item)
        viewModelScope.launch {
            sessionManager.updateHomeLayout(PersonalizationDefaults.encodeHomeLayout(current))
        }
    }

    fun resetHomeLayout() {
        viewModelScope.launch {
            sessionManager.updateHomeLayout("")
            controlState.update { it.copy(message = "已恢复默认首页布局") }
        }
    }

    fun saveCustomMoods(items: List<CustomMoodItem>, onDone: () -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            authRepository.updateCustomTags(customMoods = items.take(8))
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "自定义心情已同步") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(isSaving = false, errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    fun saveDiaryTags(moods: List<String>, weathers: List<String>, onDone: () -> Unit) {
        viewModelScope.launch {
            controlState.update { it.copy(isSaving = true, message = null, errorMessage = null) }
            authRepository.updateCustomTags(diaryMoodTags = moods, diaryWeatherTags = weathers)
                .onSuccess {
                    controlState.update { it.copy(isSaving = false, message = "日记标签已同步") }
                    onDone()
                }
                .onFailure { throwable ->
                    controlState.update {
                        it.copy(isSaving = false, errorMessage = NetworkErrorMapper.toMessage(throwable))
                    }
                }
        }
    }

    private fun buildAvailableBadges(isPro: Boolean, rawBadgeText: String): List<String> {
        val list = mutableListOf<String>()
        if (isPro) {
            list.add("PRO")
        }
        rawBadgeText.split(Regex("[,，\\n\\r]+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { badge ->
                if (list.none { it.equals(badge, ignoreCase = true) }) {
                    list.add(badge)
                }
            }
        return list
    }

    private fun computeTrialRemainingDays(createdRaw: String): Int? {
        val localDateStr = DateCalculator.formatUtcToLocalDate(createdRaw)
        val createdDate = DateCalculator.parseLocalDateOrNull(localDateStr) ?: return null
        val elapsedDays = ChronoUnit.DAYS.between(createdDate, LocalDate.now()).coerceAtLeast(0L).toInt()
        return (30 - elapsedDays).coerceAtLeast(0)
    }
}
