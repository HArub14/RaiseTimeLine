import { useInfiniteQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { apiComments } from '../api/comments'

const PAGE_SIZE = 20

export function useComments(postId: number, enabled: boolean) {
  return useInfiniteQuery({
    queryKey: ['comments', postId],
    queryFn: ({ pageParam }) => apiComments.getComments(postId, pageParam as number, PAGE_SIZE),
    initialPageParam: 0,
    getNextPageParam: (lastPage) => (lastPage.hasNext ? lastPage.page + 1 : undefined),
    enabled,
    refetchOnWindowFocus: false,
  })
}

export function useCreateComment(postId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (content: string) => apiComments.createComment(postId, content),
    onSuccess: () => {
      queryClient.resetQueries({ queryKey: ['comments', postId] })
    },
  })
}

export function useDeleteComment(postId: number) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (commentId: number) => apiComments.deleteComment(postId, commentId),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['comments', postId] })
    },
  })
}
