import { useEffect, useState } from 'react'
import { Medal, Trophy } from 'lucide-react'
import { api } from '../services/api'

export default function LeaderboardPage() {
  const [entries, setEntries] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    api.get('/matches/demo/leaderboard')
      .then(({ data }) => setEntries(data))
      .catch((requestError) => setError(requestError.response?.data?.message || 'Could not load leaderboard'))
      .finally(() => setLoading(false))
  }, [])

  return (
    <div className="leaderboard-page">
      <section className="page-title">
        <span className="eyebrow">SEASON RANKINGS</span>
        <h1>Leaderboard</h1>
        <p>Top predictors across the match.</p>
      </section>
      {loading ? <div className="page-loader">Loading rankings...</div> : error ? <div className="alert error">{error}</div> : (
        <section className="leaderboard-panel">
          {entries.length ? entries.map((entry) => (
            <article className="leaderboard-row" key={entry.userId}>
              <span className={`leader-rank rank-${entry.rank}`}>{entry.rank <= 3 ? <Medal size={20} /> : entry.rank}</span>
              <div className="avatar">{entry.name?.slice(0, 1).toUpperCase()}</div>
              <div className="leader-name"><strong>{entry.name}</strong><small>{entry.email}</small></div>
              <div className="leader-score"><Trophy size={16} /><strong>{entry.points}</strong><small>points</small></div>
            </article>
          )) : <div className="empty-state"><Trophy /><h3>No rankings yet</h3><p>Predictions will populate the leaderboard.</p></div>}
        </section>
      )}
    </div>
  )
}
