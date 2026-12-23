import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { makeComment, page, renderWithProviders } from '../test/utils'

vi.mock('../api/comments')

import { apiComments } from '../api/comments'
import CommentSection from './CommentSection'

const CURRENT_USER_ID = 1
const PLACEHOLDER = 'コメントを入力…'

function renderSection(onCountChange = vi.fn()) {
  const utils = renderWithProviders(
    <CommentSection postId={7} currentUserId={CURRENT_USER_ID} onCountChange={onCountChange} />,
  )
  return { ...utils, onCountChange }
}

beforeEach(() => {
  vi.mocked(apiComments.getComments).mockResolvedValue(page([]))
})

describe('CommentSection: 一覧', () => {
  it('コメントがなければ「まだコメントはありません」を表示する', async () => {
    renderSection()

    expect(await screen.findByText('まだコメントはありません')).toBeInTheDocument()
    expect(apiComments.getComments).toHaveBeenCalledWith(7, 0, 20)
  })

  it('取得中はコメントがないメッセージを出さない', () => {
    vi.mocked(apiComments.getComments).mockReturnValue(new Promise(() => {}))
    renderSection()

    expect(screen.queryByText('まだコメントはありません')).not.toBeInTheDocument()
  })

  it('コメントの本文・投稿者を表示する', async () => {
    vi.mocked(apiComments.getComments).mockResolvedValue(
      page([
        makeComment({ id: 1, content: '1 件目', authorDisplayName: '花子', authorUsername: 'hanako' }),
        makeComment({ id: 2, content: '2 件目', authorDisplayName: '次郎', authorUsername: 'jiro' }),
      ]),
    )
    renderSection()

    expect(await screen.findByText('1 件目')).toBeInTheDocument()
    expect(screen.getByText('2 件目')).toBeInTheDocument()
    expect(screen.getByText('花子')).toBeInTheDocument()
    expect(screen.getByText('@jiro')).toBeInTheDocument()
  })

  it('自分のコメントにだけ「削除」を表示する', async () => {
    vi.mocked(apiComments.getComments).mockResolvedValue(
      page([makeComment({ id: 1, authorId: CURRENT_USER_ID }), makeComment({ id: 2, authorId: 2 })]),
    )
    renderSection()

    await screen.findAllByText('テストコメント')
    expect(screen.getAllByRole('button', { name: '削除' })).toHaveLength(1)
  })

  it('続きがあれば「もっと見る」で次のページを読み込む。最後のページでは表示しない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiComments.getComments)
      .mockResolvedValueOnce(page([makeComment({ id: 1, content: '1 ページ目' })], 0, true))
      .mockResolvedValueOnce(page([makeComment({ id: 2, content: '2 ページ目' })], 1, false))
    renderSection()

    await user.click(await screen.findByRole('button', { name: 'もっと見る' }))

    expect(await screen.findByText('2 ページ目')).toBeInTheDocument()
    expect(screen.getByText('1 ページ目')).toBeInTheDocument()
    expect(apiComments.getComments).toHaveBeenLastCalledWith(7, 1, 20)
    expect(screen.queryByRole('button', { name: 'もっと見る' })).not.toBeInTheDocument()
  })
})

describe('CommentSection: 投稿', () => {
  it('開いたときに入力欄にフォーカスが当たる', async () => {
    renderSection()

    expect(await screen.findByPlaceholderText(PLACEHOLDER)).toHaveFocus()
  })

  it('空・空白だけのときは「返信」を押せない', async () => {
    const user = userEvent.setup()
    renderSection()
    const button = await screen.findByRole('button', { name: '返信' })

    expect(button).toBeDisabled()
    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '   ')
    expect(button).toBeDisabled()
  })

  it('入力して送信すると、前後の空白を除いて API を呼び、入力欄を空にして onCountChange(1) を呼ぶ', async () => {
    const user = userEvent.setup()
    vi.mocked(apiComments.createComment).mockResolvedValue(makeComment())
    const { onCountChange } = renderSection()

    await user.type(await screen.findByPlaceholderText(PLACEHOLDER), '  応援してます  ')
    await user.click(screen.getByRole('button', { name: '返信' }))

    await waitFor(() => expect(apiComments.createComment).toHaveBeenCalledWith(7, '応援してます'))
    await waitFor(() => expect(onCountChange).toHaveBeenCalledWith(1))
    expect(screen.getByPlaceholderText(PLACEHOLDER)).toHaveValue('')
  })

  it('Ctrl+Enter でも送信できる', async () => {
    const user = userEvent.setup()
    vi.mocked(apiComments.createComment).mockResolvedValue(makeComment())
    renderSection()

    await user.type(await screen.findByPlaceholderText(PLACEHOLDER), 'ショートカット{Control>}{Enter}{/Control}')

    await waitFor(() => expect(apiComments.createComment).toHaveBeenCalledWith(7, 'ショートカット'))
  })

  it('送信に失敗したら入力内容を残し、onCountChange を呼ばない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiComments.createComment).mockRejectedValue(new Error('fail'))
    const { onCountChange } = renderSection()

    await user.type(await screen.findByPlaceholderText(PLACEHOLDER), '失敗するコメント')
    await user.click(screen.getByRole('button', { name: '返信' }))

    await waitFor(() => expect(apiComments.createComment).toHaveBeenCalled())
    expect(screen.getByPlaceholderText(PLACEHOLDER)).toHaveValue('失敗するコメント')
    expect(onCountChange).not.toHaveBeenCalled()
  })

  it('送信中は「送信中…」を表示してボタンを無効にする', async () => {
    const user = userEvent.setup()
    vi.mocked(apiComments.createComment).mockReturnValue(new Promise(() => {}))
    renderSection()

    await user.type(await screen.findByPlaceholderText(PLACEHOLDER), 'x')
    await user.click(screen.getByRole('button', { name: '返信' }))

    expect(await screen.findByRole('button', { name: '送信中…' })).toBeDisabled()
  })

  it('残り 50 文字未満になったら残り文字数を表示する', async () => {
    const user = userEvent.setup()
    renderSection()
    const textarea = await screen.findByPlaceholderText(PLACEHOLDER)

    await user.click(textarea)
    await user.paste('あ'.repeat(200))
    expect(screen.queryByText('80')).not.toBeInTheDocument()

    await user.paste('あ'.repeat(40))
    expect(screen.getByText('40')).toBeInTheDocument()
  })

  it('280 文字を超えて入力することはできない（maxLength）', async () => {
    const user = userEvent.setup()
    renderSection()
    const textarea = await screen.findByPlaceholderText(PLACEHOLDER)

    await user.click(textarea)
    await user.paste('あ'.repeat(300))

    expect(textarea).toHaveAttribute('maxLength', '280')
    expect((textarea as HTMLTextAreaElement).value.length).toBeLessThanOrEqual(280)
  })
})

describe('CommentSection: 削除', () => {
  beforeEach(() => {
    vi.mocked(apiComments.getComments).mockResolvedValue(
      page([makeComment({ id: 21, authorId: CURRENT_USER_ID, content: '自分のコメント' })]),
    )
  })

  it('確認ダイアログで承諾すると削除 API を呼び、onCountChange(-1) を呼ぶ', async () => {
    const user = userEvent.setup()
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    vi.mocked(apiComments.deleteComment).mockResolvedValue(undefined)
    const { onCountChange } = renderSection()

    await user.click(await screen.findByRole('button', { name: '削除' }))

    expect(confirm).toHaveBeenCalledWith('このコメントを削除しますか？')
    await waitFor(() => expect(apiComments.deleteComment).toHaveBeenCalledWith(7, 21))
    await waitFor(() => expect(onCountChange).toHaveBeenCalledWith(-1))
  })

  it('キャンセルすると削除しない', async () => {
    const user = userEvent.setup()
    vi.spyOn(window, 'confirm').mockReturnValue(false)
    const { onCountChange } = renderSection()

    await user.click(await screen.findByRole('button', { name: '削除' }))

    expect(apiComments.deleteComment).not.toHaveBeenCalled()
    expect(onCountChange).not.toHaveBeenCalled()
  })
})
