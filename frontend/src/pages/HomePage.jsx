import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { CalendarDays, ChevronRight, Radio, Zap } from 'lucide-react'
import { api } from '../services/api'
import { useLiveMatch } from '../hooks/useLiveMatch'

export default function HomePage() {
  const [matches, setMatches] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const { score } = useLiveMatch('demo')

  useEffect(() => {
    api.get('/matches')
      .then(({ data }) => setMatches(Array.isArray(data) ? data : []))
      .catch((requestError) => setError(requestError.response?.data?.message || 'Could not load matches'))
      .finally(() => setLoading(false))
  }, [])

  return (
    <div className="home-page">
      <section className="hero-banner">
        <div className="hero-copy">
          <span className="live-pill"><i /> LIVE NOW</span>
          <h1>Cricket, at<br /><em>match speed.</em></h1>
          <p>Follow every delivery, make predictions and chat with fans worldwide.</p>
          <Link className="hero-button" to="/live">Watch live <ChevronRight size={18} /></Link>
        </div>
        {score && (
          <Link className="hero-score" to="/live">
            <div className="score-team"><span className="team-crest india">IND</span><div><small>INDIA</small><strong>{score.innings === 1 ? `${score.runs}/${score.wickets}` : 'Finished'}</strong></div></div>
            <div className="score-centre"><Radio size={18} /><span>{score.oversDisplay} OV</span></div>
            <div className="score-team right"><div><small>{score.battingTeam?.toUpperCase()}</small><strong>{score.innings === 2 ? `${score.runs}/${score.wickets}` : 'Batting'}</strong></div><span className="team-crest australia">AUS</span></div>
          </Link>
        )}
      </section>

      <section className="section-block">
        <div className="section-heading">
          <div><span className="eyebrow">MATCH CENTRE</span><h2>Live matches</h2></div>
          <Link to="/live">View all <ChevronRight size={16} /></Link>
        </div>
        {loading ? <div className="loading-grid">{[1, 2, 3].map((n) => <div className="match-card skeleton" key={n} />)}</div> :
          error ? <div className="alert error">{error}</div> :
          matches.length ? <div className="match-grid">{matches.map((match) => (
            <Link className="match-card" to="/live" key={match.id}>
              <div className="match-card-top"><span className={match.status === 'LIVE' ? 'status-live' : 'status'}>{match.status}</span><CalendarDays size={16} /></div>
              <h3>{match.title}</h3>
              {score && <div className="match-card-score"><strong>{score.runs}/{score.wickets}</strong><span>{score.oversDisplay} overs</span></div>}
              <div className="match-card-footer"><span>Match centre</span><ChevronRight size={16} /></div>
            </Link>
          ))}</div> : <div className="empty-state"><Zap size={24} /><h3>No matches available</h3><p>The next live match will appear here.</p></div>}
      </section>
    </div>
  )
}
