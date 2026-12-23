import { describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { makeProfile, renderWithProviders } from '../test/utils'

vi.mock('../api/users')

import { apiUsers } from '../api/users'
import FollowButton from './FollowButton'

describe('FollowButton', () => {
  it('未フォローなら「フォローする」を表示する', () => {
    renderWithProviders(<FollowButton username="hanako" isFollowing={false} />)

    expect(screen.getByRole('button', { name: 'フォローする' })).toBeEnabled()
  })

  it('フォロー中なら「フォロー中」を表示し、ホバーで「フォロー解除」に変わる', async () => {
    const user = userEvent.setup()
    renderWithProviders(<FollowButton username="hanako" isFollowing={true} />)

    const button = screen.getByRole('button', { name: 'フォロー中' })
    await user.hover(button)
    expect(screen.getByRole('button', { name: 'フォロー解除' })).toBeInTheDocument()

    await user.unhover(button)
    expect(screen.getByRole('button', { name: 'フォロー中' })).toBeInTheDocument()
  })

  it('未フォローでクリックすると follow を呼び、プロフィールのキャッシュを更新する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.follow).mockResolvedValue({ isFollowing: true, followerCount: 6 })
    const { queryClient } = renderWithProviders(<FollowButton username="hanako" isFollowing={false} />)
    queryClient.setQueryData(['profile', 'hanako'], makeProfile({ followerCount: 5 }))

    await user.click(screen.getByRole('button', { name: 'フォローする' }))

    await waitFor(() => expect(apiUsers.follow).toHaveBeenCalledWith('hanako'))
    expect(apiUsers.unfollow).not.toHaveBeenCalled()
    await waitFor(() =>
      expect(queryClient.getQueryData(['profile', 'hanako'])).toMatchObject({ isFollowing: true, followerCount: 6 }),
    )
  })

  it('フォロー中でクリックすると unfollow を呼ぶ', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.unfollow).mockResolvedValue({ isFollowing: false, followerCount: 4 })
    renderWithProviders(<FollowButton username="hanako" isFollowing={true} />)

    await user.click(screen.getByRole('button', { name: 'フォロー中' }))

    await waitFor(() => expect(apiUsers.unfollow).toHaveBeenCalledWith('hanako'))
    expect(apiUsers.follow).not.toHaveBeenCalled()
  })

  it('リクエスト中はボタンが無効になり、二重送信できない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.follow).mockReturnValue(new Promise(() => {}))
    renderWithProviders(<FollowButton username="hanako" isFollowing={false} />)

    await user.click(screen.getByRole('button', { name: 'フォローする' }))

    await waitFor(() => expect(screen.getByRole('button')).toBeDisabled())
    await user.click(screen.getByRole('button'))
    expect(apiUsers.follow).toHaveBeenCalledTimes(1)
  })
})
