interface NewPostsBannerProps {
  onRefresh: () => void
}

export default function NewPostsBanner({ onRefresh }: NewPostsBannerProps) {
  return (
    <div
      onClick={onRefresh}
      style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '10px 16px',
        background: 'var(--primary)',
        color: '#fff',
        fontSize: 14,
        fontWeight: 600,
        cursor: 'pointer',
        transition: 'background .15s',
        borderBottom: '1px solid var(--border)',
      }}
      onMouseEnter={e => (e.currentTarget.style.background = 'var(--primary-hover)')}
      onMouseLeave={e => (e.currentTarget.style.background = 'var(--primary)')}
    >
      新しい投稿があります。タップして更新 ↑
    </div>
  )
}
