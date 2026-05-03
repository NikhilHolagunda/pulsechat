import { useState } from 'react'
import Lobby from './components/Lobby.jsx'
import Room from './components/Room.jsx'

export default function App() {
  const [session, setSession] = useState(null)
  if (!session) return <Lobby onEnter={setSession} />
  return <Room {...session} onLeave={() => setSession(null)} />
}
