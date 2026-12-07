package com.er.forever.core.push

import android.content.Context
import android.content.Intent
import cn.jpush.android.api.NotificationMessage
import cn.jpush.android.service.JPushMessageReceiver
import com.er.forever.MainActivity
import org.json.JSONObject

class ErPushReceiver : JPushMessageReceiver() {

    override fun onRegister(context: Context, registrationId: String) {
        super.onRegister(context, registrationId)
        PushNavigationBus.getOrNull()?.updateRegistrationId(registrationId)
    }

    override fun onNotifyMessageOpened(context: Context, message: NotificationMessage) {
        val targetTab = runCatching {
            val extras = message.notificationExtras
            if (extras.isNullOrBlank()) null
            else JSONObject(extras).optString("target_tab").takeIf { it.isNotBlank() }
        }.getOrNull() ?: "home"

        PushNavigationBus.getOrNull()?.emitTab(targetTab)

        runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_TARGET_TAB, targetTab)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            context.startActivity(intent)
        }
    }

    companion object {
        const val EXTRA_TARGET_TAB = "er_target_tab"
    }
}
