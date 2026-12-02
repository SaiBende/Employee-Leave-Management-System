import { useEffect, useRef } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { useAuth } from '@/context/AuthContext'
import { notificationKeys } from '@/hooks/use-notifications'
import { notificationSocket, type NotificationWsPayload } from '@/lib/websocket'

function playNotificationSound() {
  // Simple beep using Web Audio API - no asset file needed.
  // Browsers may block audio until user has interacted with the page.
  try {
    const Ctx = window.AudioContext || (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext
    if (!Ctx) return
    const ctx = new Ctx()
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.type = 'sine'
    osc.frequency.value = 880
    gain.gain.value = 0.04
    osc.connect(gain)
    gain.connect(ctx.destination)
    osc.start()
    gain.gain.exponentialRampToValueAtTime(0.00001, ctx.currentTime + 0.25)
    osc.stop(ctx.currentTime + 0.25)
    osc.onended = () => { void ctx.close() }
  } catch {
    // ignore audio failures (autoplay restrictions etc.)
  }
}

/**
 * Connects authenticated user to WebSocket notifications.
 * - Receives real-time events from /user/queue/notifications
 * - Updates React Query cache so bell/count/list update instantly
 * - Plays sound on new notification
 */
export function useNotificationSocket() {
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const lastUnreadRef = useRef<number | null>(null)
  const audioUnlockedRef = useRef(false)

  // Unlock audio after first user gesture (browser autoplay policy).
  useEffect(() => {
    const unlock = () => { audioUnlockedRef.current = true }
    window.addEventListener('pointerdown', unlock, { once: true })
    window.addEventListener('keydown', unlock, { once: true })
    return () => {
      window.removeEventListener('pointerdown', unlock)
      window.removeEventListener('keydown', unlock)
    }
  }, [])

  useEffect(() => {
    if (!user) return

    const unsubscribe = notificationSocket.subscribe((payload: NotificationWsPayload) => {
      if (payload.type === 'NOTIFICATION_CREATED') {
        // Optimistically update unread count cache for instant badge update.
        if (typeof payload.unreadCount === 'number') {
          queryClient.setQueryData(notificationKeys.unread, { success: true, message: 'Success', data: { count: payload.unreadCount } })
          const prev = lastUnreadRef.current
          lastUnreadRef.current = payload.unreadCount
          if (audioUnlockedRef.current && (prev === null || payload.unreadCount > prev)) {
            playNotificationSound()
          }
        }
        // Refresh list so dropdown shows the new notification.
        void queryClient.invalidateQueries({ queryKey: notificationKeys.list })
        void queryClient.invalidateQueries({ queryKey: notificationKeys.unread })
      }

      if (payload.type === 'UNREAD_COUNT' && typeof payload.unreadCount === 'number') {
        queryClient.setQueryData(notificationKeys.unread, { success: true, message: 'Success', data: { count: payload.unreadCount } })
        lastUnreadRef.current = payload.unreadCount
        void queryClient.invalidateQueries({ queryKey: notificationKeys.list })
      }
    })

    return unsubscribe
  }, [user, queryClient])
}
