import { useEffect, useState } from 'react'
import { Activity, Play, Square, Users } from 'lucide-react'
import { api } from '../services/api'
import { useAuth } from '../context/AuthContext'

export default function AdminPage() {
  const { isAdmin } = useAuth()
  const [score, setScore] = useState(null)
  const [message, setMessage] = useState('')
  const [running, setRunning] = useState(true)

  useEffect(() => {
    api.get('/matches/demo').then(({ data }) => setScore(data)).catch(() => {})
  }, [])

  const generateBall = async () => {
    try {
      const { data } = await api.post('/matches/demo/simulate')
      setMessage(`Ball ${data.seq} generated: ${data.runs} runs`)
      const response = await api.get('/matches/demo')
      setScore(response.data)
    } catch (requestError) {
      setMessage(requestError.response?.data?.message || 'Simulator action failed')
    }

    const controlSimulator = async (action) => {
      try {
        const { data } = await api.post(`/matches/demo/simulator/${action}`)
        setRunning(data.running)
        setMessage(data.running ? 'Simulator started' : 'Simulator stopped')
      } catch (requestError) {
        setMessage(requestError.response?.data?.message || 'Simulator action failed')
      }
    }
  }

  if (!isAdmin) return <div className="empty-state"><Activity /><h3>Administrator access required</h3><p>This dashboard is restricted to ADMIN users.</p></div>

  return (
    <div className="admin-page">
      <section className="page-title"><span className="eyebrow">CONTROL CENTRE</span><h1>Admin dashboard</h1></section>
      {message && <div className="alert success">{message}</div>}
      <div className="admin-stats">
        <article><Activity /><div><span>Match status</span><strong>{score?.status || 'Loading'}</strong></div></article>
        <article><Users /><div><span>Simulator</span><strong>{running ? 'Running' : 'Paused'}</strong></div></article>
        <article><Play /><div><span>Current score</span><strong>{score ? `${score.runs}/${score.wickets}` : '-'}</strong></div></article>
      </div>
      <section className="admin-panel">
        <div><span className="eyebrow">DEMO SIMULATOR</span><h2>Match controls</h2><p>Generate a verified delivery or control the automatic simulator state.</p></div>
        <div className="admin-actions">
          <button className="primary-button" type="button" onClick={generateBall}><Play size={17} /> Generate ball</button>
          <button className="secondary-button" type="button" onClick={() => controlSimulator('start')}><Play size={17} /> Start</button>
          <button className="danger-button" type="button" onClick={() => controlSimulator('stop')}><Square size={16} /> Stop</button>
        </div>
      </section>
    </div>
  )
}
