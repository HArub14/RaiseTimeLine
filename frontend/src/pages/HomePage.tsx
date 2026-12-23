import { useState, useCallback } from 'react'
import { useOutletContext } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import { useTimeline, useLatestPostId } from '../hooks/usePosts'
import { useQueryClient } from '@tanstack/react-query'
import PostCard from '../components/PostCard'
import EditPostModal from '../components/EditPostModal'
import NewPostsBanner from '../components/NewPostsBanner'
import InfiniteScrollSentinel from '../components/InfiniteScrollSentinel'
import Avatar from '../components/Avatar'
import type { Post } from '../types/post'

type OutletCtx = { openCreate: () => void }
type Tab = 'all' | 'following'

export default function HomePage() {
  const { user } = useAuth()
  const { openCreate } = useOutletContext<OutletCtx>()
  const [tab, setTab] = useState<Tab>('all')
  const [editPost, setEditPost] = useState<Post | null>(null)
  const queryClient = useQueryClient()

  const {
    data,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
    isLoading,
  } = useTimeline()

  const { data: latestId } = useLatestPostId()

  const posts = data?.pages.flatMap(p => p.content) ?? []
  const topId = posts[0]?.id ?? null
  const showBanner = latestId != null && topId != null && latestId > topId

  const handleRefresh = useCallback(() => {
    queryClient.resetQueries({ queryKey: ['timeline'] })
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }, [queryClient])

  const handleFetchNext = useCallback(() => {
    if (hasNextPage && !isFetchingNextPage) fetchNextPage()
  }, [fetchNextPage, hasNextPage, isFetchingNextPage])

  if (!user) return null

  return (
    <>
      {/* Page header */}
      <div style={{
        position: 'sticky', top: 0,
        background: 'rgba(255,255,255,.85)', backdropFilter: 'blur(10px)',
        borderBottom: '1px solid var(--border)',
        padding: '12px 16px', zIndex: 10,
        display: 'flex', alignItems: 'center', gap: 12,
      }}>
        <h2 style={{ fontSize: 19, fontWeight: 800 }}>ホーム</h2>
      </div>

      {/* Tabs */}
      <div style={{ display: 'flex', borderBottom: '1px solid var(--border)' }}>
        <button
          onClick={() => setTab('all')}
          style={tabStyle(tab === 'all')}
          onMouseEnter={e => { if (tab !== 'all') e.currentTarget.style.background = 'var(--bg-secondary)' }}
          onMouseLeave={e => { e.currentTarget.style.background = '' }}
        >全体</button>
        <button
          onClick={() => setTab('following')}
          style={tabStyle(tab === 'following')}
          onMouseEnter={e => { if (tab !== 'following') e.currentTarget.style.background = 'var(--bg-secondary)' }}
          onMouseLeave={e => { e.currentTarget.style.background = '' }}
        >フォロー中</button>
      </div>

      {tab === 'all' ? (
        <>
          {/* New posts banner */}
          {showBanner && <NewPostsBanner onRefresh={handleRefresh} />}

          {/* Compose placeholder */}
          <div
            onClick={openCreate}
            style={{ display: 'flex', gap: 10, padding: '12px 16px', borderBottom: '1px solid var(--border)', cursor: 'pointer' }}
            onMouseEnter={e => (e.currentTarget.style.background = 'rgba(0,0,0,.01)')}
            onMouseLeave={e => (e.currentTarget.style.background = '')}
          >
            <Avatar userId={user.userId} displayName={user.displayName} size={40} />
            <div style={{ flex: 1 }}>
              <div style={{ padding: '8px 0', fontSize: 17, color: 'var(--text-secondary)' }}>いまどうしてる？</div>
            </div>
          </div>

          {/* Timeline */}
          {isLoading ? (
            <div style={{ display: 'flex', justifyContent: 'center', padding: 40 }}>
              <div style={{ width: 28, height: 28, border: '3px solid var(--border)', borderTopColor: 'var(--primary)', borderRadius: '50%', animation: 'spin 0.8s linear infinite' }} />
              <style>{`@keyframes spin { to { transform: rotate(360deg); } }`}</style>
            </div>
          ) : posts.length === 0 ? (
            <div style={{ textAlign: 'center', padding: '48px 20px', color: 'var(--text-secondary)' }}>
              <h3 style={{ fontSize: 20, fontWeight: 800, color: 'var(--text-primary)', marginBottom: 8 }}>投稿がありません</h3>
              <p style={{ fontSize: 15 }}>最初の投稿をしてみましょう！</p>
            </div>
          ) : (
            posts.map(post => (
              <PostCard
                key={post.id}
                post={post}
                currentUserId={user.userId}
                onEdit={setEditPost}
              />
            ))
          )}

          <InfiniteScrollSentinel
            onIntersect={handleFetchNext}
            isFetching={isFetchingNextPage}
            hasNextPage={!!hasNextPage}
          />
        </>
      ) : (
        <div style={{ textAlign: 'center', padding: '48px 20px', color: 'var(--text-secondary)' }}>
          <h3 style={{ fontSize: 20, fontWeight: 800, color: 'var(--text-primary)', marginBottom: 8 }}>フォロー中ユーザーがいません</h3>
          <p style={{ fontSize: 15 }}>ユーザーを検索してフォローしましょう！</p>
        </div>
      )}

      <EditPostModal post={editPost} onClose={() => setEditPost(null)} />
    </>
  )
}

function tabStyle(active: boolean): React.CSSProperties {
  return {
    flex: 1, padding: '15px 0', fontSize: 15,
    fontWeight: active ? 700 : 500,
    color: active ? 'var(--text-primary)' : 'var(--text-secondary)',
    transition: 'all .15s', textAlign: 'center',
    borderTop: 'none', borderLeft: 'none', borderRight: 'none', background: 'none', cursor: 'pointer',
    borderBottom: active ? '2px solid var(--primary)' : '2px solid transparent',
  }
}
