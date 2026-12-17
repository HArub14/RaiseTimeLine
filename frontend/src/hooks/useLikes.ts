import { useMutation } from '@tanstack/react-query'
import { apiLikes } from '../api/likes'
import type { LikeResponse } from '../types/post'

export function useLikePost() {
  return useMutation<LikeResponse, Error, { postId: number; liked: boolean }>({
    mutationFn: ({ postId, liked }) =>
      liked ? apiLikes.like(postId) : apiLikes.unlike(postId),
  })
}
