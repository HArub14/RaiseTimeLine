import { describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AxiosError } from 'axios'
import { renderWithProviders } from '../test/utils'

vi.mock('../api/auth')

import { apiAuth } from '../api/auth'
import RegisterPage from './RegisterPage'

const authResponse = { accessToken: 'acc', refreshToken: 'ref', userId: 1, username: 'taro_1', displayName: '太郎' }

function renderPage() {
  const utils = renderWithProviders(<RegisterPage />)
  const q = (selector: string) => utils.container.querySelector(selector) as HTMLInputElement
  return {
    ...utils,
    username: q('input[placeholder="英数字・アンダースコアのみ"]'),
    // 表示名: type=text の 2 つ目
    displayName: utils.container.querySelectorAll('input[type="text"]')[1] as HTMLInputElement,
    email: q('input[type="email"]'),
    password: q('input[type="password"]'),
  }
}

const submit = () => screen.getByRole('button', { name: /^アカウントを作成|登録中/ })

function apiError(status: number, data: unknown) {
  return new AxiosError('request failed', 'ERR_BAD_REQUEST', undefined, undefined, {
    status,
    data,
    statusText: '',
    headers: {},
    config: {} as never,
  })
}

async function fillValid(f: ReturnType<typeof renderPage>, user: ReturnType<typeof userEvent.setup>) {
  await user.type(f.username, 'taro_1')
  await user.type(f.displayName, '太郎')
  await user.type(f.email, 'taro@example.com')
  await user.type(f.password, 'password123')
}

describe('RegisterPage', () => {
  it('見出し・4 つの入力欄・ログインへのリンクを表示する', () => {
    const f = renderPage()

    expect(screen.getByRole('heading', { name: '新規登録' })).toBeInTheDocument()
    for (const input of [f.username, f.displayName, f.email, f.password]) {
      expect(input).toBeRequired()
    }
    expect(screen.getByRole('link', { name: 'ログイン' })).toHaveAttribute('href', '/login')
  })

  it('入力内容で登録し、認証情報を保存する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.register).mockResolvedValue(authResponse)
    const f = renderPage()

    await fillValid(f, user)
    await user.click(submit())

    await waitFor(() =>
      expect(apiAuth.register).toHaveBeenCalledWith({
        username: 'taro_1',
        displayName: '太郎',
        email: 'taro@example.com',
        password: 'password123',
      }),
    )
    await waitFor(() => expect(localStorage.getItem('access_token')).toBe('acc'))
  })

  it('400 のバリデーションエラーは、項目ごとに該当の入力欄の下へ表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.register).mockRejectedValue(
      apiError(400, {
        errors: {
          username: '英数字・アンダースコアのみ使用できます',
          password: 'size must be between 8 and 128',
        },
      }),
    )
    const f = renderPage()

    await fillValid(f, user)
    await user.click(submit())

    expect(await screen.findByText('英数字・アンダースコアのみ使用できます')).toBeInTheDocument()
    expect(screen.getByText('size must be between 8 and 128')).toBeInTheDocument()
    expect(localStorage.getItem('access_token')).toBeNull()
  })

  it('409（重複）はサーバーのメッセージを全体エラーとして表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.register).mockRejectedValue(apiError(409, { detail: 'このユーザーネームは既に使われています' }))
    const f = renderPage()

    await fillValid(f, user)
    await user.click(submit())

    expect(await screen.findByText('このユーザーネームは既に使われています')).toBeInTheDocument()
  })

  it('409 で detail がなければ既定のメッセージを表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.register).mockRejectedValue(apiError(409, {}))
    const f = renderPage()

    await fillValid(f, user)
    await user.click(submit())

    expect(await screen.findByText('入力内容が既に使用されています')).toBeInTheDocument()
  })

  it('その他のエラー・通信エラーは「登録に失敗しました」を表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.register).mockRejectedValueOnce(apiError(500, {}))
    const f = renderPage()
    await fillValid(f, user)

    await user.click(submit())
    expect(await screen.findByText('登録に失敗しました')).toBeInTheDocument()

    vi.mocked(apiAuth.register).mockRejectedValueOnce(new Error('network down'))
    await user.click(submit())
    await waitFor(() => expect(apiAuth.register).toHaveBeenCalledTimes(2))
    expect(screen.getByText('登録に失敗しました')).toBeInTheDocument()
  })

  it('再送信すると前回のエラー表示を消す', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.register)
      .mockRejectedValueOnce(apiError(400, { errors: { email: '前回のメールエラー' } }))
      .mockReturnValueOnce(new Promise(() => {}))
    const f = renderPage()
    await fillValid(f, user)

    await user.click(submit())
    expect(await screen.findByText('前回のメールエラー')).toBeInTheDocument()

    await user.click(submit())
    await waitFor(() => expect(screen.queryByText('前回のメールエラー')).not.toBeInTheDocument())
  })

  it('通信中は「登録中...」を表示してボタンを無効にする', async () => {
    const user = userEvent.setup()
    vi.mocked(apiAuth.register).mockReturnValue(new Promise(() => {}))
    const f = renderPage()

    await fillValid(f, user)
    await user.click(submit())

    expect(await screen.findByRole('button', { name: '登録中...' })).toBeDisabled()
  })
})
