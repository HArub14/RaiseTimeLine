import { describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { loginAs, makePost, renderWithProviders } from '../test/utils'

vi.mock('../api/posts')
vi.mock('../api/upload')

import { apiPosts } from '../api/posts'
import { getPresignedUrl, uploadToS3 } from '../api/upload'
import CreatePostModal from './CreatePostModal'

const PLACEHOLDER = 'いまどうしてる？'

function renderModal({ open = true, onClose = vi.fn(), loggedIn = true } = {}) {
  if (loggedIn) loginAs()
  const utils = renderWithProviders(<CreatePostModal open={open} onClose={onClose} />)
  return { ...utils, onClose }
}

const submitButton = () => screen.getByRole('button', { name: '投稿' })
const fileInput = (container: HTMLElement) => container.querySelector('input[type="file"]') as HTMLInputElement

describe('CreatePostModal: 表示', () => {
  it('open=false なら何も描画しない', () => {
    const { container } = renderModal({ open: false })

    expect(container.querySelector('textarea')).toBeNull()
  })

  it('未ログインなら何も描画しない', () => {
    renderModal({ loggedIn: false })

    expect(screen.queryByPlaceholderText(PLACEHOLDER)).not.toBeInTheDocument()
  })

  it('開くと入力欄にフォーカスが当たり、投稿ボタンは無効', async () => {
    renderModal()

    await waitFor(() => expect(screen.getByPlaceholderText(PLACEHOLDER)).toHaveFocus())
    expect(submitButton()).toBeDisabled()
    expect(screen.getByText('0 / 280')).toBeInTheDocument()
  })
})

describe('CreatePostModal: 入力', () => {
  it('入力すると文字数を表示し、投稿ボタンが有効になる', async () => {
    const user = userEvent.setup()
    renderModal()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), 'こんにちは')

    expect(screen.getByText('5 / 280')).toBeInTheDocument()
    expect(submitButton()).toBeEnabled()
  })

  it('空白だけでは投稿できない', async () => {
    const user = userEvent.setup()
    renderModal()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '     ')

    expect(submitButton()).toBeDisabled()
  })

  it('280 文字ちょうどは投稿でき、281 文字では投稿できない', async () => {
    const user = userEvent.setup()
    renderModal()
    const textarea = screen.getByPlaceholderText(PLACEHOLDER)
    await user.click(textarea)

    await user.paste('あ'.repeat(280))
    expect(submitButton()).toBeEnabled()

    await user.paste('あ')
    expect(screen.getByText('281 / 280')).toBeInTheDocument()
    expect(submitButton()).toBeDisabled()
  })
})

describe('CreatePostModal: 投稿', () => {
  it('前後の空白を除いて投稿し、成功したら閉じる', async () => {
    const user = userEvent.setup()
    vi.mocked(apiPosts.createPost).mockResolvedValue(makePost())
    const { onClose } = renderModal()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '  今日も勉強  ')
    await user.click(submitButton())

    await waitFor(() => expect(apiPosts.createPost).toHaveBeenCalledWith('今日も勉強', null))
    await waitFor(() => expect(onClose).toHaveBeenCalledTimes(1))
    expect(getPresignedUrl).not.toHaveBeenCalled()
  })

  it('投稿に失敗したら閉じず、入力内容を残す', async () => {
    const user = userEvent.setup()
    vi.mocked(apiPosts.createPost).mockRejectedValue(new Error('fail'))
    const { onClose } = renderModal()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '失敗する投稿')
    await user.click(submitButton())

    await waitFor(() => expect(apiPosts.createPost).toHaveBeenCalled())
    expect(onClose).not.toHaveBeenCalled()
    expect(screen.getByPlaceholderText(PLACEHOLDER)).toHaveValue('失敗する投稿')
  })

  it('投稿中は「投稿中...」を表示してボタンを無効にする', async () => {
    const user = userEvent.setup()
    vi.mocked(apiPosts.createPost).mockReturnValue(new Promise(() => {}))
    renderModal()

    await user.type(screen.getByPlaceholderText(PLACEHOLDER), 'x')
    await user.click(submitButton())

    expect(await screen.findByRole('button', { name: '投稿中...' })).toBeDisabled()
  })
})

describe('CreatePostModal: 画像', () => {
  const png = new File(['img'], 'photo.png', { type: 'image/png' })

  it('画像を選ぶとプレビューを表示し、画像追加ボタンが無効になる。削除で元に戻る', async () => {
    const user = userEvent.setup()
    const { container } = renderModal()

    await user.upload(fileInput(container), png)

    expect(screen.getByRole('img', { name: 'preview' })).toHaveAttribute('src', 'blob:mock-preview')
    expect(screen.getByTitle('画像を追加')).toBeDisabled()

    // プレビュー右上の ✕（モーダルを閉じる ✕ とは別）
    const closeButtons = screen.getAllByRole('button', { name: '✕' })
    await user.click(closeButtons[closeButtons.length - 1])

    expect(screen.queryByRole('img', { name: 'preview' })).not.toBeInTheDocument()
    expect(screen.getByTitle('画像を追加')).toBeEnabled()
  })

  it('画像付きで投稿すると、署名付き URL を取得 → S3 にアップロード → その URL で投稿する', async () => {
    const user = userEvent.setup()
    vi.mocked(getPresignedUrl).mockResolvedValue({ uploadUrl: 'https://s3/upload', imageUrl: 'https://s3/image.png' })
    vi.mocked(uploadToS3).mockResolvedValue(undefined)
    vi.mocked(apiPosts.createPost).mockResolvedValue(makePost())
    const { container, onClose } = renderModal()

    await user.upload(fileInput(container), png)
    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '画像つき')
    await user.click(submitButton())

    await waitFor(() => expect(apiPosts.createPost).toHaveBeenCalledWith('画像つき', 'https://s3/image.png'))
    expect(getPresignedUrl).toHaveBeenCalledWith(png, 'posts')
    expect(uploadToS3).toHaveBeenCalledWith('https://s3/upload', png)
    await waitFor(() => expect(onClose).toHaveBeenCalled())
  })

  it('画像のアップロードに失敗したら、エラーを表示して投稿せず、入力内容と画像を残す', async () => {
    const user = userEvent.setup()
    vi.mocked(getPresignedUrl).mockRejectedValue(new Error('network'))
    const { container, onClose } = renderModal()

    await user.upload(fileInput(container), png)
    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '残る本文')
    await user.click(submitButton())

    expect(await screen.findByRole('alert')).toHaveTextContent('画像のアップロードに失敗しました')
    expect(apiPosts.createPost).not.toHaveBeenCalled()
    expect(onClose).not.toHaveBeenCalled()
    expect(screen.getByPlaceholderText(PLACEHOLDER)).toHaveValue('残る本文')
    expect(screen.getByAltText('preview')).toBeInTheDocument()
    expect(submitButton()).toBeEnabled()
  })

  it('S3 へのアップロードで失敗した場合も同様にエラーを表示する', async () => {
    const user = userEvent.setup()
    vi.mocked(getPresignedUrl).mockResolvedValue({ uploadUrl: 'https://s3/upload', imageUrl: 'https://s3/image.png' })
    vi.mocked(uploadToS3).mockRejectedValue(new Error('403'))
    const { container } = renderModal()

    await user.upload(fileInput(container), png)
    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '本文')
    await user.click(submitButton())

    expect(await screen.findByRole('alert')).toBeInTheDocument()
    expect(apiPosts.createPost).not.toHaveBeenCalled()
  })

  it('エラー表示後に再送信して成功すると、エラーは消える', async () => {
    const user = userEvent.setup()
    vi.mocked(getPresignedUrl)
      .mockRejectedValueOnce(new Error('network'))
      .mockResolvedValueOnce({ uploadUrl: 'https://s3/upload', imageUrl: 'https://s3/image.png' })
    vi.mocked(uploadToS3).mockResolvedValue(undefined)
    vi.mocked(apiPosts.createPost).mockResolvedValue(makePost())
    const { container } = renderModal()
    await user.upload(fileInput(container), png)
    await user.type(screen.getByPlaceholderText(PLACEHOLDER), '本文')

    await user.click(submitButton())
    await screen.findByRole('alert')
    await user.click(submitButton())

    await waitFor(() => expect(apiPosts.createPost).toHaveBeenCalledWith('本文', 'https://s3/image.png'))
    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})

describe('CreatePostModal: 閉じる操作', () => {
  it('Escape キーで閉じる', async () => {
    const user = userEvent.setup()
    const { onClose } = renderModal()

    await user.keyboard('{Escape}')

    expect(onClose).toHaveBeenCalledTimes(1)
  })

  it('✕ ボタンで閉じる', async () => {
    const user = userEvent.setup()
    const { onClose } = renderModal()

    await user.click(screen.getByRole('button', { name: '✕' }))

    expect(onClose).toHaveBeenCalledTimes(1)
  })

  it('背景（オーバーレイ）のクリックで閉じるが、モーダル内のクリックでは閉じない', async () => {
    const user = userEvent.setup()
    const { onClose } = renderModal()

    await user.click(screen.getByPlaceholderText(PLACEHOLDER))
    expect(onClose).not.toHaveBeenCalled()

    const overlay = screen.getByPlaceholderText(PLACEHOLDER).closest('div[style*="position: fixed"]') as HTMLElement
    await user.click(overlay)
    expect(onClose).toHaveBeenCalledTimes(1)
  })

  it('閉じている間は Escape に反応しない', async () => {
    const user = userEvent.setup()
    const { onClose } = renderModal({ open: false })

    await user.keyboard('{Escape}')

    expect(onClose).not.toHaveBeenCalled()
  })
})
