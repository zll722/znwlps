import { defineStore } from 'pinia'
import { ref } from 'vue'

export interface UserInfo {
  userId: number
  username: string
  realName: string
  avatar: string
  role: number
  roleName: string
}

function safeParseUserInfo(): UserInfo | null {
  try {
    const raw = localStorage.getItem('userInfo')
    return raw ? JSON.parse(raw) : null
  } catch {
    localStorage.removeItem('userInfo')
    return null
  }
}

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const role = ref(localStorage.getItem('role') || '')
  const userInfo = ref<UserInfo | null>(safeParseUserInfo())

  function setLoginInfo(data: { token: string; role: number; roleName: string; userId: number; username: string; realName: string; avatar: string }) {
    token.value = data.token
    role.value = data.roleName
    userInfo.value = {
      userId: data.userId,
      username: data.username,
      realName: data.realName,
      avatar: data.avatar,
      role: data.role,
      roleName: data.roleName
    }
    localStorage.setItem('token', data.token)
    localStorage.setItem('role', data.roleName)
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  function logout() {
    token.value = ''
    role.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('role')
    localStorage.removeItem('userInfo')
  }

  function updateAvatar(avatar: string) {
    if (userInfo.value) {
      userInfo.value.avatar = avatar
      localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    }
  }

  return { token, role, userInfo, setLoginInfo, logout, updateAvatar }
})
