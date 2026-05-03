import { useEffect, useRef, useState } from 'react'
import { makeClient, fetchRecent } from '../api/stomp.js'

export default function Room({ username, room, onLeave }) {
  const [messages, setMessages] = useState([])
  const [text, setText] = useState('')
  const [connected, setConnected] = useState(false)
  const [typing, setTyping] = useState({})       // user -> timeout id
  const [error, setError] = useState('')
  const clientRef = useRef(null)
  const scrollRef = useRef(null)
  const typingTimer = useRef(null)

  // Load history
  useEffect(() => {
    fetchRecent(room, 50).then(setMessages).catch(e => setError(e.message))
  }, [room])

  // STOMP connect
  useEffect(() => {
    const client = makeClient({
      onConnect: () => {
        setConnected(true); setError('')
        client.subscribe(`/topic/room.${room}`, (frame) => {
          const m = JSON.parse(frame.body)
          setMessages(prev => [...prev, m])
        })
        client.subscribe(`/topic/typing.${room}`, (frame) => {
          const t = JSON.parse(frame.body)
          if (t.username === username) return
          setTyping(prev => {
            const next = { ...prev, [t.username]: t.isTyping }
            if (!t.isTyping) delete next[t.username]
            return next
          })
        })
      },
      onError: (e) => { setConnected(false); setError(e?.headers?.message || 'connection error') }
    })
    client.activate()
    clientRef.current = client
    return () => { client.deactivate() }
  }, [room, username])

  // Auto-scroll
  useEffect(() => {
    if (scrollRef.current) scrollRef.current.scrollTop = scrollRef.current.scrollHeight
  }, [messages, typing])

  function sendTyping(isTyping) {
    if (!clientRef.current?.connected) return
    clientRef.current.publish({
      destination: `/app/chat.typing.${room}`,
      body: JSON.stringify({ username, isTyping })
    })
  }

  function onChange(e) {
    setText(e.target.value)
    sendTyping(true)
    clearTimeout(typingTimer.current)
    typingTimer.current = setTimeout(() => sendTyping(false), 1500)
  }

  function send(e) {
    e.preventDefault()
    if (!text.trim() || !clientRef.current?.connected) return
    clientRef.current.publish({
      destination: `/app/chat.send.${room}`,
      body: JSON.stringify({ username, content: text.trim() })
    })
    setText('')
    sendTyping(false)
  }

  const typers = Object.entries(typing).filter(([, on]) => on).map(([u]) => u)

  return (
    <div className="room">
      <header className="topbar">
        <div>
          <h2>#{room}</h2>
          <span className={`status ${connected ? 'ok' : 'off'}`}>
            {connected ? '● connected' : '◌ connecting…'}
          </span>
        </div>
        <button className="btn ghost" onClick={onLeave}>Leave</button>
      </header>

      {error && <p className="err">{error}</p>}

      <main ref={scrollRef} className="messages">
        {messages.map(m => (
          <div key={m.id} className={`msg ${m.username === username ? 'mine' : ''}`}>
            <strong>{m.username}</strong>
            <span className="muted">{new Date(m.createdAt).toLocaleTimeString()}</span>
            <p>{m.content}</p>
          </div>
        ))}
        {typers.length > 0 && (
          <p className="muted typing">{typers.join(', ')} {typers.length === 1 ? 'is' : 'are'} typing…</p>
        )}
      </main>

      <form className="composer" onSubmit={send}>
        <input
          autoFocus
          value={text}
          onChange={onChange}
          placeholder={`Message #${room}…`}
          disabled={!connected}
        />
        <button className="btn primary" disabled={!connected || !text.trim()}>Send</button>
      </form>
    </div>
  )
}
