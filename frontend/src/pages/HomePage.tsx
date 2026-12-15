import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { apiAuth } from '../api/auth'

export default function HomePage() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [loggingOut, setLoggingOut] = useState(false)

  async function handleLogout() {
    setLoggingOut(true)
    try {
      const refreshToken = localStorage.getItem('refresh_token')
      if (refreshToken) {
        await apiAuth.logout(refreshToken)
      }
    } finally {
      logout()
      navigate('/login', { replace: true })
    }
  }

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        background: 'var(--bg-secondary)',
      }}
    >
      <div
        style={{
          width: '100%',
          maxWidth: 480,
          padding: 48,
          background: '#fff',
          border: '1px solid var(--border)',
          borderRadius: 16,
          boxShadow: '0 2px 12px rgba(0,0,0,0.06)',
          textAlign: 'center',
        }}
      >
        <span
          style={{
            fontSize: 26,
            fontWeight: 900,
            color: 'var(--primary)',
            display: 'block',
            marginBottom: 24,
          }}
        >
          RaiseTimeLine
        </span>

        <div
          style={{
            fontSize: 48,
            marginBottom: 16,
          }}
        >
          🎉
        </div>

        <h1
          style={{
            fontSize: 26,
            fontWeight: 800,
            color: 'var(--text-primary)',
            marginBottom: 12,
          }}
        >
          ログイン成功！
        </h1>

        <p
          style={{
            fontSize: 16,
            color: 'var(--text-secondary)',
            marginBottom: 32,
          }}
        >
          こんにちは、
          <strong style={{ color: 'var(--text-primary)' }}>{user?.displayName}</strong>
          （@{user?.username}）さん
        </p>

        <button
          onClick={handleLogout}
          disabled={loggingOut}
          style={{
            padding: '12px 32px',
            background: loggingOut ? 'var(--text-secondary)' : 'var(--danger)',
            color: '#fff',
            borderRadius: 24,
            fontSize: 15,
            fontWeight: 700,
            cursor: loggingOut ? 'not-allowed' : 'pointer',
            border: 'none',
          }}
        >
          {loggingOut ? 'ログアウト中...' : 'ログアウト'}
        </button>
      </div>
    </div>
  )
}
