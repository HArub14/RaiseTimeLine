import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { makeComment, makePost, page, renderWithProviders } from '../test/utils'

vi.mock('../api/posts')
vi.mock('../api/likes')
vi.mock('../api/comments')

import { apiPosts } from '../api/posts'
import { apiLikes } from '../api/likes'
import { apiComments } from '../api/comments'
import PostCard from './PostCard'

const CURRENT_USER_ID = 1

function renderCard(post = makePost(), onEdit = vi.fn()) {
  const utils = renderWithProviders(<PostCard post={post} currentUserId={CURRENT_USER_ID} onEdit={onEdit} />)
  return { ...utils, onEdit }
}

beforeEach(() => {
  vi.mocked(apiComments.getComments).mockResolvedValue(page([]))
})

describe('PostCard: 表示', () => {
  it('本文・表示名・@ユーザー名を表示する', () => {
    renderCard(makePost({ content: 'こんにちは世界', authorDisplayName: '花子', authorUsername: 'hanako' }))

    expect(screen.getByText('こんにちは世界')).toBeInTheDocument()
    expect(screen.getByText('花子')).toBeInTheDocument()
    expect(screen.getByText('@hanako')).toBeInTheDocument()
  })

  it('編集済みの投稿にだけ「編集済み」を表示する', () => {
    const { unmount } = renderCard(makePost({ edited: true }))
    expect(screen.getByText('編集済み')).toBeInTheDocument()
    unmount()

    renderCard(makePost({ edited: false }))
    expect(screen.queryByText('編集済み')).not.toBeInTheDocument()
  })

  it('画像があれば表示し、クリックで別タブに開く。なければ表示しない', async () => {
    const user = userEvent.setup()
    const open = vi.spyOn(window, 'open').mockReturnValue(null)
    const { unmount } = renderCard(makePost({ imageUrl: 'https://example.com/p.png' }))

    const img = screen.getByRole('img', { name: '投稿画像' })
    expect(img).toHaveAttribute('src', 'https://example.com/p.png')
    await user.click(img)
    expect(open).toHaveBeenCalledWith('https://example.com/p.png', '_blank')
    unmount()

    renderCard(makePost({ imageUrl: null }))
    expect(screen.queryByRole('img', { name: '投稿画像' })).not.toBeInTheDocument()
  })

  it('改行を含む本文は、改行を保ったまま表示する（white-space: pre-wrap）', () => {
    renderCard(makePost({ content: '1行目\n2行目' }))

    const body = screen.getByText(/1行目/)
    expect(body.textContent).toBe('1行目\n2行目')
    expect(body).toHaveStyle({ whiteSpace: 'pre-wrap' })
  })

  it('いいね数・コメント数が 0 のときは数字を出さず、1 以上なら出す', () => {
    const { unmount } = renderCard(makePost({ likeCount: 0, commentCount: 0 }))
    expect(screen.getByRole('button', { name: '🤍' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: '💬' })).toBeInTheDocument()
    unmount()

    renderCard(makePost({ likeCount: 12, commentCount: 3, likedByMe: true }))
    expect(screen.getByRole('button', { name: '❤️ 12' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: '💬 3' })).toBeInTheDocument()
  })

  it('投稿者名・アバターをクリックするとプロフィールへ遷移する', async () => {
    const user = userEvent.setup()
    renderCard(makePost({ authorUsername: 'hanako', authorDisplayName: '花子' }))

    await user.click(screen.getByText('花子', { selector: 'span' }))

    expect(screen.getByTestId('location')).toHaveTextContent('/profile/hanako')
  })
})

describe('PostCard: 投稿日時の表示', () => {
  beforeEach(() => {
    // Date だけを固定する（userEvent / waitFor のタイマーには影響させない）
    vi.useFakeTimers({ toFake: ['Date'] })
    vi.setSystemTime(new Date('2026-01-10T12:00:00Z'))
  })

  afterEach(() => {
    vi.useRealTimers()
  })

  it.each([
    ['2026-01-10T11:59:30', 'たった今'],
    ['2026-01-10T11:55:00', '5分前'],
    ['2026-01-10T09:00:00', '3時間前'],
    ['2026-01-01T12:00:00', '1月1日'],
  ])('%s は「%s」と表示する', (createdAt, expected) => {
    renderCard(makePost({ createdAt }))

    expect(screen.getByText(expected)).toBeInTheDocument()
  })

  it('タイムゾーン指定（Z）付きの日時もそのまま解釈する', () => {
    renderCard(makePost({ createdAt: '2026-01-10T11:50:00Z' }))

    expect(screen.getByText('10分前')).toBeInTheDocument()
  })
})

describe('PostCard: 自分の投稿のメニュー', () => {
  it('他人の投稿にはメニューを出さない', () => {
    renderCard(makePost({ authorId: 2 }))

    expect(screen.queryByRole('button', { name: '⋯' })).not.toBeInTheDocument()
  })

  it('自分の投稿ではメニューを開閉できる', async () => {
    const user = userEvent.setup()
    renderCard(makePost({ authorId: CURRENT_USER_ID }))

    expect(screen.queryByRole('button', { name: /編集/ })).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: '⋯' }))
    expect(screen.getByRole('button', { name: /編集/ })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /削除/ })).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: '⋯' }))
    expect(screen.queryByRole('button', { name: /編集/ })).not.toBeInTheDocument()
  })

  it('メニュー外をクリックすると閉じる', async () => {
    const user = userEvent.setup()
    renderCard(makePost({ authorId: CURRENT_USER_ID }))
    await user.click(screen.getByRole('button', { name: '⋯' }))

    await user.click(document.body)

    expect(screen.queryByRole('button', { name: /編集/ })).not.toBeInTheDocument()
  })

  it('「編集」を押すと投稿を渡して onEdit を呼び、メニューを閉じる', async () => {
    const user = userEvent.setup()
    const post = makePost({ authorId: CURRENT_USER_ID })
    const { onEdit } = renderCard(post)

    await user.click(screen.getByRole('button', { name: '⋯' }))
    await user.click(screen.getByRole('button', { name: /編集/ }))

    expect(onEdit).toHaveBeenCalledWith(post)
    expect(screen.queryByRole('button', { name: /削除/ })).not.toBeInTheDocument()
  })

  it('「削除」を確認ダイアログで承諾すると削除 API を呼ぶ', async () => {
    const user = userEvent.setup()
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    vi.mocked(apiPosts.deletePost).mockResolvedValue(undefined)
    renderCard(makePost({ id: 77, authorId: CURRENT_USER_ID }))

    await user.click(screen.getByRole('button', { name: '⋯' }))
    await user.click(screen.getByRole('button', { name: /削除/ }))

    expect(confirm).toHaveBeenCalledWith('この投稿を削除しますか？')
    await waitFor(() => expect(apiPosts.deletePost).toHaveBeenCalledWith(77))
  })

  it('確認ダイアログでキャンセルすると削除しない', async () => {
    const user = userEvent.setup()
    vi.spyOn(window, 'confirm').mockReturnValue(false)
    renderCard(makePost({ authorId: CURRENT_USER_ID }))

    await user.click(screen.getByRole('button', { name: '⋯' }))
    await user.click(screen.getByRole('button', { name: /削除/ }))

    expect(apiPosts.deletePost).not.toHaveBeenCalled()
  })
})

describe('PostCard: いいね', () => {
  it('押すと即座に表示を更新し（楽観的更新）、サーバーの値で確定する', async () => {
    const user = userEvent.setup()
    vi.mocked(apiLikes.like).mockResolvedValue({ likeCount: 5, likedByMe: true })
    renderCard(makePost({ id: 9, likeCount: 2, likedByMe: false }))

    await user.click(screen.getByRole('button', { name: '🤍 2' }))

    expect(apiLikes.like).toHaveBeenCalledWith(9)
    // サーバーが 5 を返したので、楽観値(3)ではなくサーバーの値になる
    expect(await screen.findByRole('button', { name: '❤️ 5' })).toBeInTheDocument()
  })

  it('いいね済みを押すと取り消す', async () => {
    const user = userEvent.setup()
    vi.mocked(apiLikes.unlike).mockResolvedValue({ likeCount: 1, likedByMe: false })
    renderCard(makePost({ id: 9, likeCount: 2, likedByMe: true }))

    await user.click(screen.getByRole('button', { name: '❤️ 2' }))

    expect(apiLikes.unlike).toHaveBeenCalledWith(9)
    expect(await screen.findByRole('button', { name: '🤍 1' })).toBeInTheDocument()
  })

  it('通信に失敗したら表示を元に戻す', async () => {
    const user = userEvent.setup()
    vi.mocked(apiLikes.like).mockRejectedValue(new Error('network'))
    renderCard(makePost({ likeCount: 2, likedByMe: false }))

    await user.click(screen.getByRole('button', { name: '🤍 2' }))

    expect(await screen.findByRole('button', { name: '🤍 2' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /❤️/ })).not.toBeInTheDocument()
  })

  it('通信中は押した直後に楽観値が表示される', async () => {
    const user = userEvent.setup()
    vi.mocked(apiLikes.like).mockReturnValue(new Promise(() => {}))
    renderCard(makePost({ likeCount: 0, likedByMe: false }))

    await user.click(screen.getByRole('button', { name: '🤍' }))

    expect(screen.getByRole('button', { name: '❤️ 1' })).toBeInTheDocument()
  })
})

describe('PostCard: コメント', () => {
  it('コメントボタンでコメント欄を開閉する', async () => {
    const user = userEvent.setup()
    renderCard()

    expect(screen.queryByPlaceholderText('コメントを入力…')).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: '💬' }))
    expect(await screen.findByPlaceholderText('コメントを入力…')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: '💬' }))
    expect(screen.queryByPlaceholderText('コメントを入力…')).not.toBeInTheDocument()
  })

  it('コメントを投稿するとコメント数が増え、削除すると減る', async () => {
    const user = userEvent.setup()
    vi.spyOn(window, 'confirm').mockReturnValue(true)
    const created = makeComment({ id: 55, authorId: CURRENT_USER_ID, authorUsername: 'taro', content: '新しいコメント' })
    vi.mocked(apiComments.createComment).mockResolvedValue(created)
    vi.mocked(apiComments.deleteComment).mockResolvedValue(undefined)
    vi.mocked(apiComments.getComments)
      .mockResolvedValueOnce(page([]))          // 開いた直後
      .mockResolvedValue(page([created]))        // 投稿後・削除前
    renderCard(makePost({ id: 3, commentCount: 0 }))

    await user.click(screen.getByRole('button', { name: '💬' }))
    await user.type(await screen.findByPlaceholderText('コメントを入力…'), '新しいコメント')
    await user.click(screen.getByRole('button', { name: '返信' }))

    expect(await screen.findByRole('button', { name: '💬 1' })).toBeInTheDocument()
    expect(apiComments.createComment).toHaveBeenCalledWith(3, '新しいコメント')

    vi.mocked(apiComments.getComments).mockResolvedValue(page([]))
    await user.click(await screen.findByRole('button', { name: '削除' }))

    expect(await screen.findByRole('button', { name: '💬' })).toBeInTheDocument()
    expect(apiComments.deleteComment).toHaveBeenCalledWith(3, 55)
  })
})
