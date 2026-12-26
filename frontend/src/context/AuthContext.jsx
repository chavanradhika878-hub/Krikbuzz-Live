import { createContext, useContext, useMemo, useState } from 'react'
import { api } from '../services/api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem('krikbuzz_user')) || null
    } catch {
      return null
    }
  })

  const login = async (credentials) => {
    const { data } = await api.post('/auth/login', credentials)
    localStorage.setItem('krikbuzz_token', data.token)
    localStorage.setItem('krikbuzz_user', JSON.stringify(data.user))
    setUser(data.user)
    return data.user
  }

  const signup = async (details) => {
    const { data } = await api.post('/auth/signup', details)
    localStorage.setItem('krikbuzz_token', data.token)
    localStorage.setItem('krikbuzz_user', JSON.stringify(data.user))
    setUser(data.user)
    return data.user
  }

  const logout = async () => {
    try {
      await api.post('/auth/logout')
    } finally {
      localStorage.removeItem('krikbuzz_token')
      localStorage.removeItem('krikbuzz_user')
      setUser(null)
    }
  }

  const value = useMemo(
    () => ({ user, login, signup, logout, isAdmin: user?.role === 'ADMIN' }),
    [user],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}
