package com.mehfil.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore("mehfil_session")

@Singleton
class SessionStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val tokenKey = stringPreferencesKey("token")
    private val apiUrlKey = stringPreferencesKey("api_url")
    val token: Flow<String?> = context.dataStore.data.map { it[tokenKey] }
    val apiUrl: Flow<String> = context.dataStore.data.map {
        ApiUrl.normalize(it[apiUrlKey].orEmpty(), com.mehfil.app.BuildConfig.API_BASE_URL)
    }

    suspend fun save(token: String) {
        context.dataStore.edit { it[tokenKey] = token }
    }

    suspend fun saveApiUrl(url: String) {
        context.dataStore.edit { it[apiUrlKey] = ApiUrl.normalize(url) }
    }

    suspend fun clear() {
        context.dataStore.edit { it.remove(tokenKey) }
    }
}
