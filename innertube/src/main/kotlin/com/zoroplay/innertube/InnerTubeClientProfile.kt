package com.zoroplay.innertube

import kotlinx.serialization.Serializable

/**
 * Client profiles matching YouTube's InnerTube endpoints.
 * Keeping these isolated makes it easy to adapt when YouTube rotates client requirements.
 */
@Serializable
data class InnerTubeClientProfile(
    val clientName: String,
    val clientVersion: String,
    val userAgent: String,
    val apiBase: String,
    val isWebClient: Boolean = false,
    val requiresAuth: Boolean = false,
    val deviceMake: String? = null,
    val deviceModel: String? = null,
    val osName: String? = null,
    val osVersion: String? = null,
    val androidSdkVersion: Int? = null
) {
    companion object {
        val WEB = InnerTubeClientProfile(
            clientName = "WEB",
            clientVersion = "2.20250303.01.00",
            userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
            apiBase = "https://www.youtube.com/youtubei/v1",
            isWebClient = true
        )

        val WEB_REMIX = InnerTubeClientProfile(
            clientName = "WEB_REMIX",
            clientVersion = "1.20250303.01.00",
            userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36",
            apiBase = "https://music.youtube.com/youtubei/v1",
            isWebClient = true
        )

        val ANDROID_MUSIC = InnerTubeClientProfile(
            clientName = "ANDROID_MUSIC",
            clientVersion = "8.10.52",
            userAgent = "com.google.android.apps.youtube.music/8.10.52 (Linux; U; Android 14) gzip",
            apiBase = "https://music.youtube.com/youtubei/v1",
            requiresAuth = true,
            osName = "Android",
            osVersion = "14",
            androidSdkVersion = 34
        )

        val IOS_MUSIC = InnerTubeClientProfile(
            clientName = "IOS_MUSIC",
            clientVersion = "8.10.1",
            userAgent = "com.google.ios.youtubemusic/8.10.1 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X)",
            apiBase = "https://music.youtube.com/youtubei/v1",
            requiresAuth = true,
            deviceMake = "Apple",
            deviceModel = "iPhone16,2",
            osName = "iPhone",
            osVersion = "18.3.2.22D82"
        )

        /**
         * Anonymous playback clients (return direct OK audio streams without LOGIN_REQUIRED).
         */
        val ANDROID = InnerTubeClientProfile(
            clientName = "ANDROID",
            clientVersion = "20.10.38",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
            apiBase = "https://www.youtube.com/youtubei/v1",
            osName = "Android",
            osVersion = "14",
            androidSdkVersion = 34
        )

        val IOS = InnerTubeClientProfile(
            clientName = "IOS",
            clientVersion = "20.10.4",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            apiBase = "https://www.youtube.com/youtubei/v1",
            deviceMake = "Apple",
            deviceModel = "iPhone16,2",
            osName = "iPhone",
            osVersion = "18.3.2.22D82"
        )

        val ANDROID_VR = InnerTubeClientProfile(
            clientName = "ANDROID_VR",
            clientVersion = "1.62.27",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.62.27 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            apiBase = "https://www.youtube.com/youtubei/v1",
            deviceMake = "Oculus",
            deviceModel = "Quest 3",
            osName = "Android",
            osVersion = "12L",
            androidSdkVersion = 32
        )
    }
}
