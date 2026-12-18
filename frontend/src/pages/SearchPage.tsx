import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { apiUsers } from '../api/users'
import { useAuth } from '../contexts/AuthContext'
import Avatar from '../components/Avatar'
import FollowButton from '../components/FollowButton'

export default function SearchPage() {
  const [query, setQuery] = useState('')
  const navigate = useNavigate()
  const { user: me } = useAuth()

  const { data: results, isLoading } = useQuery({
    queryKey: ['search', query],
    queryFn: () => apiUsers.search(query),
    enabled: query.trim().length >= 1,
    staleTime: 10_000,
  })

  return (
    <>
      {/* Header */}
      <div style={{ padding: '12px 16px', borderBottom: '1px solid var(--border)', position: 'sticky', top: 0, background: 'var(--bg-primary)', zIndex: 10 }}>
        <input
          autoFocus
          value={query}
          onChange={e => setQuery(e.target.value)}
          placeholder="ユーザーを検索..."
          style={{
            width: '100%', padding: '10px 16px', borderRadius: 24,
            border: '1.5px solid var(--border)', background: 'var(--bg-secondary)',
            fontSize: 15, color: 'var(--text-primary)', outline: 'none',
            boxSizing: 'border-box',
          }}
          onFocus={e => (e.currentTarget.style.borderColor = 'var(--primary)')}
          onBlur={e => (e.currentTarget.style.borderColor = 'var(--border)')}
        />
      </div>

      {/* Results */}
      {query.trim().length === 0 ? (
        <div style={{ padding: 32, textAlign: 'center', color: 'var(--text-secondary)' }}>
          ユーザー名または表示名で検索できます
        </div>
      ) : isLoading ? (
        <div style={{ display: 'flex', justifyContent: 'center', padding: 40 }}>
          <span style={{ color: 'var(--text-secondary)' }}>検索中...</span>
        </div>
      ) : !results || results.length === 0 ? (
        <div style={{ padding: 32, textAlign: 'center', color: 'var(--text-secondary)' }}>
          「{query}」に一致するユーザーが見つかりません
        </div>
      ) : (
        results.map(u => (
          <div
            key={u.id}
            style={{
              display: 'flex', alignItems: 'center', gap: 12,
              padding: '12px 16px', borderBottom: '1px solid var(--border)',
              transition: 'background .15s', cursor: 'pointer',
            }}
            onClick={() => navigate(`/profile/${u.username}`)}
            onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
            onMouseLeave={e => (e.currentTarget.style.background = '')}
          >
            <Avatar userId={u.id} displayName={u.displayName} profileImageUrl={u.profileImageUrl} size={46} />
            <div style={{ flex: 1, minWidth: 0 }}>
              <div style={{ fontWeight: 700, fontSize: 15 }}>{u.displayName}</div>
              <div style={{ color: 'var(--text-secondary)', fontSize: 13 }}>@{u.username}</div>
            </div>
            {u.id !== me?.userId && (
              <div onClick={e => e.stopPropagation()}>
                <FollowButton username={u.username} isFollowing={u.isFollowing} />
              </div>
            )}
          </div>
        ))
      )}
    </>
  )
}
