import { useQuery, useMutation, useQueryClient, useInfiniteQuery } from '@tanstack/react-query'
import { apiUsers } from '../api/users'
import type { UpdateProfileRequest } from '../types/user'

export function useProfile(username: string) {
  return useQuery({
    queryKey: ['profile', username],
    queryFn: () => apiUsers.getProfile(username),
    enabled: !!username,
  })
}

export function useUserPosts(username: string) {
  return useInfiniteQuery({
    queryKey: ['userPosts', username],
    queryFn: ({ pageParam = 0 }) => apiUsers.getUserPosts(username, pageParam as number, 20),
    initialPageParam: 0,
    getNextPageParam: (last) => last.hasNext ? last.page + 1 : undefined,
    enabled: !!username,
  })
}

export function useUpdateProfile() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (data: UpdateProfileRequest) => apiUsers.updateProfile(data),
    onSuccess: (updated) => {
      qc.setQueryData(['profile', updated.username], updated)
    },
  })
}
