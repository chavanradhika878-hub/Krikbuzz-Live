import { useEffect, useState } from 'react'
import { Check, LockKeyhole, Trophy } from 'lucide-react'
import { api } from '../services/api'
import { useAuth } from '../context/AuthContext'

export default function PredictionPage() {
  const { user } = useAuth()
  const [form, setForm] = useState({ innings: 1, over: 0, bucket: '6-10' })
  const [history, setHistory] = useState([])
  const [leaderboard, setLeaderboard] = useState([])
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')

  const load = async () => {
    try {
      if (user) {
        const historyResponse = await api.get('/matches/demo/predictions')
        setHistory(historyResponse.data)
      }
      const boardResponse = await api.get('/matches/demo/leaderboard')
      setLeaderboard(boardResponse.data)
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Could not load predictions')
    }
  }

  useEffect(() => { load() }, [user])

  const submit = async (event) => {
    event.preventDefault()
    setError('')
    setMessage('')
    try {
      await api.post('/matches/demo/predictions', {
        innings: Number(form.innings),
        over: Number(form.over),
        bucket: form.bucket,
      })
      setMessage('Prediction locked successfully')
      load()
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Prediction could not be submitted')
    }
  }

  return (
    <div className="prediction-page">
      <section className="page-title">
        <span className="eyebrow">FAN PREDICTIONS</span>
        <h1>Predict the over</h1>
        <p>Choose a run bucket before the over starts.</p>
      </section>
      <div className="prediction-layout">
        <section className="prediction-card">
          {!user && <div className="alert">Login to make an over prediction.</div>}
          {error && <div className="alert error">{error}</div>}
          {message && <div className="alert success"><Check size={16} /> {message}</div>}
          <form onSubmit={submit}>
            <div className="form-row">
              <label><span>Innings</span><select value={form.innings} onChange={(e) => setForm({ ...form, innings: e.target.value })}><option value="1">Innings 1</option><option value="2">Innings 2</option></select></label>
              <label><span>Over number</span><select value={form.over} onChange={(e) => setForm({ ...form, over: e.target.value })}>{Array.from({ length: 20 }, (_, index) => <option value={index} key={index}>Over {index + 1}</option>)}</select></label>
            </div>
            <span className="field-label">Predicted runs</span>
            <div className="bucket-options">
              {['0-5', '6-10', '11+'].map((bucket) => (
                <label className={form.bucket === bucket ? 'selected' : ''} key={bucket}>
                  <input type="radio" name="bucket" value={bucket} checked={form.bucket === bucket} onChange={(e) => setForm({ ...form, bucket: e.target.value })} />
                  <strong>{bucket}</strong><span>runs</span>
                </label>
              ))}
            </div>
            <button className="primary-button" type="submit" disabled={!user}><LockKeyhole size={17} /> Lock prediction</button>
          </form>
        </section>
        <aside className="mini-leaderboard">
          <div className="panel-heading"><Trophy size={18} /><h3>Top fans</h3></div>
          {leaderboard.length ? leaderboard.slice(0, 5).map((entry) => (
            <div className="leader-row" key={entry.userId}><span className="rank">{entry.rank}</span><div><strong>{entry.name}</strong><small>{entry.points} points</small></div></div>
          )) : <div className="compact-empty">No points yet</div>}
        </aside>
      </div>
      <section className="section-block">
        <div className="section-heading"><div><span className="eyebrow">YOUR PICKS</span><h2>Prediction history</h2></div></div>
        {history.length ? <div className="history-table"><div className="history-head"><span>Match</span><span>Innings</span><span>Over</span><span>Prediction</span><span>Points</span></div>{history.map((item) => <div className="history-row" key={item.id}><span>India vs Australia</span><span>{item.innings}</span><span>{item.over + 1}</span><span><b>{item.bucket}</b> runs</span><span>{item.pointsAwarded ?? 'Pending'}</span></div>)}</div> : <div className="empty-state small"><LockKeyhole /><h3>No predictions yet</h3></div>}
      </section>
    </div>
  )
}
