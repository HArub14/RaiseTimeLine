import { useState } from 'react'
import { useParams, useNavigate, useSearchParams } from 'react-router-dom'
import { useFollowing, useFollowers } from '../hooks/useFollow'
import Avatar from '../components/Avatar'
import FollowButton from '../components/FollowButton'
import { useAuth } from '../contexts/AuthContext'

export default function FollowListPage() {
  const { username } = useParams<{ username: string }>()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const { user: me } = useAuth()
  const [tab, setTab] = useState<'following' | 'followers'>(
    searchParams.get('tab') === 'followers' ? 'followers' : 'following'
  )

  const { data: following, isLoading: loadingFollowing } = useFollowing(username!)
  const { data: followers, isLoading: loadingFollowers } = useFollowers(username!)

  const list = tab === 'following' ? (following ?? []) : (followers ?? [])
  const isLoading = tab === 'following' ? loadingFollowing : loadingFollowers

  const tabStyle = (active: boolean): React.CSSProperties => ({
    flex: 1, padding: '14px 0', fontWeight: active ? 700 : 400,
    borderBottom: active ? '2px solid var(--primary)' : '2px solid transparent',
    color: active ? 'var(--text-primary)' : 'var(--text-secondary)',
    background: 'none', border: 'none',
    cursor: 'pointer', fontSize: 15, transition: 'color .15s',
  })

  return (
    <>
      {/* Header */}
      <div style={{ padding: '12px 16px', display: 'flex', alignItems: 'center', gap: 16, borderBottom: '1px solid var(--border)' }}>
        <button
          onClick={() => navigate(`/profile/${username}`)}
          style={{ background: 'none', border: 'none', fontSize: 20, cursor: 'pointer', color: 'var(--text-primary)', padding: '4px 8px', borderRadius: '50%' }}
          onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
          onMouseLeave={e => (e.currentTarget.style.background = '')}
        >←</button>
        <div style={{ fontWeight: 800, fontSize: 17 }}>@{username}</div>
      </div>

      {/* Tabs */}
      <div style={{ display: 'flex', borderBottom: '1px solid var(--border)' }}>
        <button style={tabStyle(tab === 'following')} onClick={() => setTab('following')}>
          フォロー中
        </button>
        <button style={tabStyle(tab === 'followers')} onClick={() => setTab('followers')}>
          フォロワー
        </button>
      </div>

      {isLoading ? (
        <div style={{ display: 'flex', justifyContent: 'center', padding: 40 }}>
          <span style={{ color: 'var(--text-secondary)' }}>読み込み中...</span>
        </div>
      ) : list.length === 0 ? (
        <div style={{ padding: 32, textAlign: 'center', color: 'var(--text-secondary)' }}>
          {tab === 'following' ? 'フォロー中のユーザーはいません' : 'フォロワーはいません'}
        </div>
      ) : (
        list.map(u => (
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
