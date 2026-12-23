import type { ReactNode } from 'react'
import { describe, expect, it, vi } from 'vitest'
import { act, renderHook, waitFor } from '@testing-library/react'
import { QueryClientProvider, type QueryClient } from '@tanstack/react-query'
import { createTestQueryClient, makeComment, makePost, makeProfile, makeFollowUser, page } from '../test/utils'

vi.mock('../api/posts')
vi.mock('../api/comments')
vi.mock('../api/likes')
vi.mock('../api/users')

import { apiPosts } from '../api/posts'
import { apiComments } from '../api/comments'
import { apiLikes } from '../api/likes'
import { apiUsers } from '../api/users'
import { useTimeline, useLatestPostId, useCreatePost, useUpdatePost, useDeletePost } from './usePosts'
import { useComments, useCreateComment, useDeleteComment } from './useComments'
import { useLikePost } from './useLikes'
import { useFollowing, useFollowers, useFollowUser } from './useFollow'
import { useProfile, useUserPosts, useUpdateProfile } from './useProfile'

function setup() {
  const queryClient = createTestQueryClient()
  const wrapper = ({ children }: { children: ReactNode }) => (
    <QueryClientProvider client={queryClient}>{children}</QueryClientProvider>
  )
  return { queryClient, wrapper }
}

function spyInvalidate(qc: QueryClient) {
  return vi.spyOn(qc, 'invalidateQueries')
}

describe('usePosts', () => {
  it('useTimeline: 最初のページを取得し、hasNext なら次ページを取得できる', async () => {
    vi.mocked(apiPosts.getTimeline)
      .mockResolvedValueOnce(page([makePost({ id: 2 })], 0, true))
      .mockResolvedValueOnce(page([makePost({ id: 1 })], 1, false))
    const { wrapper } = setup()

    const { result } = renderHook(() => useTimeline(), { wrapper })

    await waitFor(() => expect(result.current.data?.pages).toHaveLength(1))
    expect(apiPosts.getTimeline).toHaveBeenCalledWith(0, 20)
    expect(result.current.hasNextPage).toBe(true)

    await act(async () => {
      await result.current.fetchNextPage()
    })

    await waitFor(() => expect(result.current.data?.pages).toHaveLength(2))
    expect(apiPosts.getTimeline).toHaveBeenLastCalledWith(1, 20)
    expect(result.current.data?.pages.flatMap((p) => p.content).map((p) => p.id)).toEqual([2, 1])
    expect(result.current.hasNextPage).toBe(false)
  })

  it('useLatestPostId: 先頭の投稿 ID を返し、投稿がなければ null', async () => {
    const { wrapper } = setup()
    vi.mocked(apiPosts.getTimeline).mockResolvedValueOnce(page([makePost({ id: 42 })]))

    const first = renderHook(() => useLatestPostId(), { wrapper })
    await waitFor(() => expect(first.result.current.data).toBe(42))
    expect(apiPosts.getTimeline).toHaveBeenCalledWith(0, 1)

    const empty = setup()
    vi.mocked(apiPosts.getTimeline).mockResolvedValueOnce(page([]))
    const second = renderHook(() => useLatestPostId(), { wrapper: empty.wrapper })
    await waitFor(() => expect(second.result.current.data).toBeNull())
  })

  it('useCreatePost: 投稿を作成し、タイムラインをリセットして onSuccess を呼ぶ', async () => {
    vi.mocked(apiPosts.createPost).mockResolvedValue(makePost())
    const { queryClient, wrapper } = setup()
    const reset = vi.spyOn(queryClient, 'resetQueries')
    const onSuccess = vi.fn()

    const { result } = renderHook(() => useCreatePost(onSuccess), { wrapper })
    await act(async () => {
      await result.current.mutateAsync({ content: '本文', imageUrl: 'https://example.com/a.png' })
    })

    expect(apiPosts.createPost).toHaveBeenCalledWith('本文', 'https://example.com/a.png')
    expect(reset).toHaveBeenCalledWith({ queryKey: ['timeline'] })
    expect(onSuccess).toHaveBeenCalledTimes(1)
  })

  it('useCreatePost: 失敗したらタイムラインをリセットせず onSuccess も呼ばない', async () => {
    vi.mocked(apiPosts.createPost).mockRejectedValue(new Error('fail'))
    const { queryClient, wrapper } = setup()
    const reset = vi.spyOn(queryClient, 'resetQueries')
    const onSuccess = vi.fn()

    const { result } = renderHook(() => useCreatePost(onSuccess), { wrapper })
    await act(async () => {
      await result.current.mutateAsync({ content: '本文' }).catch(() => {})
    })

    expect(reset).not.toHaveBeenCalled()
    expect(onSuccess).not.toHaveBeenCalled()
  })

  it('useUpdatePost / useDeletePost: 成功したらタイムラインを再取得対象にする', async () => {
    vi.mocked(apiPosts.updatePost).mockResolvedValue(makePost())
    vi.mocked(apiPosts.deletePost).mockResolvedValue(undefined)
    const { queryClient, wrapper } = setup()
    const invalidate = spyInvalidate(queryClient)

    const update = renderHook(() => useUpdatePost(), { wrapper })
    await act(async () => {
      await update.result.current.mutateAsync({ id: 5, content: '修正' })
    })
    expect(apiPosts.updatePost).toHaveBeenCalledWith(5, '修正')
    expect(invalidate).toHaveBeenCalledWith({ queryKey: ['timeline'] })

    invalidate.mockClear()
    const del = renderHook(() => useDeletePost(), { wrapper })
    await act(async () => {
      await del.result.current.mutateAsync(5)
    })
    expect(apiPosts.deletePost).toHaveBeenCalledWith(5)
    expect(invalidate).toHaveBeenCalledWith({ queryKey: ['timeline'] })
  })
})

describe('useComments', () => {
  it('useComments: enabled=false なら取得しない', async () => {
    const { wrapper } = setup()

    renderHook(() => useComments(7, false), { wrapper })

    await new Promise((r) => setTimeout(r, 20))
    expect(apiComments.getComments).not.toHaveBeenCalled()
  })

  it('useComments: 投稿 ID ごとにコメントを取得する', async () => {
    vi.mocked(apiComments.getComments).mockResolvedValue(page([makeComment()]))
    const { wrapper } = setup()

    const { result } = renderHook(() => useComments(7, true), { wrapper })

    await waitFor(() => expect(result.current.data?.pages[0].content).toHaveLength(1))
    expect(apiComments.getComments).toHaveBeenCalledWith(7, 0, 20)
  })

  it('useCreateComment: 作成後にコメント一覧をリセットする', async () => {
    vi.mocked(apiComments.createComment).mockResolvedValue(makeComment())
    const { queryClient, wrapper } = setup()
    const reset = vi.spyOn(queryClient, 'resetQueries')

    const { result } = renderHook(() => useCreateComment(7), { wrapper })
    await act(async () => {
      await result.current.mutateAsync('応援してます')
    })

    expect(apiComments.createComment).toHaveBeenCalledWith(7, '応援してます')
    expect(reset).toHaveBeenCalledWith({ queryKey: ['comments', 7] })
  })

  it('useDeleteComment: 削除後にコメント一覧を再取得対象にする', async () => {
    vi.mocked(apiComments.deleteComment).mockResolvedValue(undefined)
    const { queryClient, wrapper } = setup()
    const invalidate = spyInvalidate(queryClient)

    const { result } = renderHook(() => useDeleteComment(7), { wrapper })
    await act(async () => {
      await result.current.mutateAsync(9)
    })

    expect(apiComments.deleteComment).toHaveBeenCalledWith(7, 9)
    expect(invalidate).toHaveBeenCalledWith({ queryKey: ['comments', 7] })
  })
})

describe('useLikePost', () => {
  it('liked=true なら like、false なら unlike を呼ぶ', async () => {
    vi.mocked(apiLikes.like).mockResolvedValue({ likeCount: 1, likedByMe: true })
    vi.mocked(apiLikes.unlike).mockResolvedValue({ likeCount: 0, likedByMe: false })
    const { wrapper } = setup()

    const { result } = renderHook(() => useLikePost(), { wrapper })

    let liked: unknown
    await act(async () => {
      liked = await result.current.mutateAsync({ postId: 3, liked: true })
    })
    expect(apiLikes.like).toHaveBeenCalledWith(3)
    expect(liked).toEqual({ likeCount: 1, likedByMe: true })

    let unliked: unknown
    await act(async () => {
      unliked = await result.current.mutateAsync({ postId: 3, liked: false })
    })
    expect(apiLikes.unlike).toHaveBeenCalledWith(3)
    expect(unliked).toEqual({ likeCount: 0, likedByMe: false })
  })
})

describe('useFollow', () => {
  it('useFollowing / useFollowers: ユーザー名があれば一覧を取得する', async () => {
    vi.mocked(apiUsers.getFollowing).mockResolvedValue([makeFollowUser()])
    vi.mocked(apiUsers.getFollowers).mockResolvedValue([makeFollowUser({ id: 4 })])
    const { wrapper } = setup()

    const following = renderHook(() => useFollowing('taro'), { wrapper })
    const followers = renderHook(() => useFollowers('taro'), { wrapper })

    await waitFor(() => expect(following.result.current.data).toHaveLength(1))
    await waitFor(() => expect(followers.result.current.data?.[0].id).toBe(4))
    expect(apiUsers.getFollowing).toHaveBeenCalledWith('taro')
    expect(apiUsers.getFollowers).toHaveBeenCalledWith('taro')
  })

  it('useFollowing: ユーザー名が空なら取得しない', async () => {
    const { wrapper } = setup()

    renderHook(() => useFollowing(''), { wrapper })

    await new Promise((r) => setTimeout(r, 20))
    expect(apiUsers.getFollowing).not.toHaveBeenCalled()
  })

  it('useFollowUser: true で follow、false で unfollow を呼び、プロフィールのキャッシュを更新する', async () => {
    vi.mocked(apiUsers.follow).mockResolvedValue({ isFollowing: true, followerCount: 6 })
    vi.mocked(apiUsers.unfollow).mockResolvedValue({ isFollowing: false, followerCount: 5 })
    const { queryClient, wrapper } = setup()
    queryClient.setQueryData(['profile', 'hanako'], makeProfile({ isFollowing: false, followerCount: 5 }))

    const { result } = renderHook(() => useFollowUser('hanako'), { wrapper })

    await act(async () => {
      await result.current.mutateAsync(true)
    })
    expect(apiUsers.follow).toHaveBeenCalledWith('hanako')
    expect(queryClient.getQueryData(['profile', 'hanako'])).toMatchObject({ isFollowing: true, followerCount: 6 })

    await act(async () => {
      await result.current.mutateAsync(false)
    })
    expect(apiUsers.unfollow).toHaveBeenCalledWith('hanako')
    expect(queryClient.getQueryData(['profile', 'hanako'])).toMatchObject({ isFollowing: false, followerCount: 5 })
  })

  it('useFollowUser: プロフィールがキャッシュにない場合は何も作らない', async () => {
    vi.mocked(apiUsers.follow).mockResolvedValue({ isFollowing: true, followerCount: 1 })
    const { queryClient, wrapper } = setup()

    const { result } = renderHook(() => useFollowUser('hanako'), { wrapper })
    await act(async () => {
      await result.current.mutateAsync(true)
    })

    expect(queryClient.getQueryData(['profile', 'hanako'])).toBeUndefined()
  })
})

describe('useProfile', () => {
  it('useProfile: プロフィールを取得する。ユーザー名が空なら取得しない', async () => {
    vi.mocked(apiUsers.getProfile).mockResolvedValue(makeProfile())
    const { wrapper } = setup()

    const { result } = renderHook(() => useProfile('hanako'), { wrapper })
    await waitFor(() => expect(result.current.data?.username).toBe('hanako'))

    vi.mocked(apiUsers.getProfile).mockClear()
    renderHook(() => useProfile(''), { wrapper })
    await new Promise((r) => setTimeout(r, 20))
    expect(apiUsers.getProfile).not.toHaveBeenCalled()
  })

  it('useUserPosts: ユーザーの投稿をページ単位で取得する', async () => {
    vi.mocked(apiUsers.getUserPosts)
      .mockResolvedValueOnce(page([makePost({ id: 2 })], 0, true))
      .mockResolvedValueOnce(page([makePost({ id: 1 })], 1, false))
    const { wrapper } = setup()

    const { result } = renderHook(() => useUserPosts('hanako'), { wrapper })
    await waitFor(() => expect(result.current.data?.pages).toHaveLength(1))
    expect(apiUsers.getUserPosts).toHaveBeenCalledWith('hanako', 0, 20)

    await act(async () => {
      await result.current.fetchNextPage()
    })
    await waitFor(() => expect(result.current.data?.pages).toHaveLength(2))
    expect(apiUsers.getUserPosts).toHaveBeenLastCalledWith('hanako', 1, 20)
    expect(result.current.hasNextPage).toBe(false)
  })

  it('useUpdateProfile: 更新結果でプロフィールのキャッシュを置き換える', async () => {
    const updated = makeProfile({ username: 'taro', displayName: '新しい名前' })
    vi.mocked(apiUsers.updateProfile).mockResolvedValue(updated)
    const { queryClient, wrapper } = setup()

    const { result } = renderHook(() => useUpdateProfile(), { wrapper })
    await act(async () => {
      await result.current.mutateAsync({ displayName: '新しい名前', bio: '' })
    })

    expect(apiUsers.updateProfile).toHaveBeenCalledWith({ displayName: '新しい名前', bio: '' })
    expect(queryClient.getQueryData(['profile', 'taro'])).toEqual(updated)
  })
})
