export interface Post {
  id: number
  content: string
  createdAt: string
  updatedAt: string
  edited: boolean
  authorId: number
  authorUsername: string
  authorDisplayName: string
  authorProfileImageUrl: string | null
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  hasNext: boolean
}
