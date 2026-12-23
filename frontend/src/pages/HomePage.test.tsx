import { beforeEach, describe, expect, it, vi } from 'vitest'
import { act, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { loginAs, makePost, page, renderWithProviders, TEST_USER } from '../test/utils'

vi.mock('../api/posts')
vi.mock('../api/likes')
vi.mock('../api/comments')

import { apiPosts } from '../api/posts'
import HomePage from './HomePage'

interface ObserverStub {
  trigger: (isIntersecting: boolean) => void
}
const observers = () => (globalThis.IntersectionObserver as unknown as { instances: ObserverStub[] }).instances

/**
 * getTimeline は「タイムライン本体（size=20）」と「最新 ID の確認（size=1）」の両方から呼ばれるので、
 * size で出し分ける。
 */
function mockTimeline(pages: ReturnType<typeof page<ReturnType<typeof makePost>>>[], latestId: number | null = null) {
  let i = 0
  vi.mocked(apiPosts.getTimeline).mockImplementation(async (_page, size) => {
    if (size === 1) return page(latestId === null ? [] : [makePost({ id: latestId })])
    return pages[Math.min(i++, pages.length - 1)]
  })
}

function renderHome(openCreate = vi.fn()) {
  loginAs()
  const utils = renderWithProviders(<HomePage />, { outletContext: { openCreate } })
  return { ...utils, openCreate }
}

beforeEach(() => {
  mockTimeline([page([])])
})

describe('HomePage: タイムライン', () => {
  it('取得した投稿を表示する', async () => {
    mockTimeline([page([makePost({ id: 1, content: '1 件目' }), makePost({ id: 2, content: '2 件目' })])])
    renderHome()

    expect(await screen.findByText('1 件目')).toBeInTheDocument()
    expect(screen.getByText('2 件目')).toBeInTheDocument()
    expect(apiPosts.getTimeline).toHaveBeenCalledWith(0, 20)
  })

  it('投稿が 0 件なら案内を表示する', async () => {
    renderHome()

    expect(await screen.findByText('投稿がありません')).toBeInTheDocument()
    expect(screen.getByText('最初の投稿をしてみましょう！')).toBeInTheDocument()
  })

  it('取得中は案内を表示しない', () => {
    vi.mocked(apiPosts.getTimeline).mockReturnValue(new Promise(() => {}))
    renderHome()

    expect(screen.queryByText('投稿がありません')).not.toBeInTheDocument()
  })

  it('未ログインなら何も描画しない', () => {
    renderWithProviders(<HomePage />, { outletContext: { openCreate: vi.fn() } })

    expect(screen.queryByRole('heading', { name: 'ホーム' })).not.toBeInTheDocument()
    expect(apiPosts.getTimeline).toHaveBeenCalled() // フックは動くが、画面は何も出さない
  })

  it('入力欄風の「いまどうしてる？」をクリックすると投稿モーダルを開く（openCreate）', async () => {
    const user = userEvent.setup()
    const { openCreate } = renderHome()

    await user.click(screen.getByText('いまどうしてる？'))

    expect(openCreate).toHaveBeenCalledTimes(1)
  })

  it('「フォロー中」タブに切り替えると、全体タブの内容は隠れ、「全体」で戻る', async () => {
    const user = userEvent.setup()
    mockTimeline([page([makePost({ content: '全体の投稿' })])])
    renderHome()
    await screen.findByText('全体の投稿')

    await user.click(screen.getByRole('button', { name: 'フォロー中' }))
    expect(screen.queryByText('全体の投稿')).not.toBeInTheDocument()
    expect(screen.queryByText('いまどうしてる？')).not.toBeInTheDocument()
    expect(screen.getByText('フォロー中ユーザーがいません')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: '全体' }))
    expect(await screen.findByText('全体の投稿')).toBeInTheDocument()
  })
})

describe('HomePage: 無限スクロール', () => {
  it('続きがあるとき、末尾が画面に入ったら次のページを読み込む', async () => {
    mockTimeline([
      page([makePost({ id: 2, content: '新しい投稿' })], 0, true),
      page([makePost({ id: 1, content: '古い投稿' })], 1, false),
    ])
    renderHome()
    await screen.findByText('新しい投稿')

    await waitFor(() => expect(observers().length).toBeGreaterThan(0))
    act(() => observers()[observers().length - 1].trigger(true))

    expect(await screen.findByText('古い投稿')).toBeInTheDocument()
    expect(apiPosts.getTimeline).toHaveBeenCalledWith(1, 20)
  })

  it('続きがなければ監視しない', async () => {
    mockTimeline([page([makePost()], 0, false)])
    renderHome()
    await screen.findByText('テスト投稿')

    expect(observers()).toHaveLength(0)
  })
})

describe('HomePage: 新着バナー', () => {
  it('最新の投稿 ID が表示中の先頭より大きいとき、バナーを表示する', async () => {
    mockTimeline([page([makePost({ id: 5 })])], 9)
    renderHome()

    expect(await screen.findByRole('button', { name: /新しい投稿があります/ })).toBeInTheDocument()
  })

  it('先頭と同じ ID、または投稿がない場合はバナーを表示しない', async () => {
    mockTimeline([page([makePost({ id: 5 })])], 5)
    renderHome()
    await screen.findByText('テスト投稿')

    await waitFor(() => expect(apiPosts.getTimeline).toHaveBeenCalledWith(0, 1))
    expect(screen.queryByRole('button', { name: /新しい投稿があります/ })).not.toBeInTheDocument()
  })

  it('バナーをクリックするとタイムラインを再取得し、先頭へスクロールする', async () => {
    const user = userEvent.setup()
    mockTimeline([page([makePost({ id: 5, content: '古い先頭' })]), page([makePost({ id: 9, content: '新しい先頭' })])], 9)
    renderHome()

    await user.click(await screen.findByRole('button', { name: /新しい投稿があります/ }))

    expect(window.scrollTo).toHaveBeenCalledWith({ top: 0, behavior: 'smooth' })
    expect(await screen.findByText('新しい先頭')).toBeInTheDocument()
  })
})

describe('HomePage: 投稿の編集', () => {
  it('自分の投稿の「編集」から編集モーダルを開き、閉じられる', async () => {
    const user = userEvent.setup()
    mockTimeline([page([makePost({ id: 5, authorId: TEST_USER.userId, content: '自分の投稿' })])])
    renderHome()
    await screen.findByText('自分の投稿')

    await user.click(screen.getByRole('button', { name: '⋯' }))
    await user.click(screen.getByRole('button', { name: /編集/ }))

    expect(await screen.findByText('投稿を編集')).toBeInTheDocument()
    expect(screen.getByRole('textbox')).toHaveValue('自分の投稿')

    await user.click(screen.getByRole('button', { name: 'キャンセル' }))
    expect(screen.queryByText('投稿を編集')).not.toBeInTheDocument()
  })
})

describe('HomePage: 描画時の警告', () => {
  it('タブを切り替えても React のスタイル警告（border と borderBottom の混在など）が出ない', async () => {
    const user = userEvent.setup()
    const errors = vi.spyOn(console, 'error').mockImplementation(() => {})
    renderHome()

    await screen.findByText('投稿がありません')
    await user.click(screen.getByRole('button', { name: 'フォロー中' }))
    await user.click(screen.getByRole('button', { name: '全体' }))

    expect(errors).not.toHaveBeenCalled()
  })
})
