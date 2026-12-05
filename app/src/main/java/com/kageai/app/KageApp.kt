package com.kageai.app

import android.app.Application
import com.kageai.app.di.AppContainer

class KageApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
