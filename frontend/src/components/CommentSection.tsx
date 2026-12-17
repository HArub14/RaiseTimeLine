import { useState, useRef, useEffect } from 'react'
import Avatar from './Avatar'
import { useComments, useCreateComment, useDeleteComment } from '../hooks/useComments'
import type { Comment } from '../types/post'

interface CommentSectionProps {
  postId: number
  currentUserId: number
  onCountChange: (delta: number) => void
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

export default function CommentSection({ postId, currentUserId, onCountChange }: CommentSectionProps) {
  const [text, setText] = useState('')
  const textareaRef = useRef<HTMLTextAreaElement>(null)

  const { data, fetchNextPage, hasNextPage, isFetchingNextPage, isLoading } = useComments(postId, true)
  const createComment = useCreateComment(postId)
  const deleteComment = useDeleteComment(postId)

  const comments = data?.pages.flatMap(p => p.content) ?? []

  useEffect(() => {
    textareaRef.current?.focus()
  }, [])

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    const trimmed = text.trim()
    if (!trimmed || createComment.isPending) return
    createComment.mutate(trimmed, {
      onSuccess: () => {
        setText('')
        onCountChange(1)
      },
    })
  }

  function handleDelete(comment: Comment) {
    if (!window.confirm('このコメントを削除しますか？')) return
    deleteComment.mutate(comment.id, {
      onSuccess: () => onCountChange(-1),
    })
  }

  function handleKeyDown(e: React.KeyboardEvent<HTMLTextAreaElement>) {
    if ((e.metaKey || e.ctrlKey) && e.key === 'Enter') handleSubmit(e as unknown as React.FormEvent)
  }

  const remaining = 280 - text.length

  return (
    <div style={{ borderTop: '1px solid var(--border)', paddingTop: 4 }}>
      {/* Comment input */}
      <form onSubmit={handleSubmit} style={{ display: 'flex', gap: 10, padding: '10px 16px 8px' }}>
        <Avatar userId={currentUserId} displayName="" size={34} />
        <div style={{ flex: 1 }}>
          <textarea
            ref={textareaRef}
            value={text}
            onChange={e => setText(e.target.value)}
            onKeyDown={handleKeyDown}
            placeholder="コメントを入力…"
            maxLength={280}
            rows={2}
            style={{
              width: '100%', resize: 'none', border: 'none', outline: 'none',
              fontSize: 14, lineHeight: 1.5, background: 'transparent',
              fontFamily: 'inherit', color: 'var(--text-primary)',
            }}
          />
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginTop: 4 }}>
            <span style={{ fontSize: 12, color: remaining < 20 ? (remaining < 0 ? 'var(--danger)' : '#f59e0b') : 'var(--text-secondary)' }}>
              {remaining < 50 ? remaining : ''}
            </span>
            <button
              type="submit"
              disabled={!text.trim() || remaining < 0 || createComment.isPending}
              style={{
                padding: '5px 14px', borderRadius: 20, fontSize: 13, fontWeight: 700,
                background: !text.trim() || remaining < 0 ? 'var(--border)' : 'var(--primary)',
                color: !text.trim() || remaining < 0 ? 'var(--text-secondary)' : '#fff',
                border: 'none', cursor: !text.trim() || remaining < 0 ? 'default' : 'pointer',
                transition: 'all .15s',
              }}
            >
              {createComment.isPending ? '送信中…' : '返信'}
            </button>
          </div>
        </div>
      </form>

      {/* Comment list */}
      {isLoading ? (
        <div style={{ display: 'flex', justifyContent: 'center', padding: '12px 0' }}>
          <div style={{ width: 20, height: 20, border: '2px solid var(--border)', borderTopColor: 'var(--primary)', borderRadius: '50%', animation: 'spin 0.8s linear infinite' }} />
        </div>
      ) : comments.length === 0 ? (
        <div style={{ padding: '8px 16px 12px', fontSize: 13, color: 'var(--text-secondary)' }}>
          まだコメントはありません
        </div>
      ) : (
        <>
          {comments.map(comment => (
            <div key={comment.id} style={{ display: 'flex', gap: 8, padding: '8px 16px', borderTop: '1px solid var(--border)' }}>
              <Avatar
                userId={comment.authorId}
                displayName={comment.authorDisplayName}
                profileImageUrl={comment.authorProfileImageUrl}
                size={32}
              />
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 4, flexWrap: 'wrap', marginBottom: 2 }}>
                  <span style={{ fontWeight: 700, fontSize: 13 }}>{comment.authorDisplayName}</span>
                  <span style={{ color: 'var(--text-secondary)', fontSize: 12 }}>@{comment.authorUsername}</span>
                  <span style={{ color: 'var(--text-secondary)', fontSize: 12 }}>·</span>
                  <span style={{ color: 'var(--text-secondary)', fontSize: 12 }}>{fmtDate(comment.createdAt)}</span>
                  {comment.authorId === currentUserId && (
                    <button
                      onClick={() => handleDelete(comment)}
                      style={{
                        marginLeft: 'auto', fontSize: 11, color: 'var(--danger)',
                        border: 'none', background: 'none', cursor: 'pointer', padding: '1px 6px',
                        borderRadius: 4, transition: 'background .15s',
                      }}
                      onMouseEnter={e => (e.currentTarget.style.background = 'rgba(239,68,68,.08)')}
                      onMouseLeave={e => (e.currentTarget.style.background = '')}
                    >
                      削除
                    </button>
                  )}
                </div>
                <div style={{ fontSize: 14, lineHeight: 1.5, whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}>
                  {comment.content}
                </div>
              </div>
            </div>
          ))}
          {hasNextPage && (
            <button
              onClick={() => fetchNextPage()}
              disabled={isFetchingNextPage}
              style={{
                width: '100%', padding: '8px 0', fontSize: 13, color: 'var(--primary)',
                border: 'none', background: 'none', cursor: 'pointer', borderTop: '1px solid var(--border)',
              }}
            >
              {isFetchingNextPage ? '読み込み中…' : 'もっと見る'}
            </button>
          )}
        </>
      )}
    </div>
  )
}
