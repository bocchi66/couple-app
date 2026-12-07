package com.er.forever

import android.app.Application
import cn.jiguang.api.utils.JCollectionAuth
import cn.jpush.android.api.JPushInterface
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ErApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching {
            JCollectionAuth.setAuth(this, true)
            JPushInterface.setDebugMode(BuildConfig.DEBUG)
            JPushInterface.init(this)
        }
    }
}
