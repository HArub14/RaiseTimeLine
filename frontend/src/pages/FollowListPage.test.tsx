import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { loginAs, makeFollowUser, renderWithProviders, TEST_USER } from '../test/utils'

vi.mock('../api/users')

import { apiUsers } from '../api/users'
import FollowListPage from './FollowListPage'

function renderPage(search = '') {
  loginAs()
  return renderWithProviders(<FollowListPage />, {
    route: `/profile/taro/follows${search}`,
    path: '/profile/:username/follows',
  })
}

beforeEach(() => {
  vi.mocked(apiUsers.getFollowing).mockResolvedValue([
    makeFollowUser({ id: 10, username: 'following_a', displayName: 'フォロー先A' }),
  ])
  vi.mocked(apiUsers.getFollowers).mockResolvedValue([
    makeFollowUser({ id: 20, username: 'follower_b', displayName: 'フォロワーB' }),
  ])
})

describe('FollowListPage', () => {
  it('ヘッダーに対象の @ユーザー名を表示し、既定では「フォロー中」の一覧を表示する', async () => {
    renderPage()

    expect(screen.getByText('@taro')).toBeInTheDocument()
    expect(await screen.findByText('フォロー先A')).toBeInTheDocument()
    expect(screen.queryByText('フォロワーB')).not.toBeInTheDocument()
    expect(apiUsers.getFollowing).toHaveBeenCalledWith('taro')
  })

  it('?tab=followers ならフォロワーの一覧から開く', async () => {
    renderPage('?tab=followers')

    expect(await screen.findByText('フォロワーB')).toBeInTheDocument()
    expect(screen.queryByText('フォロー先A')).not.toBeInTheDocument()
  })

  it('不明な tab の値は「フォロー中」として扱う', async () => {
    renderPage('?tab=unknown')

    expect(await screen.findByText('フォロー先A')).toBeInTheDocument()
  })

  it('タブを切り替えると表示する一覧が変わる', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('フォロー先A')

    await user.click(screen.getByRole('button', { name: 'フォロワー' }))
    expect(await screen.findByText('フォロワーB')).toBeInTheDocument()
    expect(screen.queryByText('フォロー先A')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'フォロー中' }))
    expect(await screen.findByText('フォロー先A')).toBeInTheDocument()
  })

  it('一覧が空なら、タブに応じた案内を表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.getFollowing).mockResolvedValue([])
    vi.mocked(apiUsers.getFollowers).mockResolvedValue([])
    renderPage()

    expect(await screen.findByText('フォロー中のユーザーはいません')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'フォロワー' }))
    expect(await screen.findByText('フォロワーはいません')).toBeInTheDocument()
  })

  it('取得中は「読み込み中...」を表示する', () => {
    vi.mocked(apiUsers.getFollowing).mockReturnValue(new Promise(() => {}))
    renderPage()

    expect(screen.getByText('読み込み中...')).toBeInTheDocument()
  })

  it('他のユーザーにはフォローボタンを表示し、現在のフォロー状態を反映する', async () => {
    vi.mocked(apiUsers.getFollowing).mockResolvedValue([
      makeFollowUser({ id: 10, username: 'a', isFollowing: true }),
      makeFollowUser({ id: 11, username: 'b', isFollowing: false }),
    ])
    renderPage()

    // 「フォロー中」はタブと行のボタンの 2 つ（タブ + フォロー済みの行）
    expect(await screen.findByRole('button', { name: 'フォローする' })).toBeInTheDocument()
    expect(screen.getAllByRole('button', { name: 'フォロー中' })).toHaveLength(2)
  })

  it('自分自身の行にはフォローボタンを表示しない', async () => {
    vi.mocked(apiUsers.getFollowing).mockResolvedValue([
      makeFollowUser({ id: TEST_USER.userId, username: 'taro', displayName: '太郎' }),
    ])
    renderPage()

    await screen.findByText('太郎')
    expect(screen.queryByRole('button', { name: 'フォローする' })).not.toBeInTheDocument()
    // 残る「フォロー中」ボタンはタブだけ
    expect(screen.getAllByRole('button', { name: 'フォロー中' })).toHaveLength(1)
  })

  it('行をクリックするとそのユーザーのプロフィールへ遷移する', async () => {
    const user = userEvent.setup()
    renderPage()

    await user.click(await screen.findByText('フォロー先A'))

    expect(screen.getByTestId('location')).toHaveTextContent('/profile/following_a')
  })

  it('フォローボタンのクリックでは、行のクリック（プロフィール遷移）が発火しない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.follow).mockResolvedValue({ isFollowing: true, followerCount: 1 })
    renderPage()

    await user.click(await screen.findByRole('button', { name: 'フォローする' }))

    expect(apiUsers.follow).toHaveBeenCalledWith('following_a')
    expect(screen.getByTestId('location')).toHaveTextContent('/profile/taro/follows')
  })

  it('戻るボタンで対象ユーザーのプロフィールへ遷移する', async () => {
    const user = userEvent.setup()
    renderPage()

    await user.click(screen.getByRole('button', { name: '←' }))

    expect(screen.getByTestId('location')).toHaveTextContent('/profile/taro')
  })
})
