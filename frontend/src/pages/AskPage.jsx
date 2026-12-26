import { useRef, useState } from 'react'
import { Bot, Send, ShieldCheck } from 'lucide-react'
import { api } from '../services/api'

export default function AskPage() {
  const [question, setQuestion] = useState('')
  const [messages, setMessages] = useState([
    { role: 'assistant', text: 'Ask me about the live score, overs, run rate, batting team or runs required.' },
  ])
  const [loading, setLoading] = useState(false)
  const streamRef = useRef(null)

  const ask = async (event) => {
    event.preventDefault()
    if (!question.trim()) return
    const submitted = question.trim()
    setMessages((current) => [...current, { role: 'user', text: submitted }])
    setQuestion('')
    setLoading(true)
    try {
      const { data } = await api.post('/matches/demo/ask', { question: submitted })
      setMessages((current) => [...current, { role: 'assistant', text: data.answer }])
      window.setTimeout(() => streamRef.current?.scrollTo({ top: streamRef.current.scrollHeight, behavior: 'smooth' }), 50)
    } catch (requestError) {
      setMessages((current) => [...current, { role: 'assistant', text: requestError.response?.data?.message || 'I could not verify that question.' }])
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="ask-page">
      <section className="page-title compact"><span className="eyebrow">MATCH INTELLIGENCE</span><h1>Ask the match</h1></section>
      <section className="ask-panel">
        <div className="ask-top"><div className="ai-avatar"><Bot size={22} /></div><div><strong>Krik AI</strong><span><i /> Verified match data</span></div><ShieldCheck size={18} /></div>
        <div className="ask-stream" ref={streamRef}>
          {messages.map((message, index) => <article className={`ask-message ${message.role}`} key={index}><div className="message-avatar">{message.role === 'assistant' ? <Bot size={16} /> : 'Y'}</div><p>{message.text}</p></article>)}
          {loading && <article className="ask-message assistant"><div className="message-avatar"><Bot size={16} /></div><p className="typing"><i /><i /><i /></p></article>}
        </div>
        <form className="ask-compose" onSubmit={ask}>
          <input value={question} onChange={(event) => setQuestion(event.target.value)} maxLength={500} placeholder="Ask about the score, overs or run rate..." />
          <button type="submit" disabled={!question.trim() || loading}><Send size={18} /></button>
        </form>
      </section>
      <div className="suggestions">
        {['What is the current score?', 'How many overs are completed?', 'What is the current run rate?', 'How many runs are required?'].map((item) => <button type="button" onClick={() => setQuestion(item)} key={item}>{item}</button>)}
      </div>
    </div>
  )
}
