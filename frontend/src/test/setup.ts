import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach, beforeEach, vi } from 'vitest'

/**
 * メモリ上の Storage。
 * Node の実験的な localStorage（新しめの Node で既定有効）が jsdom のものを隠して未定義になる環境があるため、
 * Node のバージョンに依存しないよう明示的に差し込む。
 */
class MemoryStorage implements Storage {
  private store = new Map<string, string>()

  get length() {
    return this.store.size
  }
  clear() {
    this.store.clear()
  }
  getItem(key: string) {
    return this.store.has(key) ? this.store.get(key)! : null
  }
  key(index: number) {
    return Array.from(this.store.keys())[index] ?? null
  }
  removeItem(key: string) {
    this.store.delete(key)
  }
  setItem(key: string, value: string) {
    this.store.set(key, String(value))
  }
}

vi.stubGlobal('localStorage', new MemoryStorage())
vi.stubGlobal('sessionStorage', new MemoryStorage())

// jsdom には存在しないブラウザ API の最小限のスタブ
class IntersectionObserverStub {
  static instances: IntersectionObserverStub[] = []
  callback: IntersectionObserverCallback
  observe = vi.fn()
  unobserve = vi.fn()
  disconnect = vi.fn()
  takeRecords = vi.fn(() => [])
  root = null
  rootMargin = ''
  thresholds = []

  constructor(callback: IntersectionObserverCallback) {
    this.callback = callback
    IntersectionObserverStub.instances.push(this)
  }

  /** テストから「画面に入った / 出た」を再現する */
  trigger(isIntersecting: boolean) {
    this.callback([{ isIntersecting } as IntersectionObserverEntry], this as unknown as IntersectionObserver)
  }
}

vi.stubGlobal('IntersectionObserver', IntersectionObserverStub)

// React Router v6 の「v7 へ向けた将来フラグ」の警告は、テストの出力を埋めるだけなので表示しない
const originalWarn = console.warn
console.warn = (...args: unknown[]) => {
  if (typeof args[0] === 'string' && args[0].includes('React Router Future Flag Warning')) return
  originalWarn(...args)
}

// mockReset によりモックの実装は毎テスト消えるので、各テストの前に張り直す
beforeEach(() => {
  window.scrollTo = vi.fn() as unknown as typeof window.scrollTo
  URL.createObjectURL = vi.fn(() => 'blob:mock-preview')
  URL.revokeObjectURL = vi.fn()
})

// 各テスト後に描画結果・ストレージ・スタブの状態を初期化して、テスト同士が影響し合わないようにする
afterEach(() => {
  cleanup()
  localStorage.clear()
  IntersectionObserverStub.instances = []
})
