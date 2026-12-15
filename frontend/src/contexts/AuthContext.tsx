import { createContext, useContext, useState, type ReactNode } from 'react'
import { Navigate } from 'react-router-dom'

interface AuthUser {
  userId: number
  username: string
  displayName: string
}

interface AuthResponse {
  accessToken: string
  refreshToken: string
  userId: number
  username: string
  displayName: string
}

interface AuthContextValue {
  user: AuthUser | null
  accessToken: string | null
  login: (data: AuthResponse) => void
  logout: () => void
}

const AuthContext = createContext<AuthContextValue | null>(null)

function loadUser(): AuthUser | null {
  try {
    const raw = localStorage.getItem('auth_user')
    return raw ? (JSON.parse(raw) as AuthUser) : null
  } catch {
    return null
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(loadUser)
  const [accessToken, setAccessToken] = useState<string | null>(
    () => localStorage.getItem('access_token'),
  )

  function login(data: AuthResponse) {
    const authUser: AuthUser = {
      userId: data.userId,
      username: data.username,
      displayName: data.displayName,
    }
    localStorage.setItem('access_token', data.accessToken)
    localStorage.setItem('refresh_token', data.refreshToken)
    localStorage.setItem('auth_user', JSON.stringify(authUser))
    setAccessToken(data.accessToken)
    setUser(authUser)
  }

  function logout() {
    localStorage.removeItem('access_token')
    localStorage.removeItem('refresh_token')
    localStorage.removeItem('auth_user')
    setAccessToken(null)
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, accessToken, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}

export function ProtectedRoute({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  if (!user) return <Navigate to="/login" replace />
  return <>{children}</>
}

export function GuestRoute({ children }: { children: ReactNode }) {
  const { user } = useAuth()
  if (user) return <Navigate to="/home" replace />
  return <>{children}</>
}
