import { describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { loginAs, renderWithProviders } from '../test/utils'

vi.mock('../api/auth')
vi.mock('../api/posts')

import { apiAuth } from '../api/auth'
import AppLayout from './AppLayout'

function renderLayout() {
  loginAs()
  return renderWithProviders(<AppLayout />, { route: '/home' })
}

describe('AppLayout', () => {
  it('未ログインなら何も表示しない', () => {
    renderWithProviders(<AppLayout />, { route: '/home' })

    expect(screen.queryByText(/RaiseTimeLine/)).not.toBeInTheDocument()
  })

  it('サイドバーにアプリ名・ナビゲーション・ログイン中のユーザーを表示する', () => {
    renderLayout()

    expect(screen.getByText(/RaiseTimeLine/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /ホーム/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /検索/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: '投稿する' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /ログアウト/ })).toBeInTheDocument()
    expect(screen.getByText('太郎')).toBeInTheDocument()
    expect(screen.getByText('@taro')).toBeInTheDocument()
  })

  it('ユーザー欄は自分のプロフィールへのリンクになっている', () => {
    renderLayout()

    expect(screen.getByRole('link', { name: /太郎/ })).toHaveAttribute('href', '/profile/taro')
  })

  it('「ホーム」「検索」で各ページへ遷移する', async () => {
    const user = userEvent.setup()
    renderLayout()

    await user.click(screen.getByRole('button', { name: /検索/ }))
    expect(screen.getByTestId('location')).toHaveTextContent('/search')

    await user.click(screen.getByRole('button', { name: /ホーム/ }))
    expect(screen.getByTestId('location')).toHaveTextContent('/home')
  })

  it('「投稿する」で投稿モーダルを開き、✕ で閉じる', async () => {
    const user = userEvent.setup()
    renderLayout()
    expect(screen.queryByPlaceholderText('いまどうしてる？')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: '投稿する' }))
    expect(screen.getByPlaceholderText('いまどうしてる？')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: '✕' }))
    expect(screen.queryByPlaceholderText('いまどうしてる？')).not.toBeInTheDocument()
  })

  it('ログアウトすると、サーバーのトークンを失効させ、ローカルの認証情報を消して /login へ遷移する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.logout).mockResolvedValue(undefined)
    renderLayout()

    await user.click(screen.getByRole('button', { name: /ログアウト/ }))

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/login'))
    expect(apiAuth.logout).toHaveBeenCalledWith('refresh-token')
    expect(localStorage.getItem('access_token')).toBeNull()
    expect(localStorage.getItem('refresh_token')).toBeNull()
    expect(localStorage.getItem('auth_user')).toBeNull()
  })

  it('リフレッシュトークンがなくても、サーバーを呼ばずにログアウトできる', async () => {
    const user = userEvent.setup()
    renderLayout()
    localStorage.removeItem('refresh_token')

    await user.click(screen.getByRole('button', { name: /ログアウト/ }))

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/login'))
    expect(apiAuth.logout).not.toHaveBeenCalled()
    expect(localStorage.getItem('auth_user')).toBeNull()
  })

  it('サーバーへのログアウト要求が失敗しても、この端末ではログアウトして /login へ遷移する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.logout).mockRejectedValue(new Error('network'))
    renderLayout()

    await user.click(screen.getByRole('button', { name: /ログアウト/ }))

    await waitFor(() => expect(screen.getByTestId('location')).toHaveTextContent('/login'))
    expect(localStorage.getItem('auth_user')).toBeNull()
    expect(localStorage.getItem('access_token')).toBeNull()
  })

  it('ログアウト処理中は「ログアウト中...」を表示してボタンを無効にする', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.logout).mockReturnValue(new Promise(() => {}))
    renderLayout()

    await user.click(screen.getByRole('button', { name: /ログアウト/ }))

    expect(await screen.findByRole('button', { name: /ログアウト中\.\.\./ })).toBeDisabled()
  })
})
