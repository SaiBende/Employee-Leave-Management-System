import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { api } from '@/api/client'
import type { ApiResponse, Notification, PageResponse } from '@/types'

export const notificationKeys = {
  all: ['notifications'] as const,
  list: ['notifications', 'list'] as const,
  unread: ['notifications', 'unread-count'] as const,
}

export function useNotifications(page = 0, size = 20) {
  return useQuery({
    queryKey: [...notificationKeys.list, page, size],
    queryFn: () => api.get<ApiResponse<PageResponse<Notification>>>(`/notifications?page=${page}&size=${size}`),
    refetchInterval: 60000, // websocket pushes updates instantly; polling is fallback
  })
}

export function useUnreadNotificationCount() {
  return useQuery({
    queryKey: notificationKeys.unread,
    queryFn: () => api.get<ApiResponse<{ count: number }>>('/notifications/unread-count'),
    refetchInterval: 60000, // websocket pushes updates instantly; polling is fallback
  })
}

export function useMarkNotificationRead() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (id: number) => api.put(`/notifications/${id}/read`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationKeys.all })
    },
  })
}

export function useMarkAllNotificationsRead() {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => api.put('/notifications/read-all'),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: notificationKeys.all })
    },
  })
}
