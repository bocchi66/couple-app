package com.er.forever.core.network

import com.er.forever.core.network.dto.PocketBaseErrorResponse
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

object NetworkErrorMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun toMessage(throwable: Throwable): String {
        return when (throwable) {
            is HttpException -> parseHttpException(throwable)
            is IOException -> "网络连接失败，请检查网络或服务器地址"
            else -> throwable.message?.takeIf { it.isNotBlank() } ?: "发生未知错误，请稍后重试"
        }
    }

    private fun parseHttpException(exception: HttpException): String {
        val rawBody = runCatching { exception.response()?.errorBody()?.string() }.getOrNull()
        val parsedMessage = if (!rawBody.isNullOrBlank()) {
            runCatching {
                json.decodeFromString<PocketBaseErrorResponse>(rawBody).message
            }.getOrNull()
        } else {
            null
        }

        if (!parsedMessage.isNullOrBlank()) {
            return when {
                parsedMessage.contains("Failed to authenticate", ignoreCase = true) -> "邮箱或密码不正确"
                parsedMessage.contains("Failed to create record", ignoreCase = true) -> {
                    if (rawBody?.contains("\"email\"", ignoreCase = true) == true) {
                        "该邮箱已被注册或格式有误"
                    } else {
                        "提交失败，请检查内容或伴侣绑定状态"
                    }
                }
                else -> parsedMessage
            }
        }

        return when (exception.code()) {
            400 -> "请求参数有误"
            401 -> "登录已过期，请重新登录"
            403 -> "没有操作权限"
            404 -> "请求的资源不存在"
            in 500..599 -> "服务器暂时开小差了（${exception.code()}）"
            else -> "请求失败（${exception.code()}）"
        }
    }
}
