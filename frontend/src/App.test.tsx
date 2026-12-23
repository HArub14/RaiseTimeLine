import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import { QueryClientProvider } from '@tanstack/react-query'
import { createTestQueryClient, loginAs, makeProfile, page } from './test/utils'

// 実 API には接続しない
vi.mock('./api/auth')
vi.mock('./api/posts')
vi.mock('./api/users')
vi.mock('./api/likes')
vi.mock('./api/comments')

import { apiPosts } from './api/posts'
import { apiUsers } from './api/users'
import App from './App'

function renderApp(path: string) {
  // App は BrowserRouter を内包するので、jsdom の URL を直接指定する
  window.history.pushState({}, '', path)
  return render(
    <QueryClientProvider client={createTestQueryClient()}>
      <App />
    </QueryClientProvider>,
  )
}

beforeEach(() => {
  vi.mocked(apiPosts.getTimeline).mockResolvedValue(page([]))
  vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile())
  vi.mocked(apiUsers.getUserPosts).mockResolvedValue(page([]))
})

describe('App のルーティング: 未ログイン', () => {
  it('/ はログイン画面へリダイレクトする', async () => {
    renderApp('/')

    expect(await screen.findByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
    expect(window.location.pathname).toBe('/login')
  })

  it('保護されたページ（/home, /search, /profile/...）はログイン画面へリダイレクトする', async () => {
    for (const path of ['/home', '/search', '/profile/hanako']) {
      const { unmount } = renderApp(path)

      expect(await screen.findByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
      expect(window.location.pathname).toBe('/login')
      unmount()
    }
  })

  it('/register は登録画面を表示する', async () => {
    renderApp('/register')

    expect(await screen.findByRole('heading', { name: '新規登録' })).toBeInTheDocument()
  })

  it('ログイン画面と登録画面はリンクで行き来できる', async () => {
    renderApp('/login')

    screen.getByRole('link', { name: '新規登録' }).click()

    expect(await screen.findByRole('heading', { name: '新規登録' })).toBeInTheDocument()
  })
})

describe('App のルーティング: ログイン済み', () => {
  beforeEach(() => {
    loginAs()
  })

  it('/ はホームへリダイレクトする', async () => {
    renderApp('/')

    expect(await screen.findByRole('heading', { name: 'ホーム' })).toBeInTheDocument()
    expect(window.location.pathname).toBe('/home')
  })

  it('/login・/register はホームへリダイレクトする（ゲスト専用）', async () => {
    for (const path of ['/login', '/register']) {
      const { unmount } = renderApp(path)

      expect(await screen.findByRole('heading', { name: 'ホーム' })).toBeInTheDocument()
      expect(window.location.pathname).toBe('/home')
      unmount()
    }
  })

  it('/search は検索ページをレイアウト（サイドバー）付きで表示する', async () => {
    renderApp('/search')

    expect(await screen.findByPlaceholderText('ユーザーを検索...')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: '投稿する' })).toBeInTheDocument()
  })

  it('/profile/:username はそのユーザーのプロフィールを表示する', async () => {
    renderApp('/profile/hanako')

    expect(await screen.findByText('@hanako')).toBeInTheDocument()
    expect(apiUsers.getProfile).toHaveBeenCalledWith('hanako')
  })

  it('/profile/:username/follows はフォロー一覧ページを表示する', async () => {
    vi.mocked(apiUsers.getFollowing).mockResolvedValue([])
    vi.mocked(apiUsers.getFollowers).mockResolvedValue([])
    renderApp('/profile/hanako/follows')

    expect(await screen.findByText('フォロー中のユーザーはいません')).toBeInTheDocument()
  })
})
