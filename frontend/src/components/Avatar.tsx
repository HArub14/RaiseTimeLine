const AV_COLORS = [
  '#1d9bf0', '#f4a62a', '#f91880', '#794bc4',
  '#00ba7c', '#ff7008', '#15af92', '#e0245e',
]

interface AvatarProps {
  userId: number
  displayName: string
  profileImageUrl?: string | null
  size?: number
}

export default function Avatar({ userId, displayName, profileImageUrl, size = 40 }: AvatarProps) {
  const bg = AV_COLORS[((userId - 1) % AV_COLORS.length + AV_COLORS.length) % AV_COLORS.length]
  const initial = (displayName || '?').charAt(0).toUpperCase()
  const fontSize = Math.max(10, Math.round(size * 0.38))

  const style: React.CSSProperties = {
    width: size,
    height: size,
    borderRadius: '50%',
    flexShrink: 0,
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    fontWeight: 700,
    color: '#fff',
    overflow: 'hidden',
    userSelect: 'none',
    fontSize,
    background: profileImageUrl ? undefined : bg,
  }

  if (profileImageUrl) {
    return (
      <div style={style}>
        <img src={profileImageUrl} alt={displayName} style={{ width: '100%', height: '100%', objectFit: 'cover' }} />
      </div>
    )
  }

  return <div style={style}>{initial}</div>
}
