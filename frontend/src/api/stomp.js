import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs'

const API = import.meta.env.VITE_API_URL || 'http://localhost:8080'

export function makeClient({ onConnect, onError }) {
  const client = new Client({
    webSocketFactory: () => new SockJS(`${API}/ws`),
    reconnectDelay: 5000,
    debug: () => {},
    onConnect,
    onStompError: onError,
    onWebSocketError: onError
  })
  return client
}

export async function fetchRecent(room, limit = 50) {
  const res = await fetch(`${API}/api/rooms/${encodeURIComponent(room)}/messages?limit=${limit}`)
  if (!res.ok) throw new Error('failed to load history')
  return res.json()
}

export async function fetchRooms() {
  const res = await fetch(`${API}/api/rooms`)
  if (!res.ok) return ['general']
  return res.json()
}
