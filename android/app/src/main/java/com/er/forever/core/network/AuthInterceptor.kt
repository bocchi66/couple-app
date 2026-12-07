package com.er.forever.core.network

import com.er.forever.core.datastore.SessionManager
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthInterceptor @Inject constructor(
    private val sessionManager: SessionManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()

        val targetBase = sessionManager.currentBaseUrl.toHttpUrlOrNull()
        if (targetBase != null) {
            val newUrl = original.url.newBuilder()
                .scheme(targetBase.scheme)
                .host(targetBase.host)
                .port(targetBase.port)
                .build()
            builder.url(newUrl)
        }

        val token = sessionManager.currentToken
        if (token.isNotBlank() && original.header("Authorization").isNullOrBlank()) {
            builder.header("Authorization", token)
        }

        return chain.proceed(builder.build())
    }
}
