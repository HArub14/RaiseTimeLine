import { describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError } from 'axios'
import { renderWithProviders } from '../test/utils'

vi.mock('../api/auth')

import { apiAuth } from '../api/auth'
import LoginPage from './LoginPage'

const authResponse = { accessToken: 'acc', refreshToken: 'ref', userId: 1, username: 'taro', displayName: '太郎' }

function renderPage() {
  const utils = renderWithProviders(<LoginPage />)
  const email = utils.container.querySelector('input[type="email"]') as HTMLInputElement
  const password = utils.container.querySelector('input[type="password"]') as HTMLInputElement
  return { ...utils, email, password }
}

const submit = () => screen.getByRole('button', { name: /^ログイン/ })

/** サーバーが返すエラー応答（ProblemDetail）を再現した AxiosError */
function apiError(status: number, data: unknown) {
  return new AxiosError('request failed', 'ERR_BAD_REQUEST', undefined, undefined, {
    status,
    data,
    statusText: '',
    headers: {},
    config: {} as never,
  })
}

describe('LoginPage', () => {
  it('見出し・入力欄・新規登録へのリンクを表示する', () => {
    const { email, password } = renderPage()

    expect(screen.getByRole('heading', { name: 'ログイン' })).toBeInTheDocument()
    expect(email).toBeRequired()
    expect(password).toBeRequired()
    expect(screen.getByRole('link', { name: '新規登録' })).toHaveAttribute('href', '/register')
  })

  it('入力した内容でログインし、認証情報を保存する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.login).mockResolvedValue(authResponse)
    const { email, password } = renderPage()

    await user.type(email, 'taro@example.com')
    await user.type(password, 'password123')
    await user.click(submit())

    await waitFor(() => expect(apiAuth.login).toHaveBeenCalledWith({ email: 'taro@example.com', password: 'password123' }))
    await waitFor(() => expect(localStorage.getItem('access_token')).toBe('acc'))
    expect(localStorage.getItem('refresh_token')).toBe('ref')
    expect(JSON.parse(localStorage.getItem('auth_user')!)).toMatchObject({ userId: 1, username: 'taro' })
  })

  it('未入力のままでは送信されない（必須項目）', async () => {
    const user = userEvent.setup()
    renderPage()

    await user.click(submit())

    expect(apiAuth.login).not.toHaveBeenCalled()
  })

  it('サーバーのエラーメッセージ（detail）があればそれを表示し、認証情報は保存しない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.login).mockRejectedValue(
      apiError(401, { detail: 'メールアドレスまたはパスワードが正しくありません' }),
    )
    const { email, password } = renderPage()

    await user.type(email, 'taro@example.com')
    await user.type(password, 'wrong')
    await user.click(submit())

    expect(await screen.findByText('メールアドレスまたはパスワードが正しくありません')).toBeInTheDocument()
    expect(localStorage.getItem('access_token')).toBeNull()
  })

  it('detail がないエラー・通信エラーでは既定のメッセージを表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.login).mockRejectedValueOnce(apiError(500, {}))
    const { email, password } = renderPage()
    await user.type(email, 'taro@example.com')
    await user.type(password, 'x')

    await user.click(submit())
    expect(await screen.findByText('ログインに失敗しました')).toBeInTheDocument()

    vi.mocked(apiAuth.login).mockRejectedValueOnce(new Error('network down'))
    await user.click(submit())
    await waitFor(() => expect(apiAuth.login).toHaveBeenCalledTimes(2))
    expect(screen.getByText('ログインに失敗しました')).toBeInTheDocument()
  })

  it('再送信するとエラー表示をいったん消す', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.login)
      .mockRejectedValueOnce(apiError(401, { detail: '1 回目のエラー' }))
      .mockReturnValueOnce(new Promise(() => {}))
    const { email, password } = renderPage()
    await user.type(email, 'taro@example.com')
    await user.type(password, 'x')

    await user.click(submit())
    expect(await screen.findByText('1 回目のエラー')).toBeInTheDocument()

    await user.click(submit())
    await waitFor(() => expect(screen.queryByText('1 回目のエラー')).not.toBeInTheDocument())
  })

  it('通信中は「ログイン中...」を表示してボタンを無効にする', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.login).mockReturnValue(new Promise(() => {}))
    const { email, password } = renderPage()

    await user.type(email, 'taro@example.com')
    await user.type(password, 'x')
    await user.click(submit())

    expect(await screen.findByRole('button', { name: 'ログイン中...' })).toBeDisabled()
  })
})
