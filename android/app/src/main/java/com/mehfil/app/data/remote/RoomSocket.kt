package com.mehfil.app.data.remote

import android.os.Handler
import android.os.Looper
import com.mehfil.app.BuildConfig
import io.socket.client.IO
import io.socket.client.Socket
import org.json.JSONObject
import java.util.ArrayDeque
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomSocket @Inject constructor() {
    private val main = Handler(Looper.getMainLooper())
    private val pending = ArrayDeque<Pair<String, JSONObject>>()
    private var socket: Socket? = null
    private var connected = false

    fun connect(token: String, serverUrl: String = BuildConfig.SOCKET_URL, onReady: (first: Boolean) -> Unit = {}) {
        disconnect()
        var announced = false
        val opts = IO.Options.builder()
            .setAuth(mapOf("token" to token))
            .setReconnection(true)
            .setReconnectionAttempts(Int.MAX_VALUE)
            .setTimeout(8000)
            .build()
        socket = IO.socket(serverUrl, opts).also { client ->
            client.on(Socket.EVENT_CONNECT) {
                connected = true
                main.post {
                    val queued = pending.toList()
                    pending.clear()
                    queued.forEach { (event, payload) -> client.emit(event, payload) }
                    val first = !announced
                    announced = true
                    onReady(first)
                }
            }
            client.on(Socket.EVENT_DISCONNECT) { connected = false }
            client.connect()
        }
    }

    fun on(event: String, listener: (JSONObject) -> Unit) {
        socket?.on(event) { args ->
            val payload = args.firstOrNull()
            val json = when (payload) {
                is JSONObject -> payload
                else -> JSONObject().put("raw", payload?.toString() ?: "")
            }
            main.post { listener(json) }
        }
    }

    fun emit(event: String, payload: JSONObject) {
        val client = socket
        if (connected && client != null) client.emit(event, payload)
        else pending.addLast(event to JSONObject(payload.toString()))
    }

    fun disconnect() {
        connected = false
        pending.clear()
        socket?.off()
        socket?.disconnect()
        socket = null
    }
}
