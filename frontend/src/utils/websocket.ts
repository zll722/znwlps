import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import { useNotifyStore } from '@/store/notify'
import { useUserStore } from '@/store/user'

let stompClient: Client | null = null

export function connectWebSocket() {
  const userStore = useUserStore()
  const notifyStore = useNotifyStore()
  if (!userStore.token) return

  stompClient = new Client({
    webSocketFactory: () => new SockJS('/ws'),
    connectHeaders: {
      Authorization: `Bearer ${userStore.token}`
    },
    reconnectDelay: 5000,
    /** 超过 10 次仍无法连接则停止，避免无限重连消耗资源 */
    maxReconnectAttempts: 10,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      console.log('WebSocket已连接')
      // 订阅个人通知
      stompClient?.subscribe(`/user/queue/notify`, (msg) => {
        const notification = JSON.parse(msg.body)
        notifyStore.addNotification(notification)
      })
      // 所有用户订阅系统公告
      stompClient?.subscribe('/topic/announcement', (msg) => {
        const ann = JSON.parse(msg.body)
        notifyStore.addNotification(ann)
      })
      // 管理员订阅全局告警
      if (userStore.role === 'ROLE_ADMIN') {
        stompClient?.subscribe('/topic/admin/alert', (msg) => {
          const alert = JSON.parse(msg.body)
          notifyStore.addAlert(alert)
        })
      }
    },
    onDisconnect: () => console.log('WebSocket已断开'),
    onStompError: (frame) => console.error('WebSocket错误:', frame.command, frame.headers['message']),
    onWebSocketError: (evt) => console.error('WebSocket连接异常:', evt)
  })

  stompClient.activate()
}

export function disconnectWebSocket() {
  stompClient?.deactivate()
  stompClient = null
}
