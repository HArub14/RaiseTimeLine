export interface UserProfile {
  id: number
  username: string
  displayName: string
  bio: string | null
  profileImageUrl: string | null
  postCount: number
  followingCount: number
  followerCount: number
  isFollowing: boolean
  isMe: boolean
}

export interface FollowUser {
  id: number
  username: string
  displayName: string
  profileImageUrl: string | null
  isFollowing: boolean
}

export interface FollowResponse {
  isFollowing: boolean
  followerCount: number
}

export interface UpdateProfileRequest {
  displayName: string
  bio: string
}
