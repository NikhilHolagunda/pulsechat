import { useEffect, useState } from 'react'
import { fetchRooms } from '../api/stomp.js'

export default function Lobby({ onEnter }) {
  const [rooms, setRooms] = useState(['general', 'random', 'tech', 'music'])
  const [username, setUsername] = useState(localStorage.getItem('pulsechat.user') || '')
  const [room, setRoom] = useState('general')

  useEffect(() => { fetchRooms().then(setRooms).catch(() => {}) }, [])

  function submit(e) {
    e.preventDefault()
    if (!username.trim()) return
    localStorage.setItem('pulsechat.user', username.trim())
    onEnter({ username: username.trim(), room })
  }

  return (
    <div className="lobby">
      <form className="card" onSubmit={submit}>
        <h1>Pulse<span>Chat</span></h1>
        <p className="muted">Pick a name and a room to join.</p>
        <label>Your name
          <input value={username} onChange={e => setUsername(e.target.value)} placeholder="e.g. nikhil" required />
        </label>
        <label>Room
          <select value={room} onChange={e => setRoom(e.target.value)}>
            {rooms.map(r => <option key={r} value={r}>#{r}</option>)}
          </select>
        </label>
        <button className="btn primary">Join</button>
      </form>
    </div>
  )
}
