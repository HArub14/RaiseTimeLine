import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { loginAs, makePost, makeProfile, page, renderWithProviders } from '../test/utils'

vi.mock('../api/users')
vi.mock('../api/likes')
vi.mock('../api/comments')
vi.mock('../api/posts')
vi.mock('../api/upload')

import { apiUsers } from '../api/users'
import { apiPosts } from '../api/posts'
import ProfilePage from './ProfilePage'

function renderProfile(username = 'hanako') {
  loginAs()
  return renderWithProviders(<ProfilePage />, { route: `/profile/${username}`, path: '/profile/:username' })
}

beforeEach(() => {
  vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile())
  vi.mocked(apiUsers.getUserPosts).mockResolvedValue(page([]))
})

describe('ProfilePage: 表示', () => {
  it('読み込み中は「読み込み中...」を表示する', () => {
    vi.mocked(apiUsers.getProfile).mockReturnValue(new Promise(() => {}))
    renderProfile()

    expect(screen.getByText('読み込み中...')).toBeInTheDocument()
  })

  it('ユーザーが存在しなければ「ユーザーが見つかりません」を表示する', async () => {
    vi.mocked(apiUsers.getProfile).mockRejectedValue(new Error('404'))
    renderProfile('ghost')

    expect(await screen.findByText('ユーザーが見つかりません')).toBeInTheDocument()
    expect(apiUsers.getProfile).toHaveBeenCalledWith('ghost')
  })

  it('表示名・@ユーザー名・自己紹介・件数を表示する', async () => {
    vi.mocked(apiUsers.getProfile).mockResolvedValue(
      makeProfile({ displayName: '花子', username: 'hanako', bio: 'よろしくお願いします', postCount: 12, followingCount: 34, followerCount: 56 }),
    )
    renderProfile()

    expect(await screen.findByText('@hanako')).toBeInTheDocument()
    expect(screen.getAllByText('花子').length).toBeGreaterThan(0)
    expect(screen.getByText('よろしくお願いします')).toBeInTheDocument()
    expect(screen.getByText('12件の投稿')).toBeInTheDocument()
    expect(screen.getByText('34')).toBeInTheDocument()
    expect(screen.getByText('56')).toBeInTheDocument()
  })

  it('自己紹介がなければ表示しない', async () => {
    vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile({ bio: null }))
    renderProfile()

    await screen.findByText('@hanako')
    expect(screen.queryByText('自己紹介です')).not.toBeInTheDocument()
  })

  it('投稿がなければ「まだ投稿がありません」を表示する', async () => {
    renderProfile()

    expect(await screen.findByText('まだ投稿がありません')).toBeInTheDocument()
  })

  it('ユーザーの投稿を表示する', async () => {
    vi.mocked(apiUsers.getUserPosts).mockResolvedValue(
      page([makePost({ id: 1, content: '花子の投稿 A' }), makePost({ id: 2, content: '花子の投稿 B' })]),
    )
    renderProfile()

    expect(await screen.findByText('花子の投稿 A')).toBeInTheDocument()
    expect(screen.getByText('花子の投稿 B')).toBeInTheDocument()
    expect(apiUsers.getUserPosts).toHaveBeenCalledWith('hanako', 0, 20)
  })

  it('続きがあれば「もっと見る」で次のページを読み込む', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.getUserPosts)
      .mockResolvedValueOnce(page([makePost({ id: 2, content: '新しい' })], 0, true))
      .mockResolvedValueOnce(page([makePost({ id: 1, content: '古い' })], 1, false))
    renderProfile()

    await user.click(await screen.findByRole('button', { name: 'もっと見る' }))

    expect(await screen.findByText('古い')).toBeInTheDocument()
    expect(apiUsers.getUserPosts).toHaveBeenLastCalledWith('hanako', 1, 20)
    expect(screen.queryByRole('button', { name: 'もっと見る' })).not.toBeInTheDocument()
  })
})

describe('ProfilePage: 自分 / 他人', () => {
  it('他人のプロフィールにはフォローボタンを表示し、編集ボタンは表示しない', async () => {
    vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile({ isMe: false, isFollowing: false }))
    renderProfile()

    expect(await screen.findByRole('button', { name: 'フォローする' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'プロフィールを編集' })).not.toBeInTheDocument()
  })

  it('フォロー中の相手には「フォロー中」を表示する', async () => {
    vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile({ isMe: false, isFollowing: true }))
    renderProfile()

    expect(await screen.findByRole('button', { name: 'フォロー中' })).toBeInTheDocument()
  })

  it('自分のプロフィールには編集ボタンを表示し、フォローボタンは表示しない', async () => {
    vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile({ id: 1, username: 'taro', isMe: true }))
    renderProfile('taro')

    expect(await screen.findByRole('button', { name: 'プロフィールを編集' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'フォローする' })).not.toBeInTheDocument()
  })

  it('編集ボタンで編集モーダルを開き、キャンセルで閉じる', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile({ id: 1, username: 'taro', displayName: '太郎', isMe: true }))
    renderProfile('taro')

    await user.click(await screen.findByRole('button', { name: 'プロフィールを編集' }))

    expect(screen.getByText('プロフィールを編集', { selector: 'span' })).toBeInTheDocument()
    expect(screen.getByLabelText(/表示名/)).toHaveValue('太郎')

    await user.click(screen.getByRole('button', { name: 'キャンセル' }))
    await waitFor(() => expect(screen.queryByLabelText(/表示名/)).not.toBeInTheDocument())
  })
})

describe('ProfilePage: 遷移', () => {
  it('「フォロー中」「フォロワー」の件数をクリックすると、対応するタブで一覧ページへ遷移する', async () => {
    const user = userEvent.setup()
    renderProfile()

    await user.click(await screen.findByRole('button', { name: /フォロー中/ }))
    expect(screen.getByTestId('location')).toHaveTextContent('/profile/hanako/follows?tab=following')
  })

  it('フォロワーをクリックすると followers タブを指定して遷移する', async () => {
    const user = userEvent.setup()
    renderProfile()

    await user.click(await screen.findByRole('button', { name: /フォロワー/ }))

    expect(screen.getByTestId('location')).toHaveTextContent('/profile/hanako/follows?tab=followers')
  })
})

describe('ProfilePage: 投稿の編集', () => {
  it('自分の投稿のメニューから編集モーダルを開き、更新すると本文が保存される', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile({ id: 1, username: 'taro', isMe: true }))
    vi.mocked(apiUsers.getUserPosts).mockResolvedValue(page([makePost({ id: 9, authorId: 1, content: '元の本文' })]))
    vi.mocked(apiPosts.updatePost).mockResolvedValue(makePost({ id: 9, content: '更新後' }))
    renderProfile('taro')

    await user.click(await screen.findByRole('button', { name: '⋯' }))
    await user.click(screen.getByRole('button', { name: '✏️ 編集' }))

    const textarea = screen.getByRole('textbox')
    expect(textarea).toHaveValue('元の本文')
    await user.clear(textarea)
    await user.type(textarea, '更新後')
    await user.click(screen.getByRole('button', { name: '更新' }))

    await waitFor(() => expect(apiPosts.updatePost).toHaveBeenCalledWith(9, '更新後'))
    await waitFor(() => expect(screen.queryByRole('button', { name: '更新' })).not.toBeInTheDocument())
  })

  it('更新後にユーザーの投稿一覧を取り直す', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile({ id: 1, username: 'taro', isMe: true }))
    vi.mocked(apiUsers.getUserPosts).mockResolvedValue(page([makePost({ id: 9, authorId: 1, content: '元の本文' })]))
    vi.mocked(apiPosts.updatePost).mockResolvedValue(makePost({ id: 9 }))
    renderProfile('taro')
    await user.click(await screen.findByRole('button', { name: '⋯' }))
    await user.click(screen.getByRole('button', { name: '✏️ 編集' }))
    const callsBefore = vi.mocked(apiUsers.getUserPosts).mock.calls.length

    await user.type(screen.getByRole('textbox'), '!')
    await user.click(screen.getByRole('button', { name: '更新' }))

    await waitFor(() => expect(vi.mocked(apiUsers.getUserPosts).mock.calls.length).toBeGreaterThan(callsBefore))
  })
})
