package com.example.backup.network

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

// 通过委托创建 DataStore 实例，保证全局单例
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsDataStore(private val context: Context) {

    // 定义用于存储数据的 Key
    companion object {
        val BASE_URL_KEY = stringPreferencesKey("base_url")
        val USERNAME_KEY = stringPreferencesKey("username")
        val PASSWORD_KEY = stringPreferencesKey("password")
        // 如果需要，也可以为 gridColumnNum, isDeveloperMode 等创建 Key
    }

    // 从 DataStore 读取服务器地址
    val getBaseUrl: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[BASE_URL_KEY]
    }

    // 从 DataStore 读取用户名
    val getUsername: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[USERNAME_KEY]
    }

    // 从 DataStore 读取密码
    val getPassword: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[PASSWORD_KEY]
    }

    // 将服务器配置保存到 DataStore
    suspend fun saveServerConfig(baseUrl: String, username: String, password: String) {
        context.dataStore.edit { preferences ->
            preferences[BASE_URL_KEY] = baseUrl
            preferences[USERNAME_KEY] = username
            preferences[PASSWORD_KEY] = password
        }
    }

    // 读取所有配置（一次性读取，用于应用启动时）
    suspend fun loadInitialConfig(): ServerConfig {
        val prefs = context.dataStore.data.first()
        return ServerConfig(
            baseUrl = prefs[BASE_URL_KEY] ?: "https://android-kotlin-fun-mars-server.appspot.com",
            username = prefs[USERNAME_KEY] ?: "",
            password = prefs[PASSWORD_KEY] ?: ""
        )
    }
}

// 创建一个数据类来承载配置
data class ServerConfig(val baseUrl: String, val username: String, val password: String)
