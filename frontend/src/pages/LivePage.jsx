import { Activity, Radio, TrendingUp } from 'lucide-react'
import { useLiveMatch } from '../hooks/useLiveMatch'

export default function LivePage() {
  const { score, balls, loading, error } = useLiveMatch('demo')

  if (loading) return <div className="page-loader">Loading live score...</div>
  if (error) return <div className="alert error">{error}</div>
  if (!score) return <div className="empty-state"><Radio /><h3>Live match unavailable</h3></div>

  return (
    <div className="live-page">
      <section className="live-header">
        <div>
          <span className="live-pill"><i /> LIVE</span>
          <h1>India vs Australia</h1>
          <p>International T20 · Live demo</p>
        </div>
        <div className="innings-label">INNINGS {score.innings}</div>
      </section>

      <section className="scoreboard">
        <div className="score-main">
          <div className="team-heading"><span className="team-crest india">IND</span><div><small>Batting</small><strong>{score.battingTeam}</strong></div></div>
          <div className="score-number">{score.runs}<span>/{score.wickets}</span></div>
          <div className="score-meta"><span>{score.oversDisplay} overs</span><span>CRR <b>{score.runRate}</b></span></div>
        </div>
        <div className="score-details">
          <div><Activity size={18} /><span>Bowling</span><strong>{score.bowlingTeam}</strong></div>
          <div><TrendingUp size={18} /><span>Balls remaining</span><strong>{score.ballsRemaining}</strong></div>
          {score.target && <div><Radio size={18} /><span>Target</span><strong>{score.target}</strong></div>}
        </div>
      </section>

      {score.target && (
        <section className="chase-card">
          <div><span>CHASE STATUS</span><strong>{score.runsRequired} runs needed</strong></div>
          <div className="chase-track"><span style={{ width: `${Math.min(100, (score.runs / score.target) * 100)}%` }} /></div>
        </section>
      )}

      <section className="section-block ball-section">
        <div className="section-heading"><div><span className="eyebrow">BALL BY BALL</span><h2>Live updates</h2></div><span className="connection-state"><i /> Connected</span></div>
        {balls.length ? (
          <div className="ball-list">
            {balls.map((ball) => (
              <article className="ball-row" key={`${ball.seq}-${ball.timestamp}`}>
                <div className={`run-badge ${ball.wicket ? 'wicket' : ball.runs >= 4 ? 'boundary' : ''}`}>{ball.wicket ? 'W' : ball.runs}</div>
                <div className="ball-info"><strong>{ball.over}.{ball.ball} over</strong><p>{ball.commentary || (ball.extraType ? `${ball.extraType} delivery` : 'Live delivery')}</p></div>
                {ball.extraType && <span className="extra-tag">{ball.extraType}</span>}
                <span className="ball-seq">#{ball.seq}</span>
              </article>
            ))}
          </div>
        ) : <div className="empty-state"><Radio /><h3>Waiting for the first delivery</h3></div>}
      </section>
    </div>
  )
}
