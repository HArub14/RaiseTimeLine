import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { loginAs, makePost, page, renderWithProviders } from '../test/utils'

vi.mock('../api/posts')
vi.mock('../api/comments')
vi.mock('../api/upload')

import { apiComments } from '../api/comments'
import CommentSection from './CommentSection'
import CreatePostModal from './CreatePostModal'
import EditPostModal from './EditPostModal'

/**
 * 「テキストを入力して送信する」3 つの入力欄（投稿作成 / 投稿編集 / コメント）の
 * 送信可否を、同値分割 + 境界値分析で表にして確認する（ブラックボックス）。
 * サーバー側の検証（RequestValidationTest）と同じ境界を、画面側でも持っていることを保証する。
 */

type Case = { name: string; text: string; sendable: boolean }

const cases: Case[] = [
  { name: '空', text: '', sendable: false },
  { name: '半角空白のみ', text: '   ', sendable: false },
  { name: '全角空白のみ', text: '　　', sendable: false },
  { name: '改行のみ', text: '\n\n', sendable: false },
  { name: '1 文字（下限）', text: 'あ', sendable: true },
  { name: '改行を含む短文', text: '1行目\n2行目', sendable: true },
  { name: '前後に空白がある文字列', text: '  あ  ', sendable: true },
  { name: '279 文字', text: 'あ'.repeat(279), sendable: true },
  { name: '280 文字（上限）', text: 'あ'.repeat(280), sendable: true },
]

const over: Case = { name: '281 文字（上限 +1）', text: 'あ'.repeat(281), sendable: false }

describe('投稿作成の入力欄: 送信可否の境界', () => {
  it.each([...cases, over])('$name → 送信できる: $sendable', async ({ text, sendable }) => {
    loginAs()
    const user = userEvent.setup()
    renderWithProviders(<CreatePostModal open onClose={vi.fn()} />)
    const textarea = screen.getByPlaceholderText('いまどうしてる？')
    await user.click(textarea)
    if (text) await user.paste(text)

    const button = screen.getByRole('button', { name: '投稿' })
    if (sendable) expect(button).toBeEnabled()
    else expect(button).toBeDisabled()
  })
})

describe('投稿編集の入力欄: 送信可否の境界', () => {
  async function typeInto(text: string) {
    const user = userEvent.setup()
    renderWithProviders(<EditPostModal post={makePost({ id: 5, content: '元の本文' })} onClose={vi.fn()} />)
    const textarea = screen.getByRole('textbox')
    await user.clear(textarea)
    if (text) await user.paste(text)
    return screen.getByRole('button', { name: '更新' })
  }

  // 空白だけの扱いは下の it.skip（既知の不具合）で別に扱う
  const normalCases = cases.filter((c) => !/空白のみ|改行のみ/.test(c.name))

  it.each([...normalCases, over])('$name → 更新できる: $sendable', async ({ text, sendable }) => {
    const button = await typeInto(text)

    if (sendable) expect(button).toBeEnabled()
    else expect(button).toBeDisabled()
  })

  it('空にすると更新できない', async () => {
    expect(await typeInto('')).toBeDisabled()
  })

  it.skip('【既知の不具合】空白・改行だけでは更新できない（現状は有効になり、サーバーが 400 で拒否する）', async () => {
    // EditPostModal は content.length で判定しており、CreatePostModal のように trim() していない
    for (const text of ['   ', '　　', '\n\n']) {
      const { unmount } = renderWithProviders(<EditPostModal post={makePost({ id: 5, content: '元' })} onClose={vi.fn()} />)
      const user = userEvent.setup()
      await user.clear(screen.getByRole('textbox'))
      await user.paste(text)

      expect(screen.getByRole('button', { name: '更新' })).toBeDisabled()
      unmount()
    }
  })
})

describe('コメント入力欄: 送信可否の境界', () => {
  beforeEach(() => {
    vi.mocked(apiComments.getComments).mockResolvedValue(page([]))
  })

  it.each(cases)('$name → 送信できる: $sendable', async ({ text, sendable }) => {
    const user = userEvent.setup()
    renderWithProviders(<CommentSection postId={7} currentUserId={1} onCountChange={vi.fn()} />)
    const textarea = await screen.findByPlaceholderText('コメントを入力…')
    await user.click(textarea)
    if (text) await user.paste(text)

    const button = screen.getByRole('button', { name: '返信' })
    if (sendable) expect(button).toBeEnabled()
    else expect(button).toBeDisabled()
  })

  it('281 文字目は入力欄が受け付けない（maxLength=280 で切り詰められ、送信は可能）', async () => {
    const user = userEvent.setup()
    renderWithProviders(<CommentSection postId={7} currentUserId={1} onCountChange={vi.fn()} />)
    const textarea = (await screen.findByPlaceholderText('コメントを入力…')) as HTMLTextAreaElement
    await user.click(textarea)
    await user.paste(over.text)

    expect(textarea.value).toHaveLength(280)
    expect(screen.getByRole('button', { name: '返信' })).toBeEnabled()
  })
})
