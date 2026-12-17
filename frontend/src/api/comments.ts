import { axiosInstance } from './axiosInstance'
import type { Comment, PageResponse } from '../types/post'

export const apiComments = {
  async getComments(postId: number, page: number, size: number): Promise<PageResponse<Comment>> {
    const res = await axiosInstance.get<PageResponse<Comment>>(`/posts/${postId}/comments`, {
      params: { page, size },
    })
    return res.data
  },

  async createComment(postId: number, content: string): Promise<Comment> {
    const res = await axiosInstance.post<Comment>(`/posts/${postId}/comments`, { content })
    return res.data
  },

  async deleteComment(postId: number, commentId: number): Promise<void> {
    await axiosInstance.delete(`/posts/${postId}/comments/${commentId}`)
  },
}
