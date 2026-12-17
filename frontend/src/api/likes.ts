import { axiosInstance } from './axiosInstance'
import type { LikeResponse } from '../types/post'

export const apiLikes = {
  async like(postId: number): Promise<LikeResponse> {
    const res = await axiosInstance.post<LikeResponse>(`/posts/${postId}/likes`)
    return res.data
  },

  async unlike(postId: number): Promise<LikeResponse> {
    const res = await axiosInstance.delete<LikeResponse>(`/posts/${postId}/likes`)
    return res.data
  },
}
