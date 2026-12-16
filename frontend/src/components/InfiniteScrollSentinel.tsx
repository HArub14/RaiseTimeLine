import { useEffect, useRef } from 'react'

interface InfiniteScrollSentinelProps {
  onIntersect: () => void
  isFetching: boolean
  hasNextPage: boolean
}

export default function InfiniteScrollSentinel({ onIntersect, isFetching, hasNextPage }: InfiniteScrollSentinelProps) {
  const ref = useRef<HTMLDivElement>(null)
  const isFetchingRef = useRef(isFetching)
  isFetchingRef.current = isFetching

  useEffect(() => {
    if (!hasNextPage) return
    const el = ref.current
    if (!el) return

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0].isIntersecting && !isFetchingRef.current) {
          onIntersect()
        }
      },
      { threshold: 0.1 },
    )
    observer.observe(el)
    return () => observer.disconnect()
  }, [onIntersect, hasNextPage])

  if (!hasNextPage) return null

  return (
    <div ref={ref} style={{ display: 'flex', justifyContent: 'center', padding: '20px 0' }}>
      {isFetching && (
        <div style={{ width: 24, height: 24, border: '3px solid var(--border)', borderTopColor: 'var(--primary)', borderRadius: '50%', animation: 'spin 0.8s linear infinite' }} />
      )}
      <style>{`@keyframes spin { to { transform: rotate(360deg); } }`}</style>
    </div>
  )
}
