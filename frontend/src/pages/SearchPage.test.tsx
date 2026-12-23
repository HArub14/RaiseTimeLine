import { describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { loginAs, makeFollowUser, renderWithProviders, TEST_USER } from '../test/utils'

vi.mock('../api/users')

import { apiUsers } from '../api/users'
import SearchPage from './SearchPage'

const PLACEHOLDER = 'ユーザーを検索...'

function renderPage() {
  loginAs()
  return renderWithProviders(<SearchPage />, { route: '/search', path: '/search' })
}

describe('SearchPage', () => {
  it('最初は入力欄にフォーカスがあり、案内を表示して検索は行わない', () => {
    renderPage()

    expect(screen.getByPlaceholderText(PLACEHOLDER)).toHaveFocus()
    expect(screen.getByText('ユーザー名または表示名で検索できます')).toBeInTheDocument()
    expect(apiUsers.search).not.toHaveBeenCalled()
  })

  it('入力した文字列で検索し、結果を表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.search).mockResolvedValue([
      makeFollowUser({ id: 2, username: 'hanako', displayName: '花子' }),
      makeFollowUser({ id: 3, username: 'hana_b', displayName: '花B' }),
    ])
    renderPage()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), 'han')

    expect(await screen.findByText('花子')).toBeInTheDocument()
    expect(screen.getByText('@hana_b')).toBeInTheDocument()
    expect(apiUsers.search).toHaveBeenLastCalledWith('han')
    expect(screen.queryByText('ユーザー名または表示名で検索できます')).not.toBeInTheDocument()
  })

  it('空白だけの入力では検索しない', async () => {
    const user = userEvent.setup()
    renderPage()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '   ')

    expect(apiUsers.search).not.toHaveBeenCalled()
    expect(screen.getByText('ユーザー名または表示名で検索できます')).toBeInTheDocument()
  })

  it('検索中は「検索中...」を表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.search).mockReturnValue(new Promise(() => {}))
    renderPage()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), 'x')

    expect(await screen.findByText('検索中...')).toBeInTheDocument()
  })

  it('一致するユーザーがいなければ、入力語を含む案内を表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.search).mockResolvedValue([])
    renderPage()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), 'zzz')

    expect(await screen.findByText('「zzz」に一致するユーザーが見つかりません')).toBeInTheDocument()
  })

  it('入力を消すと案内に戻る', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.search).mockResolvedValue([makeFollowUser({ displayName: '次郎' })])
    renderPage()
    const input = screen.getByPlaceholderText(PLACEHOLDER)

    await user.type(input, 'j')
    await screen.findByText('次郎')
    await user.clear(input)

    expect(screen.getByText('ユーザー名または表示名で検索できます')).toBeInTheDocument()
    expect(screen.queryByText('次郎')).not.toBeInTheDocument()
  })

  it('結果の行をクリックするとプロフィールへ遷移する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.search).mockResolvedValue([makeFollowUser({ username: 'jiro', displayName: '次郎' })])
    renderPage()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), 'j')
    await user.click(await screen.findByText('次郎'))

    expect(screen.getByTestId('location')).toHaveTextContent('/profile/jiro')
  })

  it('他のユーザーにはフォローボタンを表示し、押しても遷移しない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.search).mockResolvedValue([makeFollowUser({ username: 'jiro', isFollowing: false })])
    vi.mocked(apiUsers.follow).mockResolvedValue({ isFollowing: true, followerCount: 1 })
    renderPage()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), 'j')
    await user.click(await screen.findByRole('button', { name: 'フォローする' }))

    await waitFor(() => expect(apiUsers.follow).toHaveBeenCalledWith('jiro'))
    expect(screen.getByTestId('location')).toHaveTextContent('/search')
  })

  it('自分自身の行にはフォローボタンを表示しない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.search).mockResolvedValue([
      makeFollowUser({ id: TEST_USER.userId, username: 'taro', displayName: '太郎' }),
    ])
    renderPage()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), 't')
    await screen.findByText('太郎')

    expect(screen.queryByRole('button')).not.toBeInTheDocument()
  })
})
