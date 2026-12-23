import { beforeEach, describe, expect, it, vi } from 'vitest'

// auth.ts はモジュール読み込み時に axios.create() で専用クライアントを作るので、その post をモックする
const { post } = vi.hoisted(() => ({ post: vi.fn() }))
vi.mock('axios', () => ({
  default: { create: vi.fn(() => ({ post })) },
}))

import { apiAuth } from './auth'

const authResponse = {
  accessToken: 'acc',
  refreshToken: 'ref',
  userId: 1,
  username: 'taro',
  displayName: '太郎',
}

describe('apiAuth', () => {
  beforeEach(() => {
    post.mockResolvedValue({ data: authResponse })
  })

  it('register: /auth/register に入力をそのまま POST し、レスポンスの data を返す', async () => {
    const input = { username: 'taro', displayName: '太郎', email: 'taro@example.com', password: 'password123' }

    const res = await apiAuth.register(input)

    expect(post).toHaveBeenCalledWith('/auth/register', input)
    expect(res).toEqual(authResponse)
  })

  it('login: /auth/login にメールとパスワードを POST する', async () => {
    const res = await apiAuth.login({ email: 'taro@example.com', password: 'password123' })

    expect(post).toHaveBeenCalledWith('/auth/login', { email: 'taro@example.com', password: 'password123' })
    expect(res.accessToken).toBe('acc')
  })

  it('refresh: リフレッシュトークンをオブジェクトで包んで POST する', async () => {
    await apiAuth.refresh('old-refresh')

    expect(post).toHaveBeenCalledWith('/auth/refresh', { refreshToken: 'old-refresh' })
  })

  it('logout: /auth/logout にリフレッシュトークンを POST し、何も返さない', async () => {
    post.mockResolvedValue({ data: undefined })

    const res = await apiAuth.logout('ref')

    expect(post).toHaveBeenCalledWith('/auth/logout', { refreshToken: 'ref' })
    expect(res).toBeUndefined()
  })

  it('サーバーエラーはそのまま呼び出し元に伝わる', async () => {
    post.mockRejectedValue(new Error('401'))

    await expect(apiAuth.login({ email: 'a@example.com', password: 'x' })).rejects.toThrow('401')
  })
})
