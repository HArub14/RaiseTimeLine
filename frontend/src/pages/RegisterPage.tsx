import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { apiAuth } from '../api/auth'
import axios from 'axios'

interface FieldErrors {
  username?: string
  displayName?: string
  email?: string
  password?: string
}

export default function RegisterPage() {
  const { login } = useAuth()
  const [username, setUsername] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({})
  const [globalError, setGlobalError] = useState('')
  const [loading, setLoading] = useState(false)

  async function handleSubmit(e: FormEvent) {
    e.preventDefault()
    setFieldErrors({})
    setGlobalError('')
    setLoading(true)
    try {
      const data = await apiAuth.register({ username, displayName, email, password })
      login(data)
    } catch (err) {
      if (axios.isAxiosError(err)) {
        const status = err.response?.status
        const body = err.response?.data as { detail?: string; errors?: Record<string, string> }
        if (status === 400 && body?.errors) {
          setFieldErrors(body.errors as FieldErrors)
        } else if (status === 409) {
          setGlobalError(body?.detail ?? '入力内容が既に使用されています')
        } else {
          setGlobalError('登録に失敗しました')
        }
      } else {
        setGlobalError('登録に失敗しました')
      }
    } finally {
      setLoading(false)
    }
  }

  const inputStyle = {
    width: '100%',
    padding: '11px 14px',
    border: '1px solid var(--border)',
    borderRadius: 8,
    fontSize: 15,
    outline: 'none',
  }

  const labelStyle = {
    display: 'block',
    fontSize: 13,
    fontWeight: 600,
    color: 'var(--text-secondary)',
    marginBottom: 5,
  } as const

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
          新規登録
        </h1>

        {globalError && (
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
            {globalError}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div style={{ marginBottom: 14 }}>
            <label htmlFor="register-username" style={labelStyle}>ユーザーネーム</label>
            <input
              id="register-username"
              type="text"
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="英数字・アンダースコアのみ"
              required
              style={inputStyle}
            />
            {fieldErrors.username && (
              <p style={{ fontSize: 12, color: 'var(--danger)', marginTop: 4 }}>
                {fieldErrors.username}
              </p>
            )}
          </div>

          <div style={{ marginBottom: 14 }}>
            <label htmlFor="register-display-name" style={labelStyle}>表示名</label>
            <input
              id="register-display-name"
              type="text"
              value={displayName}
              onChange={(e) => setDisplayName(e.target.value)}
              required
              style={inputStyle}
            />
            {fieldErrors.displayName && (
              <p style={{ fontSize: 12, color: 'var(--danger)', marginTop: 4 }}>
                {fieldErrors.displayName}
              </p>
            )}
          </div>

          <div style={{ marginBottom: 14 }}>
            <label htmlFor="register-email" style={labelStyle}>メールアドレス</label>
            <input
              id="register-email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              required
              style={inputStyle}
            />
            {fieldErrors.email && (
              <p style={{ fontSize: 12, color: 'var(--danger)', marginTop: 4 }}>
                {fieldErrors.email}
              </p>
            )}
          </div>

          <div style={{ marginBottom: 14 }}>
            <label htmlFor="register-password" style={labelStyle}>パスワード</label>
            <input
              id="register-password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
              style={inputStyle}
            />
            {fieldErrors.password && (
              <p style={{ fontSize: 12, color: 'var(--danger)', marginTop: 4 }}>
                {fieldErrors.password}
              </p>
            )}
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
            {loading ? '登録中...' : 'アカウントを作成'}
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
          既にアカウントをお持ちの方は{' '}
          <Link
            to="/login"
            style={{ color: 'var(--primary)', fontWeight: 600, textDecoration: 'none' }}
          >
            ログイン
          </Link>
        </p>
      </div>
    </div>
  )
}
