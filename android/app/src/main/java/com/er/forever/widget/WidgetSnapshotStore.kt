package com.er.forever.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

data class WidgetSnapshot(
    val selfNickname: String = "",
    val partnerNickname: String = "",
    val startDate: String = "",
    val nextEventTitle: String = "",
    val nextEventDate: String = ""
)

object WidgetSnapshotStore {
    private const val PREF_NAME = "er_widget_snapshot"
    private const val KEY_SELF = "self_nickname"
    private const val KEY_PARTNER = "partner_nickname"
    private const val KEY_START_DATE = "start_date"
    private const val KEY_NEXT_TITLE = "next_event_title"
    private const val KEY_NEXT_DATE = "next_event_date"

    fun read(context: Context): WidgetSnapshot {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return WidgetSnapshot(
            selfNickname = prefs.getString(KEY_SELF, "").orEmpty(),
            partnerNickname = prefs.getString(KEY_PARTNER, "").orEmpty(),
            startDate = prefs.getString(KEY_START_DATE, "").orEmpty(),
            nextEventTitle = prefs.getString(KEY_NEXT_TITLE, "").orEmpty(),
            nextEventDate = prefs.getString(KEY_NEXT_DATE, "").orEmpty()
        )
    }

    suspend fun saveAndRefresh(context: Context, snapshot: WidgetSnapshot) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SELF, snapshot.selfNickname)
            .putString(KEY_PARTNER, snapshot.partnerNickname)
            .putString(KEY_START_DATE, snapshot.startDate)
            .putString(KEY_NEXT_TITLE, snapshot.nextEventTitle)
            .putString(KEY_NEXT_DATE, snapshot.nextEventDate)
            .apply()
        runCatching {
            ErWidget().updateAll(context)
        }
    }

    suspend fun clearAndRefresh(context: Context) {
        saveAndRefresh(context, WidgetSnapshot())
    }
}
