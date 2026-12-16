interface NewPostsBannerProps {
  onRefresh: () => void
}

export default function NewPostsBanner({ onRefresh }: NewPostsBannerProps) {
  return (
    <>
      <style>{`
        @keyframes slideDown {
          from { opacity: 0; transform: translateX(-50%) translateY(-16px); }
          to   { opacity: 1; transform: translateX(-50%) translateY(0); }
        }
      `}</style>
      <button
        onClick={onRefresh}
        style={{
          position: 'fixed',
          top: 72,
          left: '50%',
          transform: 'translateX(-50%)',
          zIndex: 200,
          display: 'flex',
          alignItems: 'center',
          gap: 8,
          padding: '10px 20px',
          background: 'var(--primary)',
          color: '#fff',
          fontSize: 14,
          fontWeight: 700,
          borderRadius: 24,
          boxShadow: '0 4px 16px rgba(29,155,240,.45)',
          cursor: 'pointer',
          whiteSpace: 'nowrap',
          animation: 'slideDown .22s ease-out',
          userSelect: 'none',
          border: 'none',
        }}
        onMouseEnter={e => (e.currentTarget.style.background = 'var(--primary-hover, #1a8cd8)')}
        onMouseLeave={e => (e.currentTarget.style.background = 'var(--primary)')}
      >
        <span style={{ fontSize: 16 }}>↑</span>
        新しい投稿があります
      </button>
    </>
  )
}
