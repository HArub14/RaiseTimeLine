import type { ReactElement } from 'react'
import { render, type RenderResult } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { MemoryRouter, Outlet, Route, Routes, useLocation } from 'react-router-dom'
import { AuthProvider } from '../contexts/AuthContext'
import type { Post, Comment } from '../types/post'
import type { UserProfile, FollowUser } from '../types/user'

export const TEST_USER = { userId: 1, username: 'taro', displayName: '太郎' }

/** ログイン済み状態を localStorage に用意する（AuthProvider が初期値として読み込む）。 */
export function loginAs(user = TEST_USER) {
  localStorage.setItem('auth_user', JSON.stringify(user))
  localStorage.setItem('access_token', 'access-token')
  localStorage.setItem('refresh_token', 'refresh-token')
}

export function createTestQueryClient() {
  return new QueryClient({
    defaultOptions: {
      // gcTime を無限にして、監視者のいないキャッシュ（setQueryData の結果など）をテスト中に検証できるようにする
      queries: { retry: false, gcTime: Infinity },
      mutations: { retry: false },
    },
  })
}

/** 現在のパス（+ クエリ）を画面に出すだけの要素。画面遷移の検証に使う。 */
export function LocationDisplay() {
  const location = useLocation()
  return <div data-testid="location">{location.pathname + location.search}</div>
}

interface RenderOptions {
  /** 初期 URL */
  route?: string
  /** ルート定義のパス（useParams を使うコンポーネント用）。省略時は全パスで描画。 */
  path?: string
  queryClient?: QueryClient
  /** useOutletContext を使うページ用。指定すると親ルートの Outlet 経由で描画する。 */
  outletContext?: unknown
}

/**
 * QueryClient / Router / AuthProvider で包んで描画する。
 * LocationDisplay も一緒に描画するので、遷移先は getByTestId('location') で確認できる。
 */
export function renderWithProviders(
  ui: ReactElement,
  { route = '/', path = '*', queryClient = createTestQueryClient(), outletContext }: RenderOptions = {},
): RenderResult & { queryClient: QueryClient } {
  const result = render(
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <MemoryRouter initialEntries={[route]}>
          <Routes>
            {outletContext !== undefined ? (
              <Route element={<Outlet context={outletContext} />}>
                <Route path={path} element={ui} />
              </Route>
            ) : (
              <Route path={path} element={ui} />
            )}
          </Routes>
          <LocationDisplay />
        </MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  )
  return { ...result, queryClient }
}

export function makePost(overrides: Partial<Post> = {}): Post {
  return {
    id: 1,
    content: 'テスト投稿',
    createdAt: '2026-01-01T00:00:00',
    updatedAt: '2026-01-01T00:00:00',
    edited: false,
    imageUrl: null,
    authorId: 2,
    authorUsername: 'hanako',
    authorDisplayName: '花子',
    authorProfileImageUrl: null,
    commentCount: 0,
    likeCount: 0,
    likedByMe: false,
    ...overrides,
  }
}

export function makeComment(overrides: Partial<Comment> = {}): Comment {
  return {
    id: 10,
    content: 'テストコメント',
    createdAt: '2026-01-01T00:00:00',
    authorId: 2,
    authorUsername: 'hanako',
    authorDisplayName: '花子',
    authorProfileImageUrl: null,
    ...overrides,
  }
}

export function makeProfile(overrides: Partial<UserProfile> = {}): UserProfile {
  return {
    id: 2,
    username: 'hanako',
    displayName: '花子',
    bio: '自己紹介です',
    profileImageUrl: null,
    postCount: 3,
    followingCount: 4,
    followerCount: 5,
    isFollowing: false,
    isMe: false,
    ...overrides,
  }
}

export function makeFollowUser(overrides: Partial<FollowUser> = {}): FollowUser {
  return {
    id: 3,
    username: 'jiro',
    displayName: '次郎',
    profileImageUrl: null,
    isFollowing: false,
    ...overrides,
  }
}

export function page<T>(content: T[], pageNo = 0, hasNext = false) {
  return { content, page: pageNo, size: 20, hasNext }
}
