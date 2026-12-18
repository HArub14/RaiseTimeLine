import { axiosInstance } from './axiosInstance'
import type { Post, PageResponse } from '../types/post'

export const apiPosts = {
  async getTimeline(page: number, size: number): Promise<PageResponse<Post>> {
    const res = await axiosInstance.get<PageResponse<Post>>('/posts', { params: { page, size } })
    return res.data
  },

  async getFollowingTimeline(page: number, size: number): Promise<PageResponse<Post>> {
    const res = await axiosInstance.get<PageResponse<Post>>('/posts/following', { params: { page, size } })
    return res.data
  },

  async createPost(content: string, imageUrl?: string | null): Promise<Post> {
    const res = await axiosInstance.post<Post>('/posts', { content, imageUrl })
    return res.data
  },

  async updatePost(id: number, content: string): Promise<Post> {
    const res = await axiosInstance.put<Post>(`/posts/${id}`, { content })
    return res.data
  },

  async deletePost(id: number): Promise<void> {
    await axiosInstance.delete(`/posts/${id}`)
  },
}
