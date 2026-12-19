"""
ZoroPlay Companion Server:
  - WebSocket room relay for Listen Together (/ws/{room})
  - Optional yt-dlp audio stream resolver (/stream/{video_id})

Run locally with:
    pip install fastapi uvicorn yt-dlp
    uvicorn server:app --host 0.0.0.0 --port 8765
"""
from __future__ import annotations

import asyncio
import json
from typing import Dict, List

from fastapi import FastAPI, WebSocket, WebSocketDisconnect

app = FastAPI(title="ZoroPlay Companion Server")


class RoomManager:
    def __init__(self) -> None:
        self.rooms: Dict[str, List[WebSocket]] = {}
        self.last_state: Dict[str, dict] = {}

    async def connect(self, room: str, ws: WebSocket) -> None:
        await ws.accept()
        self.rooms.setdefault(room, []).append(ws)
        if room in self.last_state:
            state = dict(self.last_state[room])
            state["peerCount"] = len(self.rooms[room])
            await ws.send_text(json.dumps(state))
        await self.broadcast(
            room,
            {"type": "peers", "room": room, "peerCount": len(self.rooms[room])},
        )

    async def disconnect(self, room: str, ws: WebSocket) -> None:
        peers = self.rooms.get(room, [])
        if ws in peers:
            peers.remove(ws)
        if not peers:
            self.rooms.pop(room, None)
            self.last_state.pop(room, None)
        else:
            await self.broadcast(
                room,
                {"type": "peers", "room": room, "peerCount": len(peers)},
            )

    async def broadcast(
        self, room: str, message: dict, exclude: WebSocket | None = None
    ) -> None:
        peers = list(self.rooms.get(room, []))
        message["peerCount"] = len(peers)
        payload = json.dumps(message)
        for peer in peers:
            if peer is exclude:
                continue
            try:
                await peer.send_text(payload)
            except Exception:
                pass


manager = RoomManager()


@app.get("/health")
async def health() -> dict:
    return {"status": "ok", "active_rooms": len(manager.rooms)}


def _extract_audio_sync(video_id: str) -> dict:
    try:
        import yt_dlp
    except ImportError:
        return {"error": "yt-dlp is not installed. Run: pip install yt-dlp"}

    url = f"https://music.youtube.com/watch?v={video_id}"
    opts = {
        "format": "bestaudio[ext=m4a]/bestaudio/best",
        "quiet": True,
        "no_warnings": True,
        "noplaylist": True,
    }
    try:
        with yt_dlp.YoutubeDL(opts) as ydl:
            info = ydl.extract_info(url, download=False)
            return {
                "url": info.get("url"),
                "mimeType": f"audio/{info.get('ext', 'mp4')}",
                "bitrate": int((info.get("abr") or 128) * 1000),
                "durationMs": int((info.get("duration") or 0) * 1000),
                "userAgent": (info.get("http_headers") or {}).get("User-Agent"),
            }
    except Exception as exc:
        return {"error": str(exc)}


@app.get("/stream/{video_id}")
async def resolve_stream(video_id: str) -> dict:
    return await asyncio.to_thread(_extract_audio_sync, video_id)


@app.websocket("/ws/{room}")
async def room_socket(ws: WebSocket, room: str) -> None:
    room_code = room.strip().upper()
    await manager.connect(room_code, ws)
    try:
        while True:
            raw = await ws.receive_text()
            data = json.loads(raw)
            data["room"] = room_code
            if data.get("type") in {"play", "pause", "seek", "state"}:
                manager.last_state[room_code] = data
            await manager.broadcast(room_code, data, exclude=ws)
    except WebSocketDisconnect:
        await manager.disconnect(room_code, ws)
