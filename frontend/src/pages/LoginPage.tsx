import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { apiAuth } from '../api/auth'
import axios from 'axios'

export default function LoginPage() {
  const { login } = useAuth()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setError('')
    setLoading(true)
    try {
      const data = await apiAuth.login({ email, password })
      login(data)
    } catch (err) {
      if (axios.isAxiosError(err)) {
        const detail = err.response?.data?.detail as string | undefined
        setError(detail ?? 'ログインに失敗しました')
      } else {
        setError('ログインに失敗しました')
      }
    } finally {
      setLoading(false)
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
          maxWidth: 420,
          padding: 40,
          background: '#fff',
          border: '1px solid var(--border)',
          borderRadius: 16,
          boxShadow: '0 2px 12px rgba(0,0,0,0.06)',
        }}
      >
        <span
          style={{
            fontSize: 26,
            fontWeight: 900,
            color: 'var(--primary)',
            display: 'block',
            textAlign: 'center',
            marginBottom: 24,
          }}
        >
          RaiseTimeLine
        </span>
        <h1
          style={{
            fontSize: 22,
            fontWeight: 800,
            textAlign: 'center',
            marginBottom: 24,
          }}
        >
          ログイン
        </h1>

        {error && (
          <div
            style={{
              background: '#fff5f5',
              border: '1px solid #fed7d7',
              borderRadius: 8,
              padding: '12px 14px',
              marginBottom: 20,
              fontSize: 14,
              color: 'var(--danger)',
            }}
          >
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div style={{ marginBottom: 14 }}>
            <label
              htmlFor="login-email"
              style={{
                display: 'block',
                fontSize: 13,
                fontWeight: 600,
                color: 'var(--text-secondary)',
                marginBottom: 5,
              }}
            >
              メールアドレス
            </label>
            <input
              id="login-email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              style={{
                width: '100%',
                padding: '11px 14px',
                border: '1px solid var(--border)',
                borderRadius: 8,
                fontSize: 15,
                outline: 'none',
              }}
            />
          </div>

          <div style={{ marginBottom: 14 }}>
            <label
              htmlFor="login-password"
              style={{
                display: 'block',
                fontSize: 13,
                fontWeight: 600,
                color: 'var(--text-secondary)',
                marginBottom: 5,
              }}
            >
              パスワード
            </label>
            <input
              id="login-password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              style={{
                width: '100%',
                padding: '11px 14px',
                border: '1px solid var(--border)',
                borderRadius: 8,
                fontSize: 15,
                outline: 'none',
              }}
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            style={{
              width: '100%',
              padding: 12,
              background: loading ? 'var(--text-secondary)' : 'var(--primary)',
              color: '#fff',
              borderRadius: 24,
              fontSize: 16,
              fontWeight: 700,
              marginTop: 8,
              cursor: loading ? 'not-allowed' : 'pointer',
              border: 'none',
            }}
          >
            {loading ? 'ログイン中...' : 'ログイン'}
          </button>
        </form>

        <p
          style={{
            textAlign: 'center',
            marginTop: 18,
            fontSize: 14,
            color: 'var(--text-secondary)',
          }}
        >
          アカウントをお持ちでない方は{' '}
          <Link
            to="/register"
            style={{ color: 'var(--primary)', fontWeight: 600, textDecoration: 'none' }}
          >
            新規登録
          </Link>
        </p>
      </div>
    </div>
  )
}
