package com.kageai.app.domain.model

data class AppStatus(
    val appName: String,
    val versionName: String,
    val androidRelease: String,
    val sdkInt: Int
)
