import { useState, useEffect, useRef } from 'react'
import { useUpdatePost } from '../hooks/usePosts'
import type { Post } from '../types/post'

interface EditPostModalProps {
  post: Post | null
  onClose: () => void
}

const MAX = 280
const WARN = 240

export default function EditPostModal({ post, onClose }: EditPostModalProps) {
  const [content, setContent] = useState('')
  const taRef = useRef<HTMLTextAreaElement>(null)
  const updatePost = useUpdatePost()

  useEffect(() => {
    if (post) {
      setContent(post.content)
      setTimeout(() => {
        const ta = taRef.current
        if (ta) { ta.focus(); ta.setSelectionRange(ta.value.length, ta.value.length) }
      }, 50)
    }
  }, [post])

  useEffect(() => {
    function handleKey(e: KeyboardEvent) {
      if (e.key === 'Escape' && post) onClose()
    }
    document.addEventListener('keydown', handleKey)
    return () => document.removeEventListener('keydown', handleKey)
  }, [post, onClose])

  if (!post) return null

  const len = content.length
  const disabled = content.trim().length === 0 || len > MAX || updatePost.isPending
  const counterColor = len > MAX ? 'var(--danger)' : len > WARN ? '#f4a62a' : 'var(--text-secondary)'

  function handleSubmit() {
    if (disabled || !post) return
    updatePost.mutate(
      { id: post.id, content: content.trim() },
      { onSuccess: onClose },
    )
  }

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
          <span style={{ fontSize: 19, fontWeight: 800 }}>投稿を編集</span>
        </div>

        <div style={{ padding: 16 }}>
          <textarea
            ref={taRef}
            value={content}
            onChange={e => setContent(e.target.value)}
            maxLength={MAX + 20}
            style={{ width: '100%', border: '1px solid var(--border)', borderRadius: 10, padding: '9px 12px', fontSize: 16, resize: 'none', outline: 'none', minHeight: 120, fontFamily: 'inherit', transition: 'border-color .2s' }}
            onFocus={e => (e.currentTarget.style.borderColor = 'var(--primary)')}
            onBlur={e => (e.currentTarget.style.borderColor = 'var(--border)')}
          />
          <div style={{ textAlign: 'right', marginTop: 4 }}>
            <span style={{ fontSize: 14, color: counterColor }}>{len} / {MAX}</span>
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'flex-end', gap: 10, padding: '12px 16px', borderTop: '1px solid var(--border)' }}>
          <button
            onClick={onClose}
            style={{ padding: '7px 15px', borderRadius: 20, fontSize: 14, fontWeight: 600, border: '1px solid var(--border)', color: 'var(--text-primary)', cursor: 'pointer', background: 'none', transition: 'background .15s' }}
            onMouseEnter={e => (e.currentTarget.style.background = 'var(--bg-secondary)')}
            onMouseLeave={e => (e.currentTarget.style.background = '')}
          >キャンセル</button>
          <button
            onClick={handleSubmit}
            disabled={disabled}
            style={{ padding: '7px 16px', background: disabled ? 'rgba(29,155,240,.5)' : 'var(--primary)', color: '#fff', borderRadius: 20, fontSize: 14, fontWeight: 700, cursor: disabled ? 'not-allowed' : 'pointer', border: 'none', transition: 'background .2s' }}
          >
            {updatePost.isPending ? '更新中...' : '更新'}
          </button>
        </div>
      </div>
    </div>
  )
}
