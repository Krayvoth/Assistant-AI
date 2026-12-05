package com.kageai.app.data.repository

import android.os.Build
import com.kageai.app.BuildConfig
import com.kageai.app.domain.model.AppStatus
import com.kageai.app.domain.repository.AppInfoRepository

class AppInfoRepositoryImpl : AppInfoRepository {

    override fun getAppStatus(): AppStatus = AppStatus(
        appName = "KAGE AI",
        versionName = BuildConfig.VERSION_NAME,
        androidRelease = Build.VERSION.RELEASE,
        sdkInt = Build.VERSION.SDK_INT
    )
}
