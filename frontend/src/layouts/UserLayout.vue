<template>
  <div class="user-layout">
    <el-header class="user-header">
      <div class="header-brand" @click="router.push('/user/home')">
        <el-icon size="22"><Van /></el-icon>
        <span>快速物流</span>
      </div>
      <el-menu mode="horizontal" :default-active="activeMenu" router :ellipsis="false">
        <el-menu-item index="/user/home">首页</el-menu-item>
        <el-menu-item index="/user/place-order">寄件</el-menu-item>
        <el-menu-item index="/user/orders">我的订单</el-menu-item>
        <el-menu-item index="/user/addresses">地址管理</el-menu-item>
      </el-menu>
      <div class="header-right">
        <el-badge :value="notifyStore.unreadCount" :max="99" :hidden="notifyStore.unreadCount === 0">
          <el-icon size="20" style="cursor:pointer" @click="notifyDrawer = true"><Bell /></el-icon>
        </el-badge>
        <el-dropdown @command="handleCommand">
          <span class="user-avatar">
            <el-avatar :size="32" :src="userStore.userInfo?.avatar || ''" />
            <span>{{ userStore.userInfo?.realName }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>
    <main class="user-main">
      <router-view />
    </main>
  </div>

  <el-drawer v-model="notifyDrawer" title="消息通知" direction="rtl" size="360px">
    <div v-for="n in notifyStore.notifications" :key="n.id" class="notify-item">
      <div class="notify-title">{{ n.title }}</div>
      <div class="notify-content">{{ n.content }}</div>
    </div>
    <el-empty v-if="!notifyStore.notifications.length" description="暂无消息" />
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useNotifyStore } from '@/store/notify'
import { authApi } from '@/api/auth'
import { orderApi } from '@/api/order'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const notifyStore = useNotifyStore()
const notifyDrawer = ref(false)
const activeMenu = computed(() => route.path)

onMounted(async () => {
  try {
    const res: any = await orderApi.notifications()
    notifyStore.setNotifications(res || [])
  } catch {
    // 静默失败
  }
})

async function handleCommand(cmd: string) {
  if (cmd === 'logout') {
    await authApi.logout()
    userStore.logout()
    router.push('/login')
  } else if (cmd === 'profile') {
    router.push('/user/profile')
  }
}
</script>

<style scoped>
.user-layout { min-height: 100vh; background: #f5f7fa; }
.user-header {
  background: #fff; border-bottom: 1px solid #e8e8e8;
  display: flex; align-items: center; padding: 0 40px;
  height: 60px; position: sticky; top: 0; z-index: 100;
  box-shadow: 0 2px 8px rgba(0,0,0,0.06);
}
.header-brand {
  display: flex; align-items: center; gap: 8px; font-size: 18px;
  font-weight: bold; color: #409EFF; cursor: pointer; white-space: nowrap; margin-right: 30px;
}
.header-right {
  margin-left: auto; display: flex; align-items: center; gap: 20px;
}
.user-avatar { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.user-main { padding: 20px 40px; max-width: 1200px; margin: 0 auto; }
.notify-item { padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.notify-title { font-weight: 500; margin-bottom: 4px; }
.notify-content { font-size: 13px; color: #909399; }
</style>
