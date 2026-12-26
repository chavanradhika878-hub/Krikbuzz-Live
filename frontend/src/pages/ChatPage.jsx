import { useEffect, useRef, useState } from 'react'
import { Send } from 'lucide-react'
import { api } from '../services/api'
import { useAuth } from '../context/AuthContext'

export default function ChatPage() {
  const { user } = useAuth()
  const [messages, setMessages] = useState([])
  const [text, setText] = useState('')
  const [error, setError] = useState('')
  const socketRef = useRef(null)

  useEffect(() => {
    api.get('/matches/demo/chat').then(({ data }) => setMessages(data)).catch(() => {})
    const wsUrl = import.meta.env.VITE_WS_URL ||
      `${window.location.protocol === 'https:' ? 'wss:' : 'ws:'}//${window.location.host}/ws`
    const socket = new WebSocket(`${wsUrl}?matchId=demo&since=0`)
    socketRef.current = socket
    socket.onmessage = (event) => {
      const message = JSON.parse(event.data)
      if (message.type === 'chat') setMessages((current) => [...current, message])
    }
    return () => socket.close()
  }, [])

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    try {
      const { data } = await api.post('/matches/demo/chat', { text })
      setMessages((current) => [...current.filter((item) => item.id !== data.id), data])
      setText('')
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Message was not delivered')
    }
  }

  return (
    <div className="chat-layout">
      <section className="page-title compact">
        <span className="eyebrow">MATCH ROOM</span>
        <h1>Fan chat</h1>
      </section>
      <section className="chat-panel">
        <div className="chat-stream">
          {messages.length ? messages.map((message) => (
            <article className="chat-message" key={message.id || `${message.timestamp}-${message.userId}`}>
              <div className="chat-avatar">{(message.userName || 'F')?.slice(0, 1).toUpperCase()}</div>
              <div><div className="chat-meta"><strong>{message.userName || 'Fan'}</strong><span>Live fan</span></div><p>{message.text}</p></div>
            </article>
          )) : <div className="empty-state small"><h3>Start the conversation</h3><p>Share the moment with other fans.</p></div>}
        </div>
        {error && <div className="alert error compact-alert">{error}</div>}
        <form className="chat-compose" onSubmit={submit}>
          <input value={text} onChange={(event) => setText(event.target.value)} maxLength={500} placeholder={user ? 'Message the match room...' : 'Login to join the chat'} disabled={!user} />
          <button type="submit" disabled={!user || !text.trim()}><Send size={18} /></button>
        </form>
      </section>
    </div>
  )
}
