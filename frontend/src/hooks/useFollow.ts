import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { apiUsers } from '../api/users'

export function useFollowing(username: string) {
  return useQuery({
    queryKey: ['following', username],
    queryFn: () => apiUsers.getFollowing(username),
    enabled: !!username,
  })
}

export function useFollowers(username: string) {
  return useQuery({
    queryKey: ['followers', username],
    queryFn: () => apiUsers.getFollowers(username),
    enabled: !!username,
  })
}

export function useFollowUser(username: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (following: boolean) =>
      following ? apiUsers.follow(username) : apiUsers.unfollow(username),
    onSuccess: (data) => {
      qc.setQueryData(['profile', username], (old: any) =>
        old ? { ...old, isFollowing: data.isFollowing, followerCount: data.followerCount } : old
      )
    },
  })
}
