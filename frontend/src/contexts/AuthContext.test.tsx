import type { ReactNode } from 'react'
import { describe, expect, it, vi } from 'vitest'
import { act, render, renderHook, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider, GuestRoute, ProtectedRoute, useAuth } from './AuthContext'
import { loginAs, TEST_USER } from '../test/utils'

const authResponse = {
  accessToken: 'acc',
  refreshToken: 'ref',
  userId: 7,
  username: 'jiro',
  displayName: '次郎',
}

const wrapper = ({ children }: { children: ReactNode }) => <AuthProvider>{children}</AuthProvider>

describe('AuthProvider / useAuth', () => {
  it('保存済みの情報がなければ未ログイン状態', () => {
    const { result } = renderHook(() => useAuth(), { wrapper })

    expect(result.current.user).toBeNull()
    expect(result.current.accessToken).toBeNull()
  })

  it('localStorage にログイン情報があれば、初期状態で復元する', () => {
    loginAs()

    const { result } = renderHook(() => useAuth(), { wrapper })

    expect(result.current.user).toEqual(TEST_USER)
    expect(result.current.accessToken).toBe('access-token')
  })

  it('auth_user が壊れた JSON でも例外にならず未ログイン扱いになる', () => {
    localStorage.setItem('auth_user', '{broken')

    const { result } = renderHook(() => useAuth(), { wrapper })

    expect(result.current.user).toBeNull()
  })

  it('login: ユーザー情報とトークンを state と localStorage に保存する（トークンは user に含めない）', () => {
    const { result } = renderHook(() => useAuth(), { wrapper })

    act(() => result.current.login(authResponse))

    expect(result.current.user).toEqual({ userId: 7, username: 'jiro', displayName: '次郎' })
    expect(result.current.accessToken).toBe('acc')
    expect(localStorage.getItem('access_token')).toBe('acc')
    expect(localStorage.getItem('refresh_token')).toBe('ref')
    expect(JSON.parse(localStorage.getItem('auth_user')!)).toEqual({ userId: 7, username: 'jiro', displayName: '次郎' })
  })

  it('logout: state と localStorage のログイン情報をすべて消す', () => {
    loginAs()
    const { result } = renderHook(() => useAuth(), { wrapper })

    act(() => result.current.logout())

    expect(result.current.user).toBeNull()
    expect(result.current.accessToken).toBeNull()
    expect(localStorage.getItem('access_token')).toBeNull()
    expect(localStorage.getItem('refresh_token')).toBeNull()
    expect(localStorage.getItem('auth_user')).toBeNull()
  })

  it('AuthProvider の外で useAuth を使うと例外になる', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})

    expect(() => renderHook(() => useAuth())).toThrow('useAuth must be used within AuthProvider')
  })
})

function renderRoutes(initial: string) {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={[initial]}>
        <Routes>
          <Route path="/login" element={<GuestRoute><div>ログイン画面</div></GuestRoute>} />
          <Route path="/home" element={<div>ホーム画面</div>} />
          <Route path="/secret" element={<ProtectedRoute><div>秘密のページ</div></ProtectedRoute>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  )
}

describe('ProtectedRoute', () => {
  it('未ログインなら /login へリダイレクトする', () => {
    renderRoutes('/secret')

    expect(screen.getByText('ログイン画面')).toBeInTheDocument()
    expect(screen.queryByText('秘密のページ')).not.toBeInTheDocument()
  })

  it('ログイン済みなら子要素を表示する', () => {
    loginAs()

    renderRoutes('/secret')

    expect(screen.getByText('秘密のページ')).toBeInTheDocument()
  })
})

describe('GuestRoute', () => {
  it('未ログインなら子要素を表示する', () => {
    renderRoutes('/login')

    expect(screen.getByText('ログイン画面')).toBeInTheDocument()
  })

  it('ログイン済みなら /home へリダイレクトする', () => {
    loginAs()

    renderRoutes('/login')

    expect(screen.getByText('ホーム画面')).toBeInTheDocument()
    expect(screen.queryByText('ログイン画面')).not.toBeInTheDocument()
  })
})
