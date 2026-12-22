package com.earthexplorer.app

import android.app.Application
import com.earthexplorer.app.data.AppContainer

class EarthExplorerApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        CrashHandler.install(this)
        container = AppContainer(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        container.networkMonitor.unregister()
    }
}
