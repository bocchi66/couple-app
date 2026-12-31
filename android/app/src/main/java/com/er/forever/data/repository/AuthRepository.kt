package com.er.forever.data.repository

import android.content.Context
import android.net.Uri
import com.er.forever.BuildConfig
import com.er.forever.core.database.dao.BucketDao
import com.er.forever.core.database.dao.CoupleDao
import com.er.forever.core.database.dao.DiaryDao
import com.er.forever.core.database.dao.HomeDao
import com.er.forever.core.database.dao.HouseDao
import com.er.forever.core.database.dao.PinDao
import com.er.forever.core.database.entity.CoupleEntity
import com.er.forever.core.database.entity.UserEntity
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.datastore.SessionState
import com.er.forever.core.model.BucketCategoryItem
import com.er.forever.core.model.CustomMoodItem
import com.er.forever.core.model.PersonalizationDefaults
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.dto.ChangePasswordWithCodeRequest
import com.er.forever.core.network.dto.CoupleDto
import com.er.forever.core.network.dto.CoupleMeResponse
import com.er.forever.core.network.dto.InviteResponse
import com.er.forever.core.network.dto.JoinCoupleRequest
import com.er.forever.core.network.dto.LoginRequest
import com.er.forever.core.network.dto.PairBotRequest
import com.er.forever.core.network.dto.RegisterWithCodeRequest
import com.er.forever.core.network.dto.SendEmailCodeRequest
import com.er.forever.core.network.dto.UpdateBotRequest
import com.er.forever.core.network.dto.UpdateCustomTagsRequest
import com.er.forever.core.network.dto.UpdateHomeTitleRequest
import com.er.forever.core.network.dto.UpdateProfileRequest
import com.er.forever.core.network.dto.UploadSignRequest
import com.er.forever.core.network.dto.UserDto
import com.er.forever.core.util.AvatarUtils
import com.er.forever.core.util.ImageUploadUtils
import com.er.forever.widget.WidgetSnapshotStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PocketBaseApi,
    @Named("plain") private val plainOkHttpClient: OkHttpClient,
    private val sessionManager: SessionManager,
    private val coupleDao: CoupleDao,
    private val homeDao: HomeDao,
    private val diaryDao: DiaryDao,
    private val houseDao: HouseDao,
    private val pinDao: PinDao,
    private val bucketDao: BucketDao
) {
    val sessionFlow: Flow<SessionState> = sessionManager.sessionFlow
    val coupleFlow: Flow<CoupleEntity?> = coupleDao.observeCouple()
    val selfUserFlow: Flow<UserEntity?> = coupleDao.observeSelfUser()
    val partnerUserFlow: Flow<UserEntity?> = coupleDao.observePartnerUser()

    suspend fun updateBaseUrl(rawUrl: String) {
        sessionManager.updateBaseUrl(rawUrl)
    }

    suspend fun resetToDefaultServer() {
        sessionManager.resetToDefaultServer()
    }

    /**
     * 启动时从 PocketBase `app_config` 集合同步全局默认服务器地址。
     * 仅对未手动自定义私有服务器的用户生效（新安装及官方服务器用户）。
     */
    suspend fun syncRemoteDefaultServerUrl() {
        val session = sessionManager.sessionFlow.first()
        if (session.isCustomServer) return

        val builtInDefault = SessionManager.normalizeBaseUrl(BuildConfig.DEFAULT_BASE_URL)
        val candidates = listOf(
            SessionManager.normalizeBaseUrl(session.baseUrl),
            SessionManager.normalizeBaseUrl(session.remoteDefaultBaseUrl),
            builtInDefault
        ).distinct()

        val shortClient = plainOkHttpClient.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .build()

        withContext(Dispatchers.IO) {
            for (base in candidates) {
                val url = "${base}api/collections/app_config/records?filter=(key='default')&perPage=1"
                val remoteUrl = runCatching {
                    val req = Request.Builder().url(url).get().build()
                    shortClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use ""
                        val bodyStr = resp.body?.string().orEmpty()
                        if (bodyStr.isBlank()) return@use ""
                        val items = JSONObject(bodyStr).optJSONArray("items") ?: return@use ""
                        if (items.length() == 0) return@use ""
                        items.optJSONObject(0)?.optString("default_server_url").orEmpty().trim()
                    }
                }.getOrDefault("")

                if (remoteUrl.startsWith("http://", ignoreCase = true) ||
                    remoteUrl.startsWith("https://", ignoreCase = true)
                ) {
                    sessionManager.applyRemoteDefaultBaseUrl(remoteUrl)
                    return@withContext
                }
            }
        }
    }

    suspend fun sendEmailCode(email: String, purpose: String): Result<String> = runCatching {
        api.sendEmailCode(
            SendEmailCodeRequest(
                email = email.trim(),
                purpose = purpose
            )
        ).message.ifBlank { "验证码已发送至邮箱" }
    }

    suspend fun registerAndLogin(
        email: String,
        password: String,
        nickname: String,
        code: String
    ): Result<CoupleMeResponse> = runCatching {
        api.registerWithCode(
            RegisterWithCodeRequest(
                email = email.trim(),
                password = password,
                passwordConfirm = password,
                nickname = nickname.trim(),
                code = code.trim()
            )
        )
        login(email, password).getOrThrow()
    }

    suspend fun changePasswordWithCode(
        code: String,
        newPassword: String
    ): Result<Unit> = runCatching {
        val res = api.changePasswordWithCode(
            ChangePasswordWithCodeRequest(
                code = code.trim(),
                newPassword = newPassword,
                newPasswordConfirm = newPassword
            )
        )
        if (res.token.isNotBlank()) {
            val session = sessionManager.sessionFlow.first()
            sessionManager.saveAuth(
                token = res.token,
                userId = session.userId,
                email = session.email,
                nickname = session.nickname,
                coupleId = session.coupleId
            )
        }
    }

    suspend fun login(email: String, password: String): Result<CoupleMeResponse> = runCatching {
        val auth = api.login(
            LoginRequest(
                identity = email.trim(),
                password = password
            )
        )
        saveSelfUser(auth.token, auth.record)
        fetchCoupleMe().getOrThrow()
    }

    suspend fun refreshSession(): Result<CoupleMeResponse> = runCatching {
        val auth = api.refreshAuth()
        saveSelfUser(auth.token, auth.record)
        fetchCoupleMe().getOrThrow()
    }

    suspend fun updateProfile(
        nickname: String,
        birthday: String,
        birthdayLunar: Boolean,
        equippedBadge: String? = null,
        proBadgeStyle: String? = null
    ): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val updated = api.updateUserProfile(
            id = session.userId,
            body = UpdateProfileRequest(
                nickname = nickname.trim(),
                birthday = birthday.trim(),
                birthdayLunar = birthdayLunar,
                equippedBadge = equippedBadge,
                proBadgeStyle = proBadgeStyle
            )
        )
        saveSelfUser(session.token, updated)
        val currentSnapshot = WidgetSnapshotStore.read(context)
        WidgetSnapshotStore.saveAndRefresh(
            context,
            currentSnapshot.copy(selfNickname = updated.nickname)
        )
    }

    suspend fun uploadAvatar(uri: Uri): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        val bytes = withContext(Dispatchers.IO) {
            AvatarUtils.compressAvatarToJpeg(context, uri)
        }
        val body = bytes.toRequestBody("image/jpeg".toMediaType())
        val part = MultipartBody.Part.createFormData("avatar", "avatar.jpg", body)
        val updated = api.uploadUserAvatar(session.userId, part)
        saveSelfUser(session.token, updated)
    }

    suspend fun updateHomeTitle(title: String): Result<Unit> = runCatching {
        val response = api.updateHomeTitle(UpdateHomeTitleRequest(homeTitle = title.trim().take(20)))
        upsertCoupleDto(response.couple, pairedFallback = null)
    }

    suspend fun updateCustomTags(
        customMoods: List<CustomMoodItem>? = null,
        diaryMoodTags: List<String>? = null,
        diaryWeatherTags: List<String>? = null,
        bucketCategories: List<BucketCategoryItem>? = null
    ): Result<Unit> = runCatching {
        val response = api.updateCustomTags(
            UpdateCustomTagsRequest(
                customMoods = customMoods,
                diaryMoodTags = diaryMoodTags,
                diaryWeatherTags = diaryWeatherTags,
                bucketCategories = bucketCategories
            )
        )
        upsertCoupleDto(response.couple, pairedFallback = null)
    }

    private suspend fun upsertCoupleDto(couple: CoupleDto, pairedFallback: Boolean?) {
        coupleDao.upsertCouple(
            CoupleEntity(
                id = couple.id,
                userA = couple.userA,
                userB = couple.userB,
                startDate = couple.startDate,
                inviteCode = couple.inviteCode,
                inviteExpires = couple.inviteExpires,
                paired = pairedFallback ?: (couple.userA.isNotBlank() && couple.userB.isNotBlank()),
                homeTitle = couple.homeTitle,
                isBotPartner = couple.isBotPartner,
                customMoodsJson = PersonalizationDefaults.encodeCustomMoods(couple.customMoods),
                diaryMoodTagsJson = PersonalizationDefaults.encodeStringTags(couple.diaryMoodTags),
                diaryWeatherTagsJson = PersonalizationDefaults.encodeStringTags(couple.diaryWeatherTags),
                bucketCategoriesJson = PersonalizationDefaults.encodeBucketCategories(couple.bucketCategories)
            )
        )
    }

    private suspend fun saveSelfUser(token: String, user: UserDto) {
        sessionManager.saveAuth(
            token = token,
            userId = user.id,
            email = user.email,
            nickname = user.nickname,
            coupleId = user.couple
        )
        coupleDao.upsertUsers(
            listOf(
                UserEntity(
                    id = user.id,
                    email = user.email,
                    nickname = user.nickname,
                    avatar = user.avatar,
                    avatarKey = user.avatarKey,
                    birthday = user.birthday,
                    birthdayLunar = user.birthdayLunar,
                    isPro = user.isPro,
                    badgeText = user.badgeText.trim(),
                    equippedBadge = user.equippedBadge.trim(),
                    proBadgeStyle = user.proBadgeStyle.trim(),
                    created = user.created.trim(),
                    isSelf = true
                )
            )
        )
    }

    suspend fun fetchCoupleMe(): Result<CoupleMeResponse> = runCatching {
        val me = api.getCoupleMe()
        syncCoupleCache(me)
        me
    }

    suspend fun sendPresenceHeartbeat() {
        val session = sessionManager.sessionFlow.first()
        if (!session.isLoggedIn) return
        runCatching { api.sendPresenceHeartbeat() }
    }

    suspend fun createInvite(): Result<InviteResponse> = runCatching {
        val invite = api.createInvite()
        sessionManager.updateCoupleId(invite.coupleId)
        val self = sessionManager.sessionFlow.first()
        coupleDao.upsertCouple(
            CoupleEntity(
                id = invite.coupleId,
                userA = self.userId,
                userB = "",
                startDate = "",
                inviteCode = invite.inviteCode,
                inviteExpires = invite.inviteExpires,
                paired = false
            )
        )
        invite
    }

    suspend fun joinCouple(inviteCode: String, startDate: String): Result<CoupleMeResponse> = runCatching {
        val me = api.joinCouple(
            JoinCoupleRequest(
                inviteCode = inviteCode.trim().uppercase(),
                startDate = startDate.trim()
            )
        )
        syncCoupleCache(me)
        me
    }

    suspend fun pairBot(
        nickname: String = "",
        botEmail: String = "",
        startDate: String = ""
    ): Result<CoupleMeResponse> = runCatching {
        val me = api.pairBot(
            PairBotRequest(
                nickname = nickname.trim(),
                avatarKey = "",
                startDate = startDate.trim(),
                botEmail = botEmail.trim()
            )
        )
        syncCoupleCache(me)
        me
    }

    suspend fun updateBotPartner(
        nickname: String? = null,
        avatarUri: Uri? = null
    ): Result<Unit> = runCatching {
        val avatarUrl = if (avatarUri != null) uploadBotAvatar(avatarUri) else null
        val res = api.updateBot(
            UpdateBotRequest(
                nickname = nickname?.trim()?.takeIf { it.isNotBlank() },
                avatarKey = avatarUrl
            )
        )
        val partner = res.partner
        coupleDao.upsertUsers(
            listOf(
                UserEntity(
                    id = partner.id,
                    email = partner.email,
                    nickname = partner.nickname,
                    avatar = partner.avatar,
                    avatarKey = partner.avatarKey,
                    birthday = partner.birthday,
                    birthdayLunar = partner.birthdayLunar,
                    isBot = partner.isBot,
                    isSelf = false
                )
            )
        )
    }

    private suspend fun uploadBotAvatar(uri: Uri): String {
        val bytes = withContext(Dispatchers.IO) {
            AvatarUtils.compressAvatarToJpeg(context, uri)
        }
        val sign = api.signUpload(UploadSignRequest(ext = "jpg"))
        withContext(Dispatchers.IO) {
            ImageUploadUtils.uploadBytesToPresignedUrl(
                plainClient = plainOkHttpClient,
                uploadUrl = sign.uploadUrl,
                bytes = bytes,
                contentType = sign.contentType
            )
        }
        return sign.publicUrl
    }

    private suspend fun clearLocalCoupleData() {
        sessionManager.updateCoupleId("")
        coupleDao.clearCouples()
        coupleDao.clearPartnerUser()
        homeDao.clearAnniversaries()
        homeDao.clearMoods()
        diaryDao.clearDiaries()
        diaryDao.clearComments()
        diaryDao.clearReactions()
        houseDao.clearAll()
        pinDao.clearPins()
        bucketDao.clearItems()
        WidgetSnapshotStore.clearAndRefresh(context)
    }

    suspend fun unbindCouple(): Result<Unit> = runCatching {
        api.unbindCouple()
        clearLocalCoupleData()
    }

    suspend fun logout() {
        sessionManager.clearSession()
        coupleDao.clearCouples()
        coupleDao.clearUsers()
        homeDao.clearAnniversaries()
        homeDao.clearMoods()
        diaryDao.clearDiaries()
        diaryDao.clearComments()
        diaryDao.clearReactions()
        houseDao.clearAll()
        pinDao.clearPins()
        bucketDao.clearItems()
        WidgetSnapshotStore.clearAndRefresh(context)
    }

    private suspend fun syncCoupleCache(me: CoupleMeResponse) {
        me.trialNoticeEnabled?.let { enabled ->
            sessionManager.updateTrialNoticeEnabled(enabled)
        }
        val remoteEquipped = me.selfEquippedBadge?.trim()
        val remoteStyle = me.selfProBadgeStyle?.trim()
        if (!remoteEquipped.isNullOrBlank()) {
            sessionManager.updateEquippedBadge(remoteEquipped)
        }
        if (!remoteStyle.isNullOrBlank()) {
            sessionManager.updateProBadgeStyle(remoteStyle)
        }
        val proFlag = me.selfIsPro
        val badgeText = me.selfBadgeText?.trim()
        val selfCreated = me.selfCreated?.trim()?.takeIf { it.isNotBlank() }
        if (proFlag != null || badgeText != null || selfCreated != null || remoteEquipped != null || remoteStyle != null) {
            val selfUser = coupleDao.observeSelfUser().first()
            if (selfUser != null) {
                val nextPro = proFlag ?: selfUser.isPro
                val nextBadge = badgeText ?: selfUser.badgeText
                val nextCreated = selfCreated ?: selfUser.created
                val nextEquipped = remoteEquipped ?: selfUser.equippedBadge
                val nextStyle = remoteStyle ?: selfUser.proBadgeStyle
                if (selfUser.isPro != nextPro ||
                    selfUser.badgeText != nextBadge ||
                    selfUser.created != nextCreated ||
                    selfUser.equippedBadge != nextEquipped ||
                    selfUser.proBadgeStyle != nextStyle
                ) {
                    coupleDao.upsertUsers(
                        listOf(
                            selfUser.copy(
                                isPro = nextPro,
                                badgeText = nextBadge,
                                created = nextCreated,
                                equippedBadge = nextEquipped,
                                proBadgeStyle = nextStyle
                            )
                        )
                    )
                }
            }
        }
        val couple = me.couple
        if (!me.paired || couple == null) {
            clearLocalCoupleData()
            return
        }
        sessionManager.updateCoupleId(couple.id)
        upsertCoupleDto(couple, pairedFallback = me.paired)

        val partner = me.partner
        if (partner != null) {
            coupleDao.upsertUsers(
                listOf(
                    UserEntity(
                        id = partner.id,
                        email = partner.email,
                        nickname = partner.nickname,
                        avatar = partner.avatar,
                        avatarKey = partner.avatarKey,
                        birthday = partner.birthday,
                        birthdayLunar = partner.birthdayLunar,
                        isBot = partner.isBot,
                        isPro = partner.isPro,
                        badgeText = partner.badgeText.trim(),
                        equippedBadge = partner.equippedBadge.trim(),
                        proBadgeStyle = partner.proBadgeStyle.trim(),
                        isSelf = false
                    )
                )
            )
        }
    }
}
