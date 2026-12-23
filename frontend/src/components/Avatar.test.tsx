import { describe, expect, it } from 'vitest'
import { render, screen } from '@testing-library/react'
import Avatar from './Avatar'

describe('Avatar', () => {
  it('画像がなければ表示名の頭文字を大文字で表示する', () => {
    render(<Avatar userId={1} displayName="taro" />)

    expect(screen.getByText('T')).toBeInTheDocument()
    expect(screen.queryByRole('img')).not.toBeInTheDocument()
  })

  it('日本語の表示名は最初の 1 文字を表示する', () => {
    render(<Avatar userId={1} displayName="太郎" />)

    expect(screen.getByText('太')).toBeInTheDocument()
  })

  it('表示名が空なら ? を表示する', () => {
    render(<Avatar userId={1} displayName="" />)

    expect(screen.getByText('?')).toBeInTheDocument()
  })

  it('プロフィール画像があれば img を表示し、頭文字は表示しない', () => {
    render(<Avatar userId={1} displayName="taro" profileImageUrl="https://example.com/a.png" />)

    const img = screen.getByRole('img', { name: 'taro' })
    expect(img).toHaveAttribute('src', 'https://example.com/a.png')
    expect(screen.queryByText('T')).not.toBeInTheDocument()
  })

  it('size に応じた幅・高さになる（既定は 40）', () => {
    const { rerender } = render(<Avatar userId={1} displayName="taro" />)
    expect(screen.getByText('T')).toHaveStyle({ width: '40px', height: '40px' })

    rerender(<Avatar userId={1} displayName="taro" size={72} />)
    expect(screen.getByText('T')).toHaveStyle({ width: '72px', height: '72px' })
  })

  it('背景色は userId で決まり、同じ ID なら同じ色、色数を超えると巡回する', () => {
    const bg = (userId: number) => {
      const { container, unmount } = render(<Avatar userId={userId} displayName="a" />)
      const color = (container.firstChild as HTMLElement).style.background
      unmount()
      return color
    }

    expect(bg(1)).toBe(bg(1))
    expect(bg(1)).not.toBe(bg(2))
    expect(bg(1)).toBe(bg(9)) // 8 色で一巡
    expect(bg(0)).toBe(bg(8)) // 0 以下でもクラッシュしない
  })
})
