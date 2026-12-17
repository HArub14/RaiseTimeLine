import { useState } from 'react'
import { useFollowUser } from '../hooks/useFollow'

interface FollowButtonProps {
  username: string
  isFollowing: boolean
}

export default function FollowButton({ username, isFollowing }: FollowButtonProps) {
  const [hover, setHover] = useState(false)
  const { mutate, isPending } = useFollowUser(username)

  const label = isFollowing
    ? (hover ? 'フォロー解除' : 'フォロー中')
    : 'フォローする'

  const bg = isFollowing
    ? (hover ? 'rgba(249,24,128,.1)' : 'transparent')
    : 'var(--primary)'

  const color = isFollowing
    ? (hover ? 'var(--danger)' : 'var(--text-primary)')
    : '#fff'

  const border = isFollowing ? '1.5px solid var(--border)' : 'none'

  return (
    <button
      onClick={() => mutate(!isFollowing)}
      disabled={isPending}
      onMouseEnter={() => setHover(true)}
      onMouseLeave={() => setHover(false)}
      style={{
        padding: '7px 18px', borderRadius: 24, fontWeight: 700, fontSize: 14,
        background: bg, color, border, cursor: isPending ? 'not-allowed' : 'pointer',
        transition: 'all .15s', minWidth: 110,
      }}
    >
      {label}
    </button>
  )
}
