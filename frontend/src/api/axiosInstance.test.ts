import { AxiosError, type AxiosAdapter, type InternalAxiosRequestConfig } from 'axios'
import { beforeEach, describe, expect, it, vi } from 'vitest'

const { refresh } = vi.hoisted(() => ({ refresh: vi.fn() }))
vi.mock('./auth', () => ({ apiAuth: { refresh } }))

type Axios = typeof import('./axiosInstance')['axiosInstance']

/** 呼び出し履歴を記録し、リクエストごとに応答を決められるアダプター。 */
function makeAdapter(respond: (config: InternalAxiosRequestConfig) => { status: number; data?: unknown }) {
  // 再送時に config のヘッダーが書き換わるため、呼び出し時点の値を保存する
  const calls: Array<{ url?: string; authorization?: unknown }> = []
  const adapter: AxiosAdapter = async (config) => {
    calls.push({ url: config.url, authorization: config.headers.Authorization })
    const { status, data } = respond(config)
    const response = { data, status, statusText: '', headers: {}, config }
    if (status >= 400) {
      throw new AxiosError(`status ${status}`, 'ERR_BAD_REQUEST', config, null, response)
    }
    return response
  }
  return { adapter, calls }
}

let axiosInstance: Axios
let hrefAssigned: string | undefined

beforeEach(async () => {
  // isRefreshing / pendingQueue はモジュール内の状態なので、テストごとに読み込み直して分離する
  vi.resetModules()
  ;({ axiosInstance } = await import('./axiosInstance'))

  hrefAssigned = undefined
  vi.stubGlobal('location', {
    set href(value: string) {
      hrefAssigned = value
    },
    get href() {
      return hrefAssigned ?? 'http://localhost/'
    },
  })
})

describe('axiosInstance: リクエスト', () => {
  it('baseURL は /api', () => {
    expect(axiosInstance.defaults.baseURL).toBe('/api')
  })

  it('access_token があれば Authorization: Bearer を付ける', async () => {
    localStorage.setItem('access_token', 'my-token')
    const { adapter, calls } = makeAdapter(() => ({ status: 200, data: {} }))
    axiosInstance.defaults.adapter = adapter

    await axiosInstance.get('/posts')

    expect(calls[0].authorization).toBe('Bearer my-token')
  })

  it('access_token がなければ Authorization を付けない', async () => {
    const { adapter, calls } = makeAdapter(() => ({ status: 200, data: {} }))
    axiosInstance.defaults.adapter = adapter

    await axiosInstance.get('/posts')

    expect(calls[0].authorization).toBeUndefined()
  })
})

describe('axiosInstance: 401 のトークン更新', () => {
  it('401 以外のエラーは更新せずそのまま拒否する', async () => {
    const { adapter, calls } = makeAdapter(() => ({ status: 500 }))
    axiosInstance.defaults.adapter = adapter

    await expect(axiosInstance.get('/posts')).rejects.toMatchObject({ response: { status: 500 } })

    expect(refresh).not.toHaveBeenCalled()
    expect(calls).toHaveLength(1)
  })

  it('401 ならリフレッシュトークンで更新し、新しいトークンで元のリクエストを 1 回だけ再送する', async () => {
    localStorage.setItem('access_token', 'expired')
    localStorage.setItem('refresh_token', 'old-refresh')
    refresh.mockResolvedValue({ accessToken: 'new-access', refreshToken: 'new-refresh' })
    const { adapter, calls } = makeAdapter((config) =>
      config.headers.Authorization === 'Bearer new-access' ? { status: 200, data: { ok: true } } : { status: 401 },
    )
    axiosInstance.defaults.adapter = adapter

    const res = await axiosInstance.get('/posts')

    expect(res.data).toEqual({ ok: true })
    expect(refresh).toHaveBeenCalledWith('old-refresh')
    expect(calls).toHaveLength(2)
    expect(calls[1].authorization).toBe('Bearer new-access')
    expect(localStorage.getItem('access_token')).toBe('new-access')
    expect(localStorage.getItem('refresh_token')).toBe('new-refresh')
    expect(hrefAssigned).toBeUndefined()
  })

  it('同時に複数の 401 が起きても、リフレッシュは 1 回だけで全リクエストが再送される', async () => {
    localStorage.setItem('refresh_token', 'old-refresh')
    let resolveRefresh: (v: unknown) => void = () => {}
    refresh.mockReturnValue(new Promise((resolve) => (resolveRefresh = resolve)))
    const { adapter, calls } = makeAdapter((config) =>
      config.headers.Authorization === 'Bearer new-access' ? { status: 200, data: { url: config.url } } : { status: 401 },
    )
    axiosInstance.defaults.adapter = adapter

    const requests = Promise.all([axiosInstance.get('/a'), axiosInstance.get('/b'), axiosInstance.get('/c')])
    await vi.waitFor(() => expect(refresh).toHaveBeenCalledTimes(1))
    resolveRefresh({ accessToken: 'new-access', refreshToken: 'new-refresh' })
    const results = await requests

    expect(results.map((r) => r.data.url)).toEqual(['/a', '/b', '/c'])
    expect(refresh).toHaveBeenCalledTimes(1)
    expect(calls.filter((c) => c.authorization === 'Bearer new-access')).toHaveLength(3)
  })

  it('リフレッシュトークンがなければ、ログイン情報を消して /login へ遷移する', async () => {
    localStorage.setItem('access_token', 'expired')
    localStorage.setItem('auth_user', '{"userId":1}')
    const { adapter } = makeAdapter(() => ({ status: 401 }))
    axiosInstance.defaults.adapter = adapter

    await expect(axiosInstance.get('/posts')).rejects.toMatchObject({ response: { status: 401 } })

    expect(refresh).not.toHaveBeenCalled()
    expect(localStorage.getItem('access_token')).toBeNull()
    expect(localStorage.getItem('auth_user')).toBeNull()
    expect(hrefAssigned).toBe('/login')
  })

  it('リフレッシュ自体が失敗したら、ログイン情報を消して /login へ遷移し、エラーを返す', async () => {
    localStorage.setItem('access_token', 'expired')
    localStorage.setItem('refresh_token', 'bad-refresh')
    localStorage.setItem('auth_user', '{"userId":1}')
    refresh.mockRejectedValue(new Error('refresh failed'))
    const { adapter } = makeAdapter(() => ({ status: 401 }))
    axiosInstance.defaults.adapter = adapter

    await expect(axiosInstance.get('/posts')).rejects.toThrow('refresh failed')

    expect(localStorage.getItem('access_token')).toBeNull()
    expect(localStorage.getItem('refresh_token')).toBeNull()
    expect(localStorage.getItem('auth_user')).toBeNull()
    expect(hrefAssigned).toBe('/login')
  })

  it('更新後の再送でも 401 なら、無限ループせずに拒否する（_retry）', async () => {
    localStorage.setItem('refresh_token', 'old-refresh')
    refresh.mockResolvedValue({ accessToken: 'new-access', refreshToken: 'new-refresh' })
    const { adapter, calls } = makeAdapter(() => ({ status: 401 }))
    axiosInstance.defaults.adapter = adapter

    await expect(axiosInstance.get('/posts')).rejects.toMatchObject({ response: { status: 401 } })

    expect(refresh).toHaveBeenCalledTimes(1)
    expect(calls).toHaveLength(2)
  })
})
