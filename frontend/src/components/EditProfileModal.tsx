import { useState, useEffect, useRef } from 'react'
import { useUpdateProfile } from '../hooks/useProfile'
import { useQueryClient } from '@tanstack/react-query'
import { apiUsers } from '../api/users'
import { getPresignedUrl, uploadToS3 } from '../api/upload'
import Avatar from './Avatar'
import type { UserProfile } from '../types/user'

interface EditProfileModalProps {
  profile: UserProfile
  onClose: () => void
}

export default function EditProfileModal({ profile, onClose }: EditProfileModalProps) {
  const [displayName, setDisplayName] = useState(profile.displayName)
  const [bio, setBio] = useState(profile.bio ?? '')
  const [avatarPreview, setAvatarPreview] = useState<string | null>(profile.profileImageUrl)
  const [avatarFile, setAvatarFile] = useState<File | null>(null)
  const [avatarUploading, setAvatarUploading] = useState(false)
  const fileRef = useRef<HTMLInputElement>(null)
  const qc = useQueryClient()
  const { mutate, isPending } = useUpdateProfile()

  useEffect(() => {
    function onKey(e: KeyboardEvent) {
      if (e.key === 'Escape') onClose()
    }
    document.addEventListener('keydown', onKey)
    return () => document.removeEventListener('keydown', onKey)
  }, [onClose])

  function handleAvatarChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]
    if (!file) return
    setAvatarFile(file)
    setAvatarPreview(URL.createObjectURL(file))
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (!displayName.trim()) return

    if (avatarFile) {
      setAvatarUploading(true)
      try {
        const { uploadUrl, imageUrl } = await getPresignedUrl(avatarFile, 'avatars')
        await uploadToS3(uploadUrl, avatarFile)
        const updated = await apiUsers.updateAvatar(imageUrl)
        qc.setQueryData(['profile', updated.username], updated)
      } finally {
        setAvatarUploading(false)
      }
    }

    mutate({ displayName: displayName.trim(), bio: bio.trim() }, { onSuccess: onClose })
  }

  return (
    <div
      style={{
        position: 'fixed', inset: 0, background: 'rgba(0,0,0,.5)',
        display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 200,
      }}
      onClick={e => { if (e.target === e.currentTarget) onClose() }}
    >
      <div style={{
        background: 'var(--bg-primary)', borderRadius: 16, width: '90%', maxWidth: 480,
        padding: '20px 24px',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', marginBottom: 20 }}>
          <span style={{ fontWeight: 800, fontSize: 18, flex: 1 }}>プロフィールを編集</span>
          <button
            onClick={onClose}
            style={{ background: 'none', border: 'none', fontSize: 20, cursor: 'pointer', color: 'var(--text-secondary)' }}
          >✕</button>
        </div>

        <form onSubmit={handleSubmit}>
          {/* Avatar upload */}
          <div style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 20 }}>
            <div style={{ position: 'relative', cursor: 'pointer' }} onClick={() => fileRef.current?.click()}>
              <Avatar userId={profile.id} displayName={displayName || profile.displayName} profileImageUrl={avatarPreview} size={64} />
              <div style={{
                position: 'absolute', inset: 0, borderRadius: '50%',
                background: 'rgba(0,0,0,.35)', display: 'flex', alignItems: 'center', justifyContent: 'center',
                fontSize: 18, color: '#fff', opacity: 0, transition: 'opacity .15s',
              }}
                onMouseEnter={e => (e.currentTarget.style.opacity = '1')}
                onMouseLeave={e => (e.currentTarget.style.opacity = '0')}
              >📷</div>
            </div>
            <input ref={fileRef} type="file" accept="image/jpeg,image/png,image/gif,image/webp" style={{ display: 'none' }} onChange={handleAvatarChange} />
            <div>
              <button type="button" onClick={() => fileRef.current?.click()} style={{ background: 'none', border: '1.5px solid var(--border)', borderRadius: 20, padding: '5px 14px', cursor: 'pointer', fontSize: 13, fontWeight: 600 }}>
                画像を変更
              </button>
              {avatarUploading && <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 4 }}>アップロード中...</div>}
            </div>
          </div>

          <label style={{ display: 'block', marginBottom: 14 }}>
            <span style={{ fontSize: 13, color: 'var(--text-secondary)', display: 'block', marginBottom: 4 }}>
              表示名 <span style={{ color: 'var(--danger)' }}>*</span>
            </span>
            <input
              value={displayName}
              onChange={e => setDisplayName(e.target.value)}
              maxLength={100}
              required
              style={{
                width: '100%', padding: '10px 12px', borderRadius: 8, fontSize: 15,
                border: '1.5px solid var(--border)', background: 'var(--bg-primary)',
                color: 'var(--text-primary)', boxSizing: 'border-box',
              }}
            />
          </label>

          <label style={{ display: 'block', marginBottom: 20 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 4 }}>
              <span style={{ fontSize: 13, color: 'var(--text-secondary)' }}>自己紹介</span>
              <span style={{ fontSize: 12, color: bio.length > 150 ? 'var(--danger)' : 'var(--text-secondary)' }}>
                {bio.length}/160
              </span>
            </div>
            <textarea
              value={bio}
              onChange={e => setBio(e.target.value)}
              maxLength={160}
              rows={3}
              style={{
                width: '100%', padding: '10px 12px', borderRadius: 8, fontSize: 15,
                border: '1.5px solid var(--border)', background: 'var(--bg-primary)',
                color: 'var(--text-primary)', resize: 'vertical', boxSizing: 'border-box',
              }}
            />
          </label>

          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
            <button
              type="button"
              onClick={onClose}
              style={{
                padding: '8px 20px', borderRadius: 24, fontWeight: 700,
                border: '1.5px solid var(--border)', background: 'none',
                cursor: 'pointer', fontSize: 14,
              }}
            >キャンセル</button>
            <button
              type="submit"
              disabled={isPending || avatarUploading || !displayName.trim()}
              style={{
                padding: '8px 20px', borderRadius: 24, fontWeight: 700,
                background: 'var(--primary)', color: '#fff', border: 'none',
                cursor: (isPending || avatarUploading) ? 'not-allowed' : 'pointer', fontSize: 14,
                opacity: !displayName.trim() ? 0.5 : 1,
              }}
            >
              {avatarUploading ? 'アップロード中...' : isPending ? '保存中...' : '保存'}
            </button>
          </div>
        </form>
      </div>
    </div>
  )
}
