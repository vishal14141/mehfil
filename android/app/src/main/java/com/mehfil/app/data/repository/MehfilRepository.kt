package com.mehfil.app.data.repository

import com.mehfil.app.data.local.SessionStore
import com.mehfil.app.data.remote.MehfilApi
import com.mehfil.app.domain.model.AuthResponse
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MehfilRepository @Inject constructor(
    val api: MehfilApi,
    private val sessionStore: SessionStore,
) {
    suspend fun loginDevGoogle(uid: String, email: String, name: String, photo: String = ""): AuthResponse {
        val response = api.devGoogle(
            mapOf("googleUid" to uid, "email" to email, "displayName" to name, "photoUrl" to photo),
        )
        sessionStore.save(response.token)
        return response
    }

    suspend fun loginGoogle(idToken: String): AuthResponse {
        val response = api.google(mapOf("idToken" to idToken))
        sessionStore.save(response.token)
        return response
    }

    suspend fun logout() = sessionStore.clear()
}
