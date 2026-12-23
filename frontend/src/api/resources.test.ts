import { beforeEach, describe, expect, it, vi } from 'vitest'

// 認証付きクライアントをモックして、各 API 関数が正しい URL・メソッド・パラメータで呼ぶかを検証する
vi.mock('./axiosInstance', () => ({
  axiosInstance: { get: vi.fn(), post: vi.fn(), put: vi.fn(), delete: vi.fn() },
}))

import { axiosInstance } from './axiosInstance'
import { apiPosts } from './posts'
import { apiComments } from './comments'
import { apiLikes } from './likes'
import { apiUsers } from './users'
import { getPresignedUrl, uploadToS3 } from './upload'

const http = vi.mocked(axiosInstance, { partial: true, deep: true }) as unknown as Record<'get' | 'post' | 'put' | 'delete', ReturnType<typeof vi.fn>>
const body = { data: { ok: true } }

beforeEach(() => {
  http.get.mockResolvedValue(body)
  http.post.mockResolvedValue(body)
  http.put.mockResolvedValue(body)
  http.delete.mockResolvedValue(body)
})

describe('apiPosts', () => {
  it('getTimeline: page / size をクエリに付けて GET /posts', async () => {
    const res = await apiPosts.getTimeline(2, 20)

    expect(http.get).toHaveBeenCalledWith('/posts', { params: { page: 2, size: 20 } })
    expect(res).toEqual({ ok: true })
  })

  it('getFollowingTimeline: GET /posts/following', async () => {
    await apiPosts.getFollowingTimeline(0, 10)

    expect(http.get).toHaveBeenCalledWith('/posts/following', { params: { page: 0, size: 10 } })
  })

  it('createPost: 本文と画像 URL を POST /posts', async () => {
    await apiPosts.createPost('こんにちは', 'https://example.com/a.png')

    expect(http.post).toHaveBeenCalledWith('/posts', { content: 'こんにちは', imageUrl: 'https://example.com/a.png' })
  })

  it('createPost: 画像を省略した場合は imageUrl が undefined のまま送られる', async () => {
    await apiPosts.createPost('本文のみ')

    expect(http.post).toHaveBeenCalledWith('/posts', { content: '本文のみ', imageUrl: undefined })
  })

  it('updatePost: PUT /posts/{id} に本文を送る', async () => {
    await apiPosts.updatePost(5, '修正後')

    expect(http.put).toHaveBeenCalledWith('/posts/5', { content: '修正後' })
  })

  it('deletePost: DELETE /posts/{id}', async () => {
    const res = await apiPosts.deletePost(5)

    expect(http.delete).toHaveBeenCalledWith('/posts/5')
    expect(res).toBeUndefined()
  })
})

describe('apiComments', () => {
  it('getComments: GET /posts/{postId}/comments', async () => {
    await apiComments.getComments(7, 1, 20)

    expect(http.get).toHaveBeenCalledWith('/posts/7/comments', { params: { page: 1, size: 20 } })
  })

  it('createComment: POST /posts/{postId}/comments', async () => {
    const res = await apiComments.createComment(7, '応援してます')

    expect(http.post).toHaveBeenCalledWith('/posts/7/comments', { content: '応援してます' })
    expect(res).toEqual({ ok: true })
  })

  it('deleteComment: DELETE /posts/{postId}/comments/{commentId}', async () => {
    await apiComments.deleteComment(7, 9)

    expect(http.delete).toHaveBeenCalledWith('/posts/7/comments/9')
  })
})

describe('apiLikes', () => {
  it('like: POST /posts/{id}/likes', async () => {
    await apiLikes.like(3)

    expect(http.post).toHaveBeenCalledWith('/posts/3/likes')
  })

  it('unlike: DELETE /posts/{id}/likes', async () => {
    const res = await apiLikes.unlike(3)

    expect(http.delete).toHaveBeenCalledWith('/posts/3/likes')
    expect(res).toEqual({ ok: true })
  })
})

describe('apiUsers', () => {
  it('getProfile / getUserPosts', async () => {
    await apiUsers.getProfile('taro')
    await apiUsers.getUserPosts('taro', 1, 20)

    expect(http.get).toHaveBeenCalledWith('/users/taro')
    expect(http.get).toHaveBeenCalledWith('/users/taro/posts', { params: { page: 1, size: 20 } })
  })

  it('updateProfile: PUT /users/me', async () => {
    await apiUsers.updateProfile({ displayName: '新名', bio: '自己紹介' })

    expect(http.put).toHaveBeenCalledWith('/users/me', { displayName: '新名', bio: '自己紹介' })
  })

  it('updateAvatar: PUT /users/me/avatar', async () => {
    await apiUsers.updateAvatar('https://example.com/a.png')

    expect(http.put).toHaveBeenCalledWith('/users/me/avatar', { profileImageUrl: 'https://example.com/a.png' })
  })

  it('follow / unfollow', async () => {
    await apiUsers.follow('hanako')
    await apiUsers.unfollow('hanako')

    expect(http.post).toHaveBeenCalledWith('/users/hanako/follow')
    expect(http.delete).toHaveBeenCalledWith('/users/hanako/follow')
  })

  it('getFollowing / getFollowers', async () => {
    await apiUsers.getFollowing('taro')
    await apiUsers.getFollowers('taro')

    expect(http.get).toHaveBeenCalledWith('/users/taro/following')
    expect(http.get).toHaveBeenCalledWith('/users/taro/followers')
  })

  it('search: q をクエリに付けて GET /users/search', async () => {
    await apiUsers.search('han')

    expect(http.get).toHaveBeenCalledWith('/users/search', { params: { q: 'han' } })
  })
})

describe('upload', () => {
  const file = new File(['x'], 'photo.png', { type: 'image/png' })

  it('getPresignedUrl: ファイル名・MIME タイプ・保存先を POST /upload/presign', async () => {
    http.post.mockResolvedValue({ data: { uploadUrl: 'https://s3/upload', imageUrl: 'https://s3/image' } })

    const res = await getPresignedUrl(file, 'avatars')

    expect(http.post).toHaveBeenCalledWith('/upload/presign', {
      fileName: 'photo.png',
      contentType: 'image/png',
      folder: 'avatars',
    })
    expect(res).toEqual({ uploadUrl: 'https://s3/upload', imageUrl: 'https://s3/image' })
  })

  it('uploadToS3: 署名付き URL にファイルを PUT する（認証ヘッダーは付けず Content-Type のみ）', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response(null, { status: 200 }))

    await uploadToS3('https://s3/upload', file)

    expect(fetchMock).toHaveBeenCalledWith('https://s3/upload', {
      method: 'PUT',
      headers: { 'Content-Type': 'image/png' },
      body: file,
    })
  })
})
