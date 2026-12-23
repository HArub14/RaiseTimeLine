import { useState } from 'react'
import { Outlet, useNavigate, Link } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { apiAuth } from '../api/auth'
import Avatar from '../components/Avatar'
import CreatePostModal from '../components/CreatePostModal'

export default function AppLayout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [createOpen, setCreateOpen] = useState(false)
  const [loggingOut, setLoggingOut] = useState(false)

  async function handleLogout() {
    setLoggingOut(true)
    try {
      const refreshToken = localStorage.getItem('refresh_token')
      if (refreshToken) await apiAuth.logout(refreshToken)
    } catch {
      // サーバー側の失効に失敗しても、この端末ではログアウトを完了させる
    } finally {
      logout()
      navigate('/login', { replace: true })
    }
  }

  if (!user) return null

  return (
    <>
      <div style={{ display: 'flex', minHeight: '100vh', maxWidth: 1100, margin: '0 auto' }}>
        {/* Sidebar */}
        <aside style={{
          width: 260,
          padding: '0 8px',
          position: 'sticky',
          top: 0,
          height: '100vh',
          overflowY: 'auto',
          flexShrink: 0,
          display: 'flex',
          flexDirection: 'column',
          borderRight: '1px solid var(--border)',
        }}>
          <span style={{ fontSize: 20, fontWeight: 900, color: 'var(--primary)', padding: '14px 16px 10px', display: 'block' }}>
            🚀 RaiseTimeLine
          </span>

          <nav style={{ flex: 1 }}>
            <button
              onClick={() => navigate('/home')}
              style={navItemStyle}
              onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
              onMouseLeave={e => (e.currentTarget.style.background = '')}
            >
              <span style={{ fontSize: 20, width: 24, textAlign: 'center' }}>🏠</span> ホーム
            </button>

            <button
              onClick={() => navigate('/search')}
              style={navItemStyle}
              onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
              onMouseLeave={e => (e.currentTarget.style.background = '')}
            >
              <span style={{ fontSize: 20, width: 24, textAlign: 'center' }}>🔍</span> 検索
            </button>

            <button
              onClick={() => setCreateOpen(true)}
              style={{
                width: '100%', padding: 13, background: 'var(--primary)', color: '#fff',
                borderRadius: 24, fontSize: 16, fontWeight: 700, margin: '14px 0 4px',
                border: 'none', cursor: 'pointer', transition: 'background .2s',
              }}
              onMouseEnter={e => (e.currentTarget.style.background = 'var(--primary-hover)')}
              onMouseLeave={e => (e.currentTarget.style.background = 'var(--primary)')}
            >投稿する</button>

            <button
              onClick={handleLogout}
              disabled={loggingOut}
              style={{
                display: 'flex', alignItems: 'center', gap: 14, width: '100%',
                padding: '10px 16px', borderRadius: 24, fontSize: 15,
                color: 'var(--text-secondary)', border: 'none', background: 'none',
                cursor: loggingOut ? 'not-allowed' : 'pointer', textAlign: 'left', transition: 'background .15s',
              }}
              onMouseEnter={e => { e.currentTarget.style.background = 'rgba(249,24,128,.08)'; e.currentTarget.style.color = 'var(--danger)' }}
              onMouseLeave={e => { e.currentTarget.style.background = ''; e.currentTarget.style.color = 'var(--text-secondary)' }}
            >
              <span style={{ fontSize: 20, width: 24, textAlign: 'center' }}>🚪</span>
              {loggingOut ? 'ログアウト中...' : 'ログアウト'}
            </button>
          </nav>

          <Link
            to={`/profile/${user.username}`}
            style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '10px 16px', borderRadius: 24, margin: '4px 0 8px', cursor: 'pointer', transition: 'background .15s', textDecoration: 'none', color: 'inherit' }}
            onMouseEnter={(e: React.MouseEvent<HTMLAnchorElement>) => (e.currentTarget.style.background = 'var(--bg-secondary)')}
            onMouseLeave={(e: React.MouseEvent<HTMLAnchorElement>) => (e.currentTarget.style.background = '')}
          >
            <Avatar userId={user.userId} displayName={user.displayName} size={40} />
            <div style={{ flex: 1, minWidth: 0 }}>
              <div style={{ fontWeight: 700, fontSize: 14, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{user.displayName}</div>
              <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>@{user.username}</div>
            </div>
          </Link>
        </aside>

        {/* Main content */}
        <main style={{ flex: 1, maxWidth: 600, borderRight: '1px solid var(--border)', minHeight: '100vh' }}>
          <Outlet context={{ openCreate: () => setCreateOpen(true) }} />
        </main>
      </div>

      <CreatePostModal open={createOpen} onClose={() => setCreateOpen(false)} />
    </>
  )
}

const navItemStyle: React.CSSProperties = {
  display: 'flex', alignItems: 'center', gap: 14,
  padding: '11px 16px', borderRadius: 24, fontSize: 17,
  color: 'var(--text-primary)', cursor: 'pointer',
  transition: 'background .15s', margin: '1px 0',
  width: '100%', textAlign: 'left', border: 'none', background: 'none',
}
