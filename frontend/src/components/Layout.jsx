import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { CircleUserRound, LogOut, Radio, Trophy } from 'lucide-react'
import { useAuth } from '../context/AuthContext'

export default function Layout() {
  const { user, logout, isAdmin } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <Link className="brand" to="/">
          <span className="brand-mark"><Radio size={20} /></span>
          <span>KRIKBUZZ <b>LIVE</b></span>
        </Link>
        <nav className="main-nav" aria-label="Main navigation">
          <NavLink to="/">Matches</NavLink>
          <NavLink to="/live">Live</NavLink>
          <NavLink to="/predictions">Predictions</NavLink>
          <NavLink to="/leaderboard">Leaderboard</NavLink>
          <NavLink to="/chat">Chat</NavLink>
          <NavLink to="/ask">Ask AI</NavLink>
        </nav>
        <div className="account-actions">
          {user ? (
            <>
              {isAdmin && <Link className="admin-link" to="/admin">Admin</Link>}
              <span className="user-chip"><CircleUserRound size={18} /> {user.name}</span>
              <button className="icon-button" type="button" onClick={handleLogout} title="Logout">
                <LogOut size={18} />
              </button>
            </>
          ) : (
            <>
              <Link className="text-link" to="/login">Login</Link>
              <Link className="primary-link" to="/signup">Sign up</Link>
            </>
          )}
        </div>
      </header>
      <main className="page-content">
        <Outlet />
      </main>
    </div>
  )
}
