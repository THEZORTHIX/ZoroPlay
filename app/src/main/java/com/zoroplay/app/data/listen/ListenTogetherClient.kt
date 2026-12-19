package com.zoroplay.app.data.listen

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RoomEvent(
    val type: String, // "join" | "play" | "pause" | "seek" | "state" | "peers"
    val room: String,
    val user: String = "Listener",
    val trackId: String? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val peerCount: Int = 1
)

sealed interface RoomConnectionState {
    data object Disconnected : RoomConnectionState
    data class Connecting(val room: String, val isHost: Boolean = false) : RoomConnectionState
    data class Connected(val room: String, val peerCount: Int, val isHost: Boolean = false) : RoomConnectionState
    data class Error(val message: String) : RoomConnectionState
}

/**
 * WebSocket client for ZoroPlay "Listen Together" rooms.
 */
class ListenTogetherClient(
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val client: HttpClient = HttpClient(OkHttp) {
        install(WebSockets)
    }
) {
    private val scope = CoroutineScope(Dispatchers.IO)
    private var connectionJob: Job? = null
    private val outgoingEvents = Channel<RoomEvent>(Channel.BUFFERED)

    private val _state = MutableStateFlow<RoomConnectionState>(RoomConnectionState.Disconnected)
    val state: StateFlow<RoomConnectionState> = _state.asStateFlow()

    private val _events = MutableSharedFlow<RoomEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<RoomEvent> = _events.asSharedFlow()

    private var activeRoom: String? = null
    private var activeUser: String = "ZoroUser"

    fun connect(serverWsUrl: String, room: String, user: String = "ZoroUser", isHost: Boolean = false) {
        disconnect()
        activeRoom = room.trim().uppercase()
        activeUser = user.ifBlank { "ZoroUser" }
        val roomCode = activeRoom ?: return

        _state.value = RoomConnectionState.Connecting(roomCode, isHost)
        val cleanBase = serverWsUrl.trimEnd('/')

        connectionJob = scope.launch {
            runCatching {
                client.webSocket("$cleanBase/ws/$roomCode") {
                    _state.value = RoomConnectionState.Connected(roomCode, 1, isHost)
                    send(Frame.Text(json.encodeToString(RoomEvent(type = "join", room = roomCode, user = activeUser))))

                    val sender = launch {
                        for (event in outgoingEvents) {
                            send(Frame.Text(json.encodeToString(event)))
                        }
                    }

                    try {
                        for (frame in incoming) {
                            if (frame is Frame.Text) {
                                val evt = runCatching {
                                    json.decodeFromString<RoomEvent>(frame.readText())
                                }.getOrNull() ?: continue
                                if (evt.peerCount > 0) {
                                    _state.value = RoomConnectionState.Connected(roomCode, evt.peerCount, isHost)
                                }
                                _events.emit(evt)
                            }
                        }
                    } finally {
                        sender.cancel()
                    }
                }
            }.onFailure { err ->
                _state.value = RoomConnectionState.Error(err.message ?: "Connection lost")
            }
        }
    }

    fun sendPlaybackAction(
        type: String,
        trackId: String? = null,
        trackTitle: String? = null,
        trackArtist: String? = null,
        positionMs: Long = 0L,
        isPlaying: Boolean = false
    ) {
        val room = activeRoom ?: return
        outgoingEvents.trySend(
            RoomEvent(
                type = type,
                room = room,
                user = activeUser,
                trackId = trackId,
                trackTitle = trackTitle,
                trackArtist = trackArtist,
                positionMs = positionMs,
                isPlaying = isPlaying
            )
        )
    }

    fun disconnect() {
        connectionJob?.cancel()
        connectionJob = null
        activeRoom = null
        _state.value = RoomConnectionState.Disconnected
    }
}
