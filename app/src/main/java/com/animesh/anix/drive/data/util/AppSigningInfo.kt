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
    const val FALLBACK_SHA1 = "8E:36:AC:F3:99:8D:B6:E5:E4:01:27:CF:CA:4C:DE:77:08:99:B1:F0"
    const val FALLBACK_SHA256 =
        "FD:49:B7:F0:2A:75:0D:F3:88:C6:6A:B7:C6:15:E8:98:11:DB:55:88:79:0A:09:11:3D:F2:CC:54:57:7A:98:A7"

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
