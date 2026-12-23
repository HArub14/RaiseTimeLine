import { describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { makePost, renderWithProviders } from '../test/utils'

vi.mock('../api/posts')

import { apiPosts } from '../api/posts'
import EditPostModal from './EditPostModal'

function renderModal(post = makePost({ id: 5, content: '編集前の本文' }), onClose = vi.fn()) {
  const utils = renderWithProviders(<EditPostModal post={post} onClose={onClose} />)
  return { ...utils, onClose }
}

const textarea = () => screen.getByRole('textbox')
const updateButton = () => screen.getByRole('button', { name: '更新' })

describe('EditPostModal', () => {
  it('post が null なら何も描画しない', () => {
    const { container } = renderWithProviders(<EditPostModal post={null} onClose={vi.fn()} />)

    expect(container.querySelector('textarea')).toBeNull()
  })

  it('既存の本文を入力欄に表示し、末尾にカーソルを置く', async () => {
    renderModal()

    expect(textarea()).toHaveValue('編集前の本文')
    await waitFor(() => expect(textarea()).toHaveFocus())
    expect((textarea() as HTMLTextAreaElement).selectionStart).toBe('編集前の本文'.length)
    expect(screen.getByText('6 / 280')).toBeInTheDocument()
  })

  it('本文を変更して更新すると、前後の空白を除いて API を呼び、成功したら閉じる', async () => {
    const user = userEvent.setup()
    vi.mocked(apiPosts.updatePost).mockResolvedValue(makePost())
    const { onClose } = renderModal()

    await user.clear(textarea())
    await user.type(textarea(), '  編集後の本文  ')
    await user.click(updateButton())

    await waitFor(() => expect(apiPosts.updatePost).toHaveBeenCalledWith(5, '編集後の本文'))
    await waitFor(() => expect(onClose).toHaveBeenCalledTimes(1))
  })

  it('更新に失敗したら閉じない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiPosts.updatePost).mockRejectedValue(new Error('fail'))
    const { onClose } = renderModal()

    await user.type(textarea(), '追記')
    await user.click(updateButton())

    await waitFor(() => expect(apiPosts.updatePost).toHaveBeenCalled())
    expect(onClose).not.toHaveBeenCalled()
  })

  it('空にすると更新できない', async () => {
    const user = userEvent.setup()
    renderModal()

    await user.clear(textarea())

    expect(updateButton()).toBeDisabled()
    expect(screen.getByText('0 / 280')).toBeInTheDocument()
  })

  it('281 文字以上では更新できない', async () => {
    const user = userEvent.setup()
    renderModal(makePost({ id: 5, content: '' }))

    await user.click(textarea())
    await user.paste('あ'.repeat(281))

    expect(screen.getByText('281 / 280')).toBeInTheDocument()
    expect(updateButton()).toBeDisabled()
  })

  it('更新中は「更新中...」を表示してボタンを無効にする', async () => {
    const user = userEvent.setup()
    vi.mocked(apiPosts.updatePost).mockReturnValue(new Promise(() => {}))
    renderModal()

    await user.click(updateButton())

    expect(await screen.findByRole('button', { name: '更新中...' })).toBeDisabled()
  })

  it('キャンセル・✕・Escape・背景クリックで閉じる', async () => {
    const user = userEvent.setup()
    const { onClose } = renderModal()

    await user.click(screen.getByRole('button', { name: 'キャンセル' }))
    await user.click(screen.getByRole('button', { name: '✕' }))
    await user.keyboard('{Escape}')
    expect(onClose).toHaveBeenCalledTimes(3)

    await user.click(textarea()) // モーダル内のクリックでは閉じない
    expect(onClose).toHaveBeenCalledTimes(3)

    await user.click(textarea().closest('div[style*="position: fixed"]') as HTMLElement)
    expect(onClose).toHaveBeenCalledTimes(4)
  })
})
