import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ArrowRight, LockKeyhole, Mail, UserRound } from 'lucide-react'
import { useAuth } from '../context/AuthContext'

function AuthPage({ mode }) {
  const isSignup = mode === 'signup'
  const { login, signup } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ name: '', email: '', password: '' })
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  const submitForm = async (event) => {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      if (isSignup) await signup(form)
      else await login({ email: form.email, password: form.password })
      navigate('/live')
    } catch (requestError) {
      setError(requestError.response?.data?.message || 'Authentication failed')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="auth-page">
      <section className="auth-panel">
        <Link className="auth-brand" to="/">KRIKBUZZ <b>LIVE</b></Link>
        <div className="auth-heading">
          <span className="eyebrow">WELCOME TO THE FIELD</span>
          <h1>{isSignup ? 'Create your account' : 'Welcome back'}</h1>
          <p>{isSignup ? 'Join the live fan community.' : 'Sign in to follow every delivery.'}</p>
        </div>
        {error && <div className="alert error">{error}</div>}
        <form className="auth-form" onSubmit={submitForm}>
          {isSignup && (
            <label>
              <span>Full name</span>
              <div className="input-wrap"><UserRound size={18} /><input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required placeholder="Your name" /></div>
            </label>
          )}
          <label>
            <span>Email address</span>
            <div className="input-wrap"><Mail size={18} /><input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required placeholder="fan@example.com" /></div>
          </label>
          <label>
            <span>Password</span>
            <div className="input-wrap"><LockKeyhole size={18} /><input type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required minLength={8} placeholder="Minimum 8 characters" /></div>
          </label>
          <button className="auth-submit" disabled={submitting}>
            {submitting ? 'Please wait...' : isSignup ? 'Create account' : 'Login'} <ArrowRight size={18} />
          </button>
        </form>
        <p className="auth-switch">
          {isSignup ? 'Already have an account?' : 'New to Krikbuzz?'}{' '}
          <Link to={isSignup ? '/login' : '/signup'}>{isSignup ? 'Login' : 'Create account'}</Link>
        </p>
      </section>
      <aside className="auth-visual">
        <div className="stadium-glow" />
        <span className="live-pill"><i /> LIVE FROM THE STADIUM</span>
        <h2>Every ball.<br />Every moment.</h2>
      </aside>
    </div>
  )
}

export function LoginPage() { return <AuthPage mode="login" /> }
export function SignupPage() { return <AuthPage mode="signup" /> }
