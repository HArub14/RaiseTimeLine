export interface Post {
  id: number
  content: string
  createdAt: string
  updatedAt: string
  edited: boolean
  imageUrl: string | null
  authorId: number
  authorUsername: string
  authorDisplayName: string
  authorProfileImageUrl: string | null
  commentCount: number
  likeCount: number
  likedByMe: boolean
}

export interface Comment {
  id: number
  content: string
  createdAt: string
  authorId: number
  authorUsername: string
  authorDisplayName: string
  authorProfileImageUrl: string | null
}

export interface LikeResponse {
  likeCount: number
  likedByMe: boolean
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  hasNext: boolean
}
