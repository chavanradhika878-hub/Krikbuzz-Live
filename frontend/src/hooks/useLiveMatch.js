import { useEffect, useRef, useState } from 'react'
import { api } from '../services/api'

export function useLiveMatch(matchId = 'demo') {
  const [score, setScore] = useState(null)
  const [balls, setBalls] = useState([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const socketRef = useRef(null)

  useEffect(() => {
    let active = true
    const load = async () => {
      try {
        const [scoreResponse, ballsResponse] = await Promise.all([
          api.get(`/matches/${matchId}`),
          api.get(`/matches/${matchId}/balls?since=0`),
        ])
        if (!active) return
        setScore(scoreResponse.data)
        setBalls(ballsResponse.data.balls?.slice(-20).reverse() || [])
        setError('')
      } catch (requestError) {
        if (active) setError(requestError.response?.data?.message || 'Could not load live match')
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    const poll = window.setInterval(load, 3000)
    return () => {
      active = false
      window.clearInterval(poll)
    }
  }, [matchId])

  useEffect(() => {
    const wsUrl = import.meta.env.VITE_WS_URL ||
      `${window.location.protocol === 'https:' ? 'wss:' : 'ws:'}//${window.location.host}/ws`
    const socket = new WebSocket(`${wsUrl}?matchId=${encodeURIComponent(matchId)}&since=0`)
    socketRef.current = socket
    socket.onmessage = (event) => {
      const message = JSON.parse(event.data)
      if (message.type !== 'ball') return
      setBalls((current) => {
        if (current.some((ball) => ball.seq === message.seq)) return current
        return [message, ...current].slice(0, 20)
      })
      api.get(`/matches/${matchId}`).then(({ data }) => setScore(data)).catch(() => {})
    }
    socket.onerror = () => setError('Live connection interrupted')
    return () => socket.close()
  }, [matchId])

  return { score, balls, error, loading }
}
