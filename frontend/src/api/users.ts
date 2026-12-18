import { axiosInstance } from './axiosInstance'
import type { UserProfile, FollowUser, FollowResponse, UpdateProfileRequest } from '../types/user'
import type { Post, PageResponse } from '../types/post'

export const apiUsers = {
  async getProfile(username: string): Promise<UserProfile> {
    const res = await axiosInstance.get<UserProfile>(`/users/${username}`)
    return res.data
  },

  async getUserPosts(username: string, page: number, size: number): Promise<PageResponse<Post>> {
    const res = await axiosInstance.get<PageResponse<Post>>(`/users/${username}/posts`, {
      params: { page, size },
    })
    return res.data
  },

  async updateProfile(data: UpdateProfileRequest): Promise<UserProfile> {
    const res = await axiosInstance.put<UserProfile>('/users/me', data)
    return res.data
  },

  async follow(username: string): Promise<FollowResponse> {
    const res = await axiosInstance.post<FollowResponse>(`/users/${username}/follow`)
    return res.data
  },

  async unfollow(username: string): Promise<FollowResponse> {
    const res = await axiosInstance.delete<FollowResponse>(`/users/${username}/follow`)
    return res.data
  },

  async getFollowing(username: string): Promise<FollowUser[]> {
    const res = await axiosInstance.get<FollowUser[]>(`/users/${username}/following`)
    return res.data
  },

  async getFollowers(username: string): Promise<FollowUser[]> {
    const res = await axiosInstance.get<FollowUser[]>(`/users/${username}/followers`)
    return res.data
  },

  async updateAvatar(profileImageUrl: string): Promise<UserProfile> {
    const res = await axiosInstance.put<UserProfile>('/users/me/avatar', { profileImageUrl })
    return res.data
  },

  async search(q: string): Promise<FollowUser[]> {
    const res = await axiosInstance.get<FollowUser[]>('/users/search', { params: { q } })
    return res.data
  },
}
