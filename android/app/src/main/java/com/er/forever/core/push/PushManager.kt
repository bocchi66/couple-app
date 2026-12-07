package com.er.forever.core.push

import android.content.Context
import android.os.Build
import cn.jpush.android.api.JPushInterface
import com.er.forever.core.datastore.SessionManager
import com.er.forever.core.network.PocketBaseApi
import com.er.forever.core.network.dto.RegisterPushRequest
import com.er.forever.core.network.dto.TestPushResponse
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PushManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: PocketBaseApi,
    private val sessionManager: SessionManager,
    private val navigationBus: PushNavigationBus
) {
    init {
        PushNavigationBus.bind(navigationBus)
    }

    suspend fun syncDeviceToken(forceEnabled: Boolean? = null): Result<Unit> = runCatching {
        val session = sessionManager.sessionFlow.first()
        if (!session.isLoggedIn) return@runCatching
        val enabled = forceEnabled ?: session.pushEnabled

        if (enabled) {
            runCatching { JPushInterface.resumePush(context) }
        } else {
            runCatching { JPushInterface.stopPush(context) }
        }

        val regId = navigationBus.registrationId.value
            ?: runCatching { JPushInterface.getRegistrationID(context) }.getOrNull().orEmpty()
        if (regId.isBlank()) return@runCatching

        api.registerPushDevice(
            RegisterPushRequest(
                registrationId = regId,
                brand = Build.MANUFACTURER.orEmpty().take(40),
                enabled = enabled
            )
        )
    }

    suspend fun setPushEnabled(enabled: Boolean): Result<Unit> {
        sessionManager.setPushEnabled(enabled)
        return syncDeviceToken(forceEnabled = enabled)
    }

    suspend fun sendTestPush(): Result<TestPushResponse> = runCatching {
        syncDeviceToken(forceEnabled = true)
        api.sendTestPush()
    }
}
