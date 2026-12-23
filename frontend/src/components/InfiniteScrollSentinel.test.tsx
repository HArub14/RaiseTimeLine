import { describe, expect, it, vi } from 'vitest'
import { act, render } from '@testing-library/react'
import InfiniteScrollSentinel from './InfiniteScrollSentinel'

// setup.ts で差し込んでいる IntersectionObserver のスタブ
interface ObserverStub {
  observe: ReturnType<typeof vi.fn>
  disconnect: ReturnType<typeof vi.fn>
  trigger: (isIntersecting: boolean) => void
}
const observers = () => (globalThis.IntersectionObserver as unknown as { instances: ObserverStub[] }).instances

describe('InfiniteScrollSentinel', () => {
  it('次のページがなければ何も描画せず、監視も始めない', () => {
    const { container } = render(<InfiniteScrollSentinel onIntersect={vi.fn()} isFetching={false} hasNextPage={false} />)

    expect(container).toBeEmptyDOMElement()
    expect(observers()).toHaveLength(0)
  })

  it('次のページがあれば要素を監視する', () => {
    render(<InfiniteScrollSentinel onIntersect={vi.fn()} isFetching={false} hasNextPage={true} />)

    expect(observers()).toHaveLength(1)
    expect(observers()[0].observe).toHaveBeenCalledTimes(1)
  })

  it('画面に入ったら onIntersect を呼び、画面外のときは呼ばない', () => {
    const onIntersect = vi.fn()
    render(<InfiniteScrollSentinel onIntersect={onIntersect} isFetching={false} hasNextPage={true} />)

    act(() => observers()[0].trigger(false))
    expect(onIntersect).not.toHaveBeenCalled()

    act(() => observers()[0].trigger(true))
    expect(onIntersect).toHaveBeenCalledTimes(1)
  })

  it('取得中は画面に入っても onIntersect を呼ばない（二重取得の防止）', () => {
    const onIntersect = vi.fn()
    render(<InfiniteScrollSentinel onIntersect={onIntersect} isFetching={true} hasNextPage={true} />)

    act(() => observers()[0].trigger(true))

    expect(onIntersect).not.toHaveBeenCalled()
  })

  it('取得中の状態が変わっても、再描画後の最新値で判定する（監視は作り直さない）', () => {
    const onIntersect = vi.fn()
    const { rerender } = render(<InfiniteScrollSentinel onIntersect={onIntersect} isFetching={true} hasNextPage={true} />)

    rerender(<InfiniteScrollSentinel onIntersect={onIntersect} isFetching={false} hasNextPage={true} />)
    act(() => observers()[0].trigger(true))

    expect(onIntersect).toHaveBeenCalledTimes(1)
    expect(observers()).toHaveLength(1)
  })

  it('アンマウント時に監視を解除する', () => {
    const { unmount } = render(<InfiniteScrollSentinel onIntersect={vi.fn()} isFetching={false} hasNextPage={true} />)

    unmount()

    expect(observers()[0].disconnect).toHaveBeenCalled()
  })

  it('次のページがなくなったら監視を解除する', () => {
    const { rerender, container } = render(
      <InfiniteScrollSentinel onIntersect={vi.fn()} isFetching={false} hasNextPage={true} />,
    )

    rerender(<InfiniteScrollSentinel onIntersect={vi.fn()} isFetching={false} hasNextPage={false} />)

    expect(observers()[0].disconnect).toHaveBeenCalled()
    expect(container).toBeEmptyDOMElement()
  })
})
