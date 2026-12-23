import { describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { makeProfile, renderWithProviders } from '../test/utils'

vi.mock('../api/users')
vi.mock('../api/upload')

import { apiUsers } from '../api/users'
import { getPresignedUrl, uploadToS3 } from '../api/upload'
import EditProfileModal from './EditProfileModal'

const profile = makeProfile({ id: 1, username: 'taro', displayName: '太郎', bio: '元の自己紹介', isMe: true })

function renderModal(p = profile, onClose = vi.fn()) {
  const utils = renderWithProviders(<EditProfileModal profile={p} onClose={onClose} />)
  return { ...utils, onClose }
}

const nameInput = () => screen.getByLabelText(/表示名/)
const bioInput = () => screen.getByLabelText(/自己紹介/)
const saveButton = () => screen.getByRole('button', { name: '保存' })
const fileInput = (container: HTMLElement) => container.querySelector('input[type="file"]') as HTMLInputElement

describe('EditProfileModal', () => {
  it('現在の表示名・自己紹介を初期値として表示する', () => {
    renderModal()

    expect(nameInput()).toHaveValue('太郎')
    expect(bioInput()).toHaveValue('元の自己紹介')
    expect(screen.getByText('6/160')).toBeInTheDocument()
  })

  it('自己紹介が null なら空欄で表示する', () => {
    renderModal(makeProfile({ bio: null }))

    expect(bioInput()).toHaveValue('')
    expect(screen.getByText('0/160')).toBeInTheDocument()
  })

  it('変更して保存すると、前後の空白を除いて更新 API を呼び、成功したら閉じる', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.updateProfile).mockResolvedValue({ ...profile, displayName: '新しい名前' })
    const { onClose } = renderModal()

    await user.clear(nameInput())
    await user.type(nameInput(), '  新しい名前  ')
    await user.clear(bioInput())
    await user.type(bioInput(), ' 新しい自己紹介 ')
    await user.click(saveButton())

    await waitFor(() =>
      expect(apiUsers.updateProfile).toHaveBeenCalledWith({ displayName: '新しい名前', bio: '新しい自己紹介' }),
    )
    await waitFor(() => expect(onClose).toHaveBeenCalledTimes(1))
    expect(getPresignedUrl).not.toHaveBeenCalled()
  })

  it('更新に失敗したら閉じない', async () => {
    const user = userEvent.setup()
    vi.mocked(apiUsers.updateProfile).mockRejectedValue(new Error('fail'))
    const { onClose } = renderModal()

    await user.click(saveButton())

    await waitFor(() => expect(apiUsers.updateProfile).toHaveBeenCalled())
    expect(onClose).not.toHaveBeenCalled()
  })

  it('表示名が空（空白のみ）だと保存できない', async () => {
    const user = userEvent.setup()
    renderModal()

    await user.clear(nameInput())
    expect(saveButton()).toBeDisabled()

    await user.type(nameInput(), '   ')
    expect(saveButton()).toBeDisabled()
    expect(apiUsers.updateProfile).not.toHaveBeenCalled()
  })

  it('自己紹介は 160 文字までで、文字数を表示する', async () => {
    const user = userEvent.setup()
    renderModal(makeProfile({ bio: '' }))

    await user.click(bioInput())
    await user.paste('あ'.repeat(200))

    expect(bioInput()).toHaveAttribute('maxLength', '160')
    expect((bioInput() as HTMLTextAreaElement).value).toHaveLength(160)
    expect(screen.getByText('160/160')).toBeInTheDocument()
  })

  it('画像を選んで保存すると、アップロード → アバター更新 → プロフィール更新の順で行い、キャッシュを更新する', async () => {
    const user = userEvent.setup()
    const png = new File(['img'], 'avatar.png', { type: 'image/png' })
    const withAvatar = { ...profile, profileImageUrl: 'https://s3/avatar.png' }
    vi.mocked(getPresignedUrl).mockResolvedValue({ uploadUrl: 'https://s3/upload', imageUrl: 'https://s3/avatar.png' })
    vi.mocked(uploadToS3).mockResolvedValue(undefined)
    vi.mocked(apiUsers.updateAvatar).mockResolvedValue(withAvatar)
    vi.mocked(apiUsers.updateProfile).mockResolvedValue(withAvatar)
    const { container, onClose, queryClient } = renderModal()

    await user.upload(fileInput(container), png)
    expect(screen.getByRole('img', { name: '太郎' })).toHaveAttribute('src', 'blob:mock-preview')
    await user.click(saveButton())

    await waitFor(() => expect(onClose).toHaveBeenCalled())
    expect(getPresignedUrl).toHaveBeenCalledWith(png, 'avatars')
    expect(uploadToS3).toHaveBeenCalledWith('https://s3/upload', png)
    expect(apiUsers.updateAvatar).toHaveBeenCalledWith('https://s3/avatar.png')
    expect(apiUsers.updateProfile).toHaveBeenCalledWith({ displayName: '太郎', bio: '元の自己紹介' })
    expect(queryClient.getQueryData(['profile', 'taro'])).toMatchObject({ profileImageUrl: 'https://s3/avatar.png' })
  })

  it('キャンセル・✕・Escape・背景クリックで閉じる。モーダル内のクリックでは閉じない', async () => {
    const user = userEvent.setup()
    const { onClose } = renderModal()

    await user.click(screen.getByRole('button', { name: 'キャンセル' }))
    await user.click(screen.getByRole('button', { name: '✕' }))
    await user.keyboard('{Escape}')
    expect(onClose).toHaveBeenCalledTimes(3)

    await user.click(nameInput())
    expect(onClose).toHaveBeenCalledTimes(3)

    await user.click(nameInput().closest('div[style*="position: fixed"]') as HTMLElement)
    expect(onClose).toHaveBeenCalledTimes(4)
  })
})
