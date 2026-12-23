import { useState, useEffect, useRef } from 'react'
import Avatar from './Avatar'
import { useCreatePost } from '../hooks/usePosts'
import { useAuth } from '../contexts/AuthContext'
import { getPresignedUrl, uploadToS3 } from '../api/upload'

interface CreatePostModalProps {
  open: boolean
  onClose: () => void
}

const MAX = 280
const WARN = 240
const ACCEPT = 'image/jpeg,image/png,image/gif,image/webp'

export default function CreatePostModal({ open, onClose }: CreatePostModalProps) {
  const { user } = useAuth()
  const [content, setContent] = useState('')
  const [imageFile, setImageFile] = useState<File | null>(null)
  const [imagePreview, setImagePreview] = useState<string | null>(null)
  const [uploading, setUploading] = useState(false)
  const [uploadError, setUploadError] = useState(false)
  const taRef = useRef<HTMLTextAreaElement>(null)
  const fileRef = useRef<HTMLInputElement>(null)

  const createPost = useCreatePost(() => {
    setContent('')
    setImageFile(null)
    setImagePreview(null)
    onClose()
  })

  useEffect(() => {
    if (open) {
      setContent('')
      setImageFile(null)
      setImagePreview(null)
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
  const isWorking = uploading || createPost.isPending
  const disabled = content.trim().length === 0 || len > MAX || isWorking

  function handleImageChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]
    if (!file) return
    setImageFile(file)
    setImagePreview(URL.createObjectURL(file))
  }

  function removeImage() {
    setImageFile(null)
    setImagePreview(null)
    if (fileRef.current) fileRef.current.value = ''
  }

  async function handleSubmit() {
    if (disabled) return
    let imageUrl: string | null = null
    if (imageFile) {
      setUploading(true)
      setUploadError(false)
      try {
        const { uploadUrl, imageUrl: url } = await getPresignedUrl(imageFile, 'posts')
        await uploadToS3(uploadUrl, imageFile)
        imageUrl = url
      } catch {
        // 画像のアップロードに失敗したら投稿せず、入力内容を残してエラーを表示する
        setUploadError(true)
        return
      } finally {
        setUploading(false)
      }
    }
    createPost.mutate({ content: content.trim(), imageUrl })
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
          <div style={{ flex: 1, minWidth: 0 }}>
            <textarea
              ref={taRef}
              value={content}
              onChange={e => setContent(e.target.value)}
              placeholder="いまどうしてる？"
              maxLength={MAX + 20}
              style={{ width: '100%', border: 'none', outline: 'none', fontSize: 18, resize: 'none', minHeight: 90, color: 'var(--text-primary)', fontFamily: 'inherit', boxSizing: 'border-box' }}
            />

            {uploadError && (
              <div role="alert" style={{ marginTop: 8, color: 'var(--danger)', fontSize: 14 }}>
                画像のアップロードに失敗しました。もう一度お試しください
              </div>
            )}

            {/* Image preview */}
            {imagePreview && (
              <div style={{ position: 'relative', marginTop: 8, borderRadius: 12, overflow: 'hidden', maxHeight: 320 }}>
                <img src={imagePreview} alt="preview" style={{ width: '100%', objectFit: 'cover', display: 'block', maxHeight: 320 }} />
                <button
                  onClick={removeImage}
                  style={{
                    position: 'absolute', top: 8, right: 8, width: 28, height: 28, borderRadius: '50%',
                    background: 'rgba(0,0,0,.6)', color: '#fff', border: 'none', cursor: 'pointer',
                    display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 14,
                  }}
                >✕</button>
              </div>
            )}
          </div>
        </div>

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '8px 16px', borderTop: '1px solid var(--border)' }}>
          <div style={{ display: 'flex', gap: 2 }}>
            <input ref={fileRef} type="file" accept={ACCEPT} style={{ display: 'none' }} onChange={handleImageChange} />
            <button
              onClick={() => fileRef.current?.click()}
              disabled={!!imageFile}
              title="画像を追加"
              style={{
                width: 34, height: 34, borderRadius: '50%', display: 'flex', alignItems: 'center',
                justifyContent: 'center', fontSize: 17, color: 'var(--primary)', border: 'none',
                background: 'none', cursor: imageFile ? 'not-allowed' : 'pointer', opacity: imageFile ? 0.5 : 1,
                transition: 'background .15s',
              }}
              onMouseEnter={e => { if (!imageFile) e.currentTarget.style.background = 'rgba(29,155,240,.1)' }}
              onMouseLeave={e => (e.currentTarget.style.background = '')}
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
              {uploading ? 'アップロード中...' : createPost.isPending ? '投稿中...' : '投稿'}
            </button>
          </div>
        </div>
      </div>
    </div>
  )
}
