package com.mehfil.app.data.remote

import com.mehfil.app.BuildConfig
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomSocket @Inject constructor() {
    private var socket: Socket? = null

    fun connect(token: String, serverUrl: String = BuildConfig.SOCKET_URL) {
        disconnect()
        val opts = IO.Options.builder()
            .setAuth(mapOf("token" to token))
            .setReconnection(true)
            .setReconnectionAttempts(Int.MAX_VALUE)
            .build()
        socket = IO.socket(serverUrl, opts).also { it.connect() }
    }

    fun on(event: String, listener: (JSONObject) -> Unit) {
        socket?.on(event) { args ->
            val payload = args.firstOrNull()
            if (payload is JSONObject) listener(payload)
            else listener(JSONObject().put("raw", payload?.toString() ?: ""))
        }
    }

    fun emit(event: String, payload: JSONObject) {
        socket?.emit(event, payload)
    }

    fun disconnect() {
        socket?.off()
        socket?.disconnect()
        socket = null
    }
}
