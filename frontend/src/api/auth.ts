import axios from 'axios'

interface AuthResponse {
  accessToken: string
  refreshToken: string
  userId: number
  username: string
  displayName: string
}

interface RegisterInput {
  username: string
  displayName: string
  email: string
  password: string
}

interface LoginInput {
  email: string
  password: string
}

const base = axios.create({ baseURL: '/api' })

export const apiAuth = {
  async register(data: RegisterInput): Promise<AuthResponse> {
    const res = await base.post<AuthResponse>('/auth/register', data)
    return res.data
  },

  async login(data: LoginInput): Promise<AuthResponse> {
    const res = await base.post<AuthResponse>('/auth/login', data)
    return res.data
  },

  async refresh(refreshToken: string): Promise<AuthResponse> {
    const res = await base.post<AuthResponse>('/auth/refresh', { refreshToken })
    return res.data
  },

  async logout(refreshToken: string): Promise<void> {
    await base.post('/auth/logout', { refreshToken })
  },
}
