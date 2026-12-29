package com.animesh.anix.drive.data.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.security.MessageDigest

data class AppSigningFingerprints(
    val packageName: String,
    val sha1: String,
    val sha256: String
)

object AppSigningInfo {
    const val FALLBACK_PACKAGE_NAME = "com.animesh.anix.drive"
    const val FALLBACK_SHA1 = "39:D5:D2:A9:93:04:38:6E:7E:96:41:D6:CD:88:1F:BA:8F:C7:EF:84"
    const val FALLBACK_SHA256 =
        "CB:F0:BF:02:FB:AF:3E:8E:71:2E:1C:65:EE:54:D4:04:5B:79:E6:0A:5B:7B:F7:8E:E9:5C:00:49:2A:5C:DA:76"

    fun getFingerprints(context: Context): AppSigningFingerprints {
        val packageName = context.packageName.ifBlank { FALLBACK_PACKAGE_NAME }
        val certBytes = runCatching {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
                val signers = info.signingInfo?.let { si ->
                    if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
                }
                signers?.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                info.signatures?.firstOrNull()?.toByteArray()
            }
        }.getOrNull()

        if (certBytes == null || certBytes.isEmpty()) {
            return AppSigningFingerprints(
                packageName = packageName,
                sha1 = FALLBACK_SHA1,
                sha256 = FALLBACK_SHA256
            )
        }

        return AppSigningFingerprints(
            packageName = packageName,
            sha1 = formatDigest(certBytes, "SHA-1"),
            sha256 = formatDigest(certBytes, "SHA-256")
        )
    }

    internal fun formatDigest(certBytes: ByteArray, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(certBytes)
        return digest.joinToString(":") { byte -> "%02X".format(byte) }
    }
}
