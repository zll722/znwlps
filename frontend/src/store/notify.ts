import { defineStore } from 'pinia'
import { ref } from 'vue'
import { ElNotification } from 'element-plus'

export const useNotifyStore = defineStore('notify', () => {
  const notifications = ref<any[]>([])
  const alerts = ref<any[]>([])
  const unreadCount = ref(0)

  /**
   * 从接口静默加载历史通知，不弹出提示
   * @param list - 接口返回的通知列表
   */
  function setNotifications(list: any[]) {
    notifications.value = list
    unreadCount.value = list.filter((n: any) => n.isRead === 0).length
  }

  function addNotification(notification: any) {
    notifications.value.unshift(notification)
    unreadCount.value++
    ElNotification({
      title: notification.title,
      message: notification.content,
      type: 'info',
      duration: 4000
    })
  }

  function addAlert(alert: any) {
    alerts.value.unshift(alert)
    ElNotification({
      title: '⚠️ ' + alert.title,
      message: alert.content,
      type: 'warning',
      duration: alert.urgent ? 0 : 6000
    })
  }

  function clearUnread() {
    unreadCount.value = 0
  }

  return { notifications, alerts, unreadCount, setNotifications, addNotification, addAlert, clearUnread }
})
