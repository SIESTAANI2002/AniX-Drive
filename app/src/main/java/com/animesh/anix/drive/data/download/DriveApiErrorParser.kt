package com.animesh.anix.drive.data.download

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
internal data class DriveErrorEnvelope(
    @Json(name = "error") val error: DriveErrorDetail? = null
)

@JsonClass(generateAdapter = true)
internal data class DriveErrorDetail(
    @Json(name = "code") val code: Int? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "errors") val errors: List<DriveErrorItem>? = null
)

@JsonClass(generateAdapter = true)
internal data class DriveErrorItem(
    @Json(name = "domain") val domain: String? = null,
    @Json(name = "reason") val reason: String? = null,
    @Json(name = "message") val message: String? = null
)

object DriveApiErrorParser {
    private const val MAX_RAW_ERROR_LENGTH = 240

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val adapter by lazy {
        moshi.adapter(DriveErrorEnvelope::class.java)
    }

    fun formatHttpError(
        httpCode: Int,
        statusMessage: String? = null,
        errorBody: String? = null
    ): String {
        val trimmedBody = errorBody?.trim().orEmpty()
        if (trimmedBody.startsWith("{")) {
            val parsed = parseDriveErrorJson(httpCode, trimmedBody)
            if (parsed != null) return parsed
        }

        if (trimmedBody.isNotBlank()) {
            val sanitized = trimmedBody
                .replace(Regex("<[^>]*>"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(MAX_RAW_ERROR_LENGTH)
            if (sanitized.isNotBlank()) {
                return "Google Drive download failed (HTTP $httpCode): $sanitized"
            }
        }

        val cleanStatus = statusMessage?.trim().orEmpty()
        return if (cleanStatus.isNotBlank()) {
            "Google Drive download failed (HTTP $httpCode $cleanStatus)."
        } else {
            "Google Drive download failed (HTTP $httpCode)."
        }
    }

    private fun parseDriveErrorJson(httpCode: Int, jsonText: String): String? {
        return try {
            val envelope = adapter.fromJson(jsonText) ?: return null
            val errorObj = envelope.error ?: return null
            val topMessage = errorObj.message?.trim().orEmpty()
            val status = errorObj.status?.trim().orEmpty()
            val firstError = errorObj.errors?.firstOrNull()
            val reason = firstError?.reason?.trim().orEmpty()
            val detailMessage = firstError?.message?.trim().orEmpty()

            val message = when {
                detailMessage.isNotBlank() && topMessage.isNotBlank() &&
                    !detailMessage.equals(topMessage, ignoreCase = true) -> "$topMessage ($detailMessage)"
                detailMessage.isNotBlank() -> detailMessage
                else -> topMessage
            }

            val qualifier = when {
                reason.isNotBlank() -> reason
                status.isNotBlank() -> status
                else -> ""
            }

            val header = if (qualifier.isNotBlank()) {
                "Google Drive error (HTTP $httpCode, $qualifier)"
            } else {
                "Google Drive error (HTTP $httpCode)"
            }

            when {
                message.isNotBlank() -> "$header: $message"
                qualifier.isNotBlank() -> "$header."
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }
}
