import {
  useInfiniteQuery,
  useMutation,
  useQuery,
  useQueryClient,
} from '@tanstack/react-query'
import { apiPosts } from '../api/posts'

const PAGE_SIZE = 20

export function useTimeline() {
  return useInfiniteQuery({
    queryKey: ['timeline'],
    queryFn: ({ pageParam }) => apiPosts.getTimeline(pageParam as number, PAGE_SIZE),
    initialPageParam: 0,
    getNextPageParam: (lastPage) =>
      lastPage.hasNext ? lastPage.page + 1 : undefined,
    refetchInterval: false,
    refetchOnWindowFocus: false,
  })
}

export function useLatestPostId() {
  return useQuery({
    queryKey: ['latestPostId'],
    queryFn: async () => {
      const page = await apiPosts.getTimeline(0, 1)
      return page.content[0]?.id ?? null
    },
    refetchInterval: 60_000,
    refetchOnWindowFocus: false,
  })
}

export function useCreatePost(onSuccess?: () => void) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ content, imageUrl }: { content: string; imageUrl?: string | null }) =>
      apiPosts.createPost(content, imageUrl),
    onSuccess: () => {
      queryClient.resetQueries({ queryKey: ['timeline'] })
      onSuccess?.()
    },
  })
}

export function useUpdatePost() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, content }: { id: number; content: string }) =>
      apiPosts.updatePost(id, content),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['timeline'] })
      // プロフィール画面の投稿一覧も更新する
      queryClient.invalidateQueries({ queryKey: ['userPosts'] })
    },
  })
}

export function useDeletePost() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => apiPosts.deletePost(id),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['timeline'] })
      // プロフィール画面の投稿一覧も更新する
      queryClient.invalidateQueries({ queryKey: ['userPosts'] })
    },
  })
}
