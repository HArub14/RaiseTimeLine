import { describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import NewPostsBanner from './NewPostsBanner'

describe('NewPostsBanner', () => {
  it('「新しい投稿があります」を表示する', () => {
    render(<NewPostsBanner onRefresh={vi.fn()} />)

    expect(screen.getByRole('button', { name: /新しい投稿があります/ })).toBeInTheDocument()
  })

  it('クリックすると onRefresh を 1 回呼ぶ', async () => {
    const user = userEvent.setup()
    const onRefresh = vi.fn()
    render(<NewPostsBanner onRefresh={onRefresh} />)

    await user.click(screen.getByRole('button'))

    expect(onRefresh).toHaveBeenCalledTimes(1)
  })
})
