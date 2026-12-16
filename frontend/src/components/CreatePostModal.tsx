import { useState, useEffect, useRef } from 'react'
import Avatar from './Avatar'
import { useCreatePost } from '../hooks/usePosts'
import { useAuth } from '../contexts/AuthContext'

interface CreatePostModalProps {
  open: boolean
  onClose: () => void
}

const MAX = 280
const WARN = 240

export default function CreatePostModal({ open, onClose }: CreatePostModalProps) {
  const { user } = useAuth()
  const [content, setContent] = useState('')
  const taRef = useRef<HTMLTextAreaElement>(null)
  const createPost = useCreatePost(() => {
    setContent('')
    onClose()
  })

  useEffect(() => {
    if (open) {
      setContent('')
      setTimeout(() => taRef.current?.focus(), 50)
    }
  }, [open])

  useEffect(() => {
    function handleKey(e: KeyboardEvent) {
      if (e.key === 'Escape' && open) onClose()
    }
    document.addEventListener('keydown', handleKey)
    return () => document.removeEventListener('keydown', handleKey)
  }, [open, onClose])

  if (!open || !user) return null

  const len = content.length
  const disabled = content.trim().length === 0 || len > MAX || createPost.isPending

  function handleSubmit() {
    if (disabled) return
    createPost.mutate(content.trim())
  }

  const counterColor = len > MAX ? 'var(--danger)' : len > WARN ? '#f4a62a' : 'var(--text-secondary)'

  return (
    <div
      style={{ position: 'fixed', inset: 0, background: 'rgba(0,0,0,.5)', zIndex: 1000, display: 'flex', alignItems: 'flex-start', justifyContent: 'center', paddingTop: 50 }}
      onClick={onClose}
    >
      <div
        style={{ background: '#fff', borderRadius: 16, width: '100%', maxWidth: 600, maxHeight: 'calc(100vh - 70px)', overflowY: 'auto' }}
        onClick={e => e.stopPropagation()}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 14, padding: '12px 16px', borderBottom: '1px solid var(--border)', position: 'sticky', top: 0, background: '#fff', zIndex: 1, borderRadius: '16px 16px 0 0' }}>
          <button
            onClick={onClose}
            style={{ width: 34, height: 34, borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 16, cursor: 'pointer', border: 'none', background: 'none', transition: 'background .15s' }}
            onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
            onMouseLeave={e => (e.currentTarget.style.background = '')}
          >✕</button>
        </div>

        <div style={{ display: 'flex', gap: 10, padding: '12px 16px' }}>
          <Avatar userId={user.userId} displayName={user.displayName} size={46} />
          <textarea
            ref={taRef}
            value={content}
            onChange={e => setContent(e.target.value)}
            placeholder="いまどうしてる？"
            maxLength={MAX + 20}
            style={{ flex: 1, border: 'none', outline: 'none', fontSize: 18, resize: 'none', minHeight: 90, color: 'var(--text-primary)', fontFamily: 'inherit' }}
          />
        </div>

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '8px 16px', borderTop: '1px solid var(--border)' }}>
          <div style={{ display: 'flex', gap: 2 }}>
            <button
              title="画像を追加（後続対応予定）"
              disabled
              style={{ width: 34, height: 34, borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 17, color: 'var(--primary)', border: 'none', background: 'none', cursor: 'not-allowed', opacity: 0.5 }}
            >🖼️</button>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <span style={{ fontSize: 14, color: counterColor }}>{len} / {MAX}</span>
            <button
              onClick={handleSubmit}
              disabled={disabled}
              style={{
                padding: '7px 16px', background: disabled ? 'rgba(29,155,240,.5)' : 'var(--primary)',
                color: '#fff', borderRadius: 20, fontSize: 14, fontWeight: 700,
                cursor: disabled ? 'not-allowed' : 'pointer', border: 'none', transition: 'background .2s',
              }}
            >
              {createPost.isPending ? '投稿中...' : '投稿'}
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}
