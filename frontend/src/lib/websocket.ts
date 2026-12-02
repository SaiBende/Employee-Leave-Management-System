import { Client, type IMessage, type StompSubscription } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { api } from '@/api/client'

/**
 * Small WebSocket/STOMP client wrapper for learning + app use.
 *
 * Flow:
 * 1. Browser asks our backend for a WS token: GET /api/auth/ws-token (authenticated by cookie session).
 * 2. We open SockJS/WebSocket connection to /ws.
 * 3. On STOMP CONNECT, we send Authorization: Bearer <token> in connect headers.
 * 4. Server's WebSocketAuthChannelInterceptor validates token and sets Principal.
 * 5. We subscribe to /user/queue/notifications. Spring resolves /user to the authenticated Principal.
 * 6. When backend calls convertAndSendToUser(email, "/queue/notifications", payload), we receive it here.
 */

export type NotificationWsPayload = {
  type: 'NOTIFICATION_CREATED' | 'UNREAD_COUNT'
  notification?: unknown
  unreadCount?: number
}

type Listener = (payload: NotificationWsPayload) => void

class NotificationSocket {
  private client: Client | null = null
  private subscription: StompSubscription | null = null
  private listeners = new Set<Listener>()
  private connectPromise: Promise<void> | null = null

  subscribe(listener: Listener) {
    this.listeners.add(listener)
    void this.ensureConnected()
    return () => {
      this.listeners.delete(listener)
      if (this.listeners.size === 0) this.disconnect()
    }
  }

  private async ensureConnected() {
    if (this.client?.connected || this.connectPromise) return this.connectPromise
    this.connectPromise = this.connect()
    try {
      await this.connectPromise
    } finally {
      this.connectPromise = null
    }
  }

  private async connect() {
    // Fetch JWT to authenticate the STOMP CONNECT frame.
    const res = await api.get<{ data: { token: string } }>('/auth/ws-token')
    const token = res.data.token

    const client = new Client({
      // SockJS gives us fallback transports; good for dev/proxies.
      webSocketFactory: () => new SockJS('/ws'),
      connectHeaders: {
        Authorization: `Bearer ${token}`,
      },
      reconnectDelay: 5000, // auto-reconnect on disconnect
      debug: () => {}, // set to console.log for learning/debugging
      onConnect: () => {
        this.subscription?.unsubscribe()
        this.subscription = client.subscribe('/user/queue/notifications', (msg: IMessage) => {
          try {
            const payload = JSON.parse(msg.body) as NotificationWsPayload
            this.listeners.forEach((l) => l(payload))
          } catch {
            // ignore malformed messages
          }
        })
      },
      onStompError: () => {
        // broker reported error frame; reconnectDelay will handle retry
      },
      onWebSocketClose: () => {
        this.subscription = null
      },
    })

    this.client = client
    client.activate()
  }

  disconnect() {
    this.subscription?.unsubscribe()
    this.subscription = null
    const client = this.client
    this.client = null
    if (client?.active) void client.deactivate()
  }
}

export const notificationSocket = new NotificationSocket()
