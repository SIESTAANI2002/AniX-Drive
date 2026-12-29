package com.animesh.anix.drive.ui.viewer

import android.content.pm.ActivityInfo

enum class VideoOrientationMode {
    PORTRAIT,
    LANDSCAPE
}

data class VideoPresentationState(
    val initialHostOrientation: Int,
    val manualOrientation: VideoOrientationMode? = null
) {
    val isLandscapeLockActive: Boolean
        get() = manualOrientation == VideoOrientationMode.LANDSCAPE

    fun resolveRequestedOrientation(): Int {
        return when (manualOrientation) {
            VideoOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            VideoOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            null -> initialHostOrientation
        }
    }

    fun toggleRotate(isCurrentlyLandscape: Boolean): VideoPresentationState {
        val nextMode = if (isCurrentlyLandscape) {
            VideoOrientationMode.PORTRAIT
        } else {
            VideoOrientationMode.LANDSCAPE
        }
        return copy(manualOrientation = nextMode)
    }

    fun exitLandscape(): VideoPresentationState {
        return copy(manualOrientation = VideoOrientationMode.PORTRAIT)
    }
}
