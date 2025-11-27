package com.example.backup

import android.app.Application
import com.example.backup.network.AppConfig
import com.example.backup.network.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MyApplication : Application() {
    private lateinit var dataStore: SettingsDataStore

    override fun onCreate() {
        super.onCreate()
        dataStore = SettingsDataStore(this)

        // 使用协程在后台加载初始配置
        CoroutineScope(Dispatchers.IO).launch {
            val initialConfig = dataStore.loadInitialConfig()
            AppConfig.initialize(initialConfig)
        }
    }
}
