import { useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useProfile, useUserPosts } from '../hooks/useProfile'
import { useAuth } from '../contexts/AuthContext'
import Avatar from '../components/Avatar'
import PostCard from '../components/PostCard'
import FollowButton from '../components/FollowButton'
import EditProfileModal from '../components/EditProfileModal'
import type { Post } from '../types/post'

export default function ProfilePage() {
  const { username } = useParams<{ username: string }>()
  const navigate = useNavigate()
  const { user: me } = useAuth()
  const [editOpen, setEditOpen] = useState(false)
  const [editingPost, setEditingPost] = useState<Post | null>(null)

  const { data: profile, isLoading } = useProfile(username!)
  const {
    data: postsData,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
  } = useUserPosts(username!)

  if (isLoading) {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', padding: 40 }}>
        <span style={{ color: 'var(--text-secondary)' }}>読み込み中...</span>
      </div>
    )
  }

  if (!profile) {
    return (
      <div style={{ display: 'flex', justifyContent: 'center', padding: 40 }}>
        <span style={{ color: 'var(--text-secondary)' }}>ユーザーが見つかりません</span>
      </div>
    )
  }

  const posts = postsData?.pages.flatMap(p => p.content) ?? []

  return (
    <>
      {/* Header */}
      <div style={{ padding: '12px 16px', display: 'flex', alignItems: 'center', gap: 16, borderBottom: '1px solid var(--border)' }}>
        <button
          onClick={() => navigate(-1)}
          style={{ background: 'none', border: 'none', fontSize: 20, cursor: 'pointer', color: 'var(--text-primary)', padding: '4px 8px', borderRadius: '50%' }}
          onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
          onMouseLeave={e => (e.currentTarget.style.background = '')}
        >←</button>
        <div>
          <div style={{ fontWeight: 800, fontSize: 17 }}>{profile.displayName}</div>
          <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>{profile.postCount}件の投稿</div>
        </div>
      </div>

      {/* Profile card */}
      <div style={{ padding: '16px 16px 0' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', marginBottom: 12 }}>
          <Avatar userId={profile.id} displayName={profile.displayName} profileImageUrl={profile.profileImageUrl} size={72} />
          <div style={{ marginTop: 8 }}>
            {profile.isMe ? (
              <button
                onClick={() => setEditOpen(true)}
                style={{
                  padding: '7px 18px', borderRadius: 24, fontWeight: 700, fontSize: 14,
                  border: '1.5px solid var(--border)', background: 'none',
                  cursor: 'pointer', transition: 'background .15s',
                }}
                onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
                onMouseLeave={e => (e.currentTarget.style.background = '')}
              >プロフィールを編集</button>
            ) : (
              <FollowButton username={profile.username} isFollowing={profile.isFollowing} />
            )}
          </div>
        </div>

        <div style={{ marginBottom: 12 }}>
          <div style={{ fontWeight: 800, fontSize: 19 }}>{profile.displayName}</div>
          <div style={{ color: 'var(--text-secondary)', fontSize: 14 }}>@{profile.username}</div>
          {profile.bio && (
            <div style={{ marginTop: 8, fontSize: 15, lineHeight: 1.6, whiteSpace: 'pre-wrap' }}>{profile.bio}</div>
          )}
        </div>

        {/* Stats */}
        <div style={{ display: 'flex', gap: 20, marginBottom: 16 }}>
          <button
            onClick={() => navigate(`/profile/${profile.username}/follows?tab=following`)}
            style={{ background: 'none', border: 'none', cursor: 'pointer', padding: 0, fontSize: 14 }}
          >
            <strong>{profile.followingCount}</strong>
            <span style={{ color: 'var(--text-secondary)', marginLeft: 4 }}>フォロー中</span>
          </button>
          <button
            onClick={() => navigate(`/profile/${profile.username}/follows?tab=followers`)}
            style={{ background: 'none', border: 'none', cursor: 'pointer', padding: 0, fontSize: 14 }}
          >
            <strong>{profile.followerCount}</strong>
            <span style={{ color: 'var(--text-secondary)', marginLeft: 4 }}>フォロワー</span>
          </button>
        </div>
      </div>

      <div style={{ borderTop: '1px solid var(--border)' }} />

      {/* Posts */}
      {posts.length === 0 ? (
        <div style={{ padding: 32, textAlign: 'center', color: 'var(--text-secondary)' }}>
          まだ投稿がありません
        </div>
      ) : (
        <>
          {posts.map(post => (
            <PostCard
              key={post.id}
              post={post}
              currentUserId={me!.userId}
              onEdit={setEditingPost}
            />
          ))}
          {hasNextPage && (
            <div style={{ display: 'flex', justifyContent: 'center', padding: 16 }}>
              <button
                onClick={() => fetchNextPage()}
                disabled={isFetchingNextPage}
                style={{
                  padding: '8px 24px', borderRadius: 24, border: '1.5px solid var(--border)',
                  background: 'none', cursor: isFetchingNextPage ? 'not-allowed' : 'pointer',
                  fontWeight: 700, fontSize: 14,
                }}
              >
                {isFetchingNextPage ? '読み込み中...' : 'もっと見る'}
              </button>
            </div>
          )}
        </>
      )}

      {editOpen && (
        <EditProfileModal profile={profile} onClose={() => setEditOpen(false)} />
      )}

      {/* EditPostModal placeholder — reuse HomePage's pattern */}
      {editingPost && (
        <div style={{ display: 'none' }} />
      )}
    </>
  )
}
