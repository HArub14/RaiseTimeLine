import { useState, useRef, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import Avatar from './Avatar'
import CommentSection from './CommentSection'
import { useDeletePost } from '../hooks/usePosts'
import { useLikePost } from '../hooks/useLikes'
import type { Post } from '../types/post'

interface PostCardProps {
  post: Post
  currentUserId: number
  onEdit: (post: Post) => void
}

function fmtDate(iso: string): string {
  const d = new Date(iso.endsWith('Z') ? iso : iso + 'Z')
  const now = new Date()
  const diff = (now.getTime() - d.getTime()) / 1000
  if (diff < 60) return 'たった今'
  if (diff < 3600) return `${Math.floor(diff / 60)}分前`
  if (diff < 86400) return `${Math.floor(diff / 3600)}時間前`
  return `${d.getMonth() + 1}月${d.getDate()}日`
}

export default function PostCard({ post, currentUserId, onEdit }: PostCardProps) {
  const [menuOpen, setMenuOpen] = useState(false)
  const [showComments, setShowComments] = useState(false)
  const [likedByMe, setLikedByMe] = useState(post.likedByMe)
  const [likeCount, setLikeCount] = useState(post.likeCount)
  const [commentCount, setCommentCount] = useState(post.commentCount)
  const menuRef = useRef<HTMLDivElement>(null)

  const navigate = useNavigate()
  const deletePost = useDeletePost()
  const likePost = useLikePost()
  const isOwn = post.authorId === currentUserId

  useEffect(() => {
    function handleClick(e: MouseEvent) {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) {
        setMenuOpen(false)
      }
    }
    document.addEventListener('click', handleClick)
    return () => document.removeEventListener('click', handleClick)
  }, [])

  function handleDelete() {
    setMenuOpen(false)
    if (!window.confirm('この投稿を削除しますか？')) return
    deletePost.mutate(post.id)
  }

  function handleLike() {
    const next = !likedByMe
    setLikedByMe(next)
    setLikeCount(c => c + (next ? 1 : -1))
    likePost.mutate(
      { postId: post.id, liked: next },
      {
        onError: () => {
          setLikedByMe(!next)
          setLikeCount(c => c + (next ? -1 : 1))
        },
        onSuccess: (data) => {
          setLikeCount(data.likeCount)
          setLikedByMe(data.likedByMe)
        },
      }
    )
  }

  function handleCommentCountChange(delta: number) {
    setCommentCount(c => c + delta)
  }

  return (
    <div style={{
      borderBottom: '1px solid var(--border)',
      transition: 'background .15s',
    }}
      onMouseEnter={e => (e.currentTarget.style.background = 'rgba(0,0,0,.015)')}
      onMouseLeave={e => (e.currentTarget.style.background = '')}
    >
      <div style={{ display: 'flex', gap: 10, padding: '12px 16px' }}>
        <div onClick={() => navigate(`/profile/${post.authorUsername}`)} style={{ cursor: 'pointer' }}>
          <Avatar
            userId={post.authorId}
            displayName={post.authorDisplayName}
            profileImageUrl={post.authorProfileImageUrl}
            size={46}
          />
        </div>
        <div style={{ flex: 1, minWidth: 0 }}>
          {/* Header row */}
          <div style={{ display: 'flex', alignItems: 'center', gap: 4, marginBottom: 2, flexWrap: 'wrap' }}>
            <span
              onClick={() => navigate(`/profile/${post.authorUsername}`)}
              style={{ fontWeight: 700, fontSize: 15, cursor: 'pointer' }}
              onMouseEnter={e => (e.currentTarget.style.textDecoration = 'underline')}
              onMouseLeave={e => (e.currentTarget.style.textDecoration = '')}
            >{post.authorDisplayName}</span>
            <span style={{ color: 'var(--text-secondary)', fontSize: 14 }}>@{post.authorUsername}</span>
            <span style={{ color: 'var(--text-secondary)' }}>·</span>
            <span style={{ color: 'var(--text-secondary)', fontSize: 14 }}>{fmtDate(post.createdAt)}</span>
            {post.edited && (
              <span style={{ fontSize: 11, color: 'var(--text-secondary)', background: 'var(--bg-secondary)', padding: '1px 5px', borderRadius: 4 }}>
                編集済み
              </span>
            )}
            {isOwn && (
              <div ref={menuRef} style={{ marginLeft: 'auto', position: 'relative' }}>
                <button
                  onClick={e => { e.stopPropagation(); setMenuOpen(v => !v) }}
                  style={{
                    width: 30, height: 30, borderRadius: '50%',
                    display: 'flex', alignItems: 'center', justifyContent: 'center',
                    color: 'var(--text-secondary)', fontSize: 15,
                    transition: 'all .15s', cursor: 'pointer', border: 'none', background: 'none',
                  }}
                  onMouseEnter={e => { e.currentTarget.style.background = 'rgba(29,155,240,.1)'; e.currentTarget.style.color = 'var(--primary)' }}
                  onMouseLeave={e => { e.currentTarget.style.background = ''; e.currentTarget.style.color = 'var(--text-secondary)' }}
                >⋯</button>
                {menuOpen && (
                  <div style={{
                    position: 'absolute', right: 0, top: 34,
                    background: '#fff', border: '1px solid var(--border)',
                    borderRadius: 12, boxShadow: '0 4px 16px rgba(0,0,0,.12)',
                    zIndex: 100, minWidth: 150, overflow: 'hidden',
                  }}>
                    <button
                      onClick={() => { setMenuOpen(false); onEdit(post) }}
                      style={{ display: 'block', width: '100%', padding: '11px 16px', textAlign: 'left', fontSize: 14, transition: 'background .15s', cursor: 'pointer', border: 'none', background: 'none' }}
                      onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
                      onMouseLeave={e => (e.currentTarget.style.background = '')}
                    >✏️ 編集</button>
                    <button
                      onClick={handleDelete}
                      style={{ display: 'block', width: '100%', padding: '11px 16px', textAlign: 'left', fontSize: 14, color: 'var(--danger)', transition: 'background .15s', cursor: 'pointer', border: 'none', background: 'none' }}
                      onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
                      onMouseLeave={e => (e.currentTarget.style.background = '')}
                    >🗑️ 削除</button>
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Content */}
          <div style={{ fontSize: 15, lineHeight: 1.6, marginBottom: 6, whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>
            {post.content}
          </div>

          {/* Image */}
          {post.imageUrl && (
            <div style={{ marginBottom: 8, borderRadius: 12, overflow: 'hidden', border: '1px solid var(--border)' }}>
              <img
                src={post.imageUrl}
                alt="投稿画像"
                style={{ width: '100%', maxHeight: 400, objectFit: 'cover', display: 'block', cursor: 'pointer' }}
                onClick={() => window.open(post.imageUrl!, '_blank')}
              />
            </div>
          )}

          {/* Action buttons */}
          <div style={{ display: 'flex', gap: 4, marginTop: 2 }}>
            {/* Comment button */}
            <ActionButton
              onClick={() => setShowComments(v => !v)}
              active={showComments}
              activeColor="var(--primary)"
              label={`💬 ${commentCount > 0 ? commentCount : ''}`}
            />
            {/* Like button */}
            <ActionButton
              onClick={handleLike}
              active={likedByMe}
              activeColor="#e11d48"
              label={`${likedByMe ? '❤️' : '🤍'} ${likeCount > 0 ? likeCount : ''}`}
            />
          </div>
        </div>
      </div>

      {/* Comment section */}
      {showComments && (
        <CommentSection
          postId={post.id}
          currentUserId={currentUserId}
          onCountChange={handleCommentCountChange}
        />
      )}
    </div>
  )
}

interface ActionButtonProps {
  onClick: () => void
  active: boolean
  activeColor: string
  label: string
}

function ActionButton({ onClick, active, activeColor, label }: ActionButtonProps) {
  return (
    <button
      onClick={onClick}
      style={{
        display: 'flex', alignItems: 'center', gap: 5,
        fontSize: 13, fontWeight: active ? 700 : 400,
        color: active ? activeColor : 'var(--text-secondary)',
        borderRadius: 24, padding: '4px 10px',
        border: 'none', background: 'none', cursor: 'pointer',
        transition: 'all .15s',
      }}
      onMouseEnter={e => { e.currentTarget.style.background = `${activeColor}18` }}
      onMouseLeave={e => { e.currentTarget.style.background = '' }}
    >
      {label}
    </button>
  )
}
