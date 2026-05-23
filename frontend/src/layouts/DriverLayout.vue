<template>
  <div class="driver-layout">
    <el-header class="driver-header">
      <div class="header-brand">
        <el-icon size="22"><Van /></el-icon>
        <span>配送员工作台</span>
      </div>
      <el-menu mode="horizontal" :default-active="activeMenu" router :ellipsis="false">
        <el-menu-item index="/driver/tasks">我的任务</el-menu-item>
        <el-menu-item index="/driver/performance">业绩统计</el-menu-item>
        <el-menu-item index="/driver/profile">个人中心</el-menu-item>
      </el-menu>
      <div class="header-right">
        <el-switch
          v-model="isOnline"
          active-text="在线"
          inactive-text="离线"
          @change="toggleOnline"
        />
        <el-badge :value="notifyStore.unreadCount" :max="99" :hidden="notifyStore.unreadCount === 0">
          <el-icon size="20" style="cursor:pointer" @click="notifyDrawer = true"><Bell /></el-icon>
        </el-badge>
        <el-dropdown @command="handleCommand">
          <span class="user-avatar">
            <el-avatar :size="32" :src="userStore.userInfo?.avatar || ''" />
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-header>
    <main class="driver-main">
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

  <!-- 派单通知弹窗 -->
  <el-dialog
    v-model="dispatchDialogVisible"
    title="新派单任务"
    width="360px"
    :close-on-click-modal="false"
    :show-close="false"
    center
  >
    <div class="dispatch-dialog-content" v-if="dispatchNotify">
      <div class="dispatch-order-no">订单号：{{ dispatchNotify.relatedId }}</div>
      <div class="dispatch-content">{{ dispatchNotify.content }}</div>
      <div class="dispatch-countdown">
        <el-progress
          :percentage="countdownPct"
          :color="countdownPct > 50 ? '#409EFF' : '#F56C6C'"
          :stroke-width="8"
          :show-text="false"
        />
        <span class="countdown-text">{{ countdownSec }} 秒后自动关闭</span>
      </div>
    </div>
    <template #footer>
      <el-button @click="declineDispatch">暂不接单</el-button>
      <el-button type="primary" @click="acceptDispatch">立即接单</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { computed, ref, watch, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useNotifyStore } from '@/store/notify'
import { authApi } from '@/api/auth'
import { userApi } from '@/api/user'
import { orderApi } from '@/api/order'
import { ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const notifyStore = useNotifyStore()
const notifyDrawer = ref(false)
const isOnline = ref(false)
const activeMenu = computed(() => route.path)
let locationTimer: number | null = null
let locationFailCount = 0

// 派单通知弹窗
const dispatchDialogVisible = ref(false)
const dispatchNotify = ref<any>(null)
const countdownSec = ref(30)
const countdownPct = ref(100)
let countdownTimer: number | null = null

function isDispatchNotify(n: any) {
  return n && n.title && (n.title.includes('新派单') || n.title.includes('待接单')) && n.relatedId
}

function openDispatchDialog(notify: any) {
  dispatchNotify.value = notify
  countdownSec.value = 30
  countdownPct.value = 100
  dispatchDialogVisible.value = true
  if (countdownTimer) clearInterval(countdownTimer)
  countdownTimer = window.setInterval(() => {
    countdownSec.value--
    countdownPct.value = Math.round((countdownSec.value / 30) * 100)
    if (countdownSec.value <= 0) {
      clearInterval(countdownTimer!)
      countdownTimer = null
      dispatchDialogVisible.value = false
      if (dispatchNotify.value?.relatedId) {
        orderApi.reject(dispatchNotify.value.relatedId, '超时未响应').catch(() => {})
      }
    }
  }, 1000)
}

async function declineDispatch() {
  if (countdownTimer) { clearInterval(countdownTimer); countdownTimer = null }
  dispatchDialogVisible.value = false
  if (dispatchNotify.value?.relatedId) {
    try {
      await orderApi.reject(dispatchNotify.value.relatedId, '配送员拒绝接单')
      ElMessage.info('已拒单，系统将重新安排配送员')
    } catch {
      // 拒单失败（如订单已被其他人接走）静默处理
    }
  }
}

async function acceptDispatch() {
  if (!dispatchNotify.value?.relatedId) return
  declineDispatch()
  try {
    await orderApi.accept(dispatchNotify.value.relatedId)
    ElMessage.success('接单成功！请尽快前往取件')
    router.push(`/driver/orders/${dispatchNotify.value.relatedId}`)
  } catch {
    ElMessage.error('接单失败，请在任务列表中手动接单')
  }
}

watch(() => notifyStore.notifications.length, () => {
  const latest = notifyStore.notifications[0]
  if (isDispatchNotify(latest) && !dispatchDialogVisible.value) {
    openDispatchDialog(latest)
  }
})

onMounted(async () => {
  try {
    const [profile, notifyList]: any[] = await Promise.all([
      userApi.getDriverProfile(),
      orderApi.notifications()
    ])
    isOnline.value = profile.onlineStatus === 1
    if (isOnline.value) startLocationReport()
    notifyStore.setNotifications(notifyList || [])
  } catch {
    // 静默失败，保持默认离线
  }
})

async function toggleOnline(val: boolean) {
  await userApi.toggleOnline(val ? 1 : 0)
  ElMessage.success(val ? '已切换为在线状态' : '已切换为离线状态')
  if (val) startLocationReport()
  else stopLocationReport()
}

function startLocationReport() {
  if (!navigator.geolocation) return
  locationFailCount = 0
  locationTimer = window.setInterval(() => {
    navigator.geolocation.getCurrentPosition(
      pos => {
        userApi.reportLocation({
          lat: pos.coords.latitude,
          lng: pos.coords.longitude
        }).then(() => {
          locationFailCount = 0
        }).catch(() => {
          locationFailCount++
          if (locationFailCount >= 3) {
            ElMessage.warning('位置上报失败，请检查网络连接')
            locationFailCount = 0
          }
        })
      },
      () => {
        locationFailCount++
        if (locationFailCount >= 3) {
          ElMessage.warning('无法获取GPS位置，请检查定位权限')
          locationFailCount = 0
        }
      }
    )
  }, 30000)
}

function stopLocationReport() {
  if (locationTimer) clearInterval(locationTimer)
}

async function handleCommand(cmd: string) {
  if (cmd === 'logout') {
    stopLocationReport()
    await authApi.logout()
    userStore.logout()
    router.push('/login')
  }
}

onUnmounted(() => {
  stopLocationReport()
  if (countdownTimer) clearInterval(countdownTimer)
})
</script>

<style scoped>
.driver-layout { min-height: 100vh; background: #f5f7fa; }
.driver-header {
  background: #fff; border-bottom: 1px solid #e8e8e8;
  display: flex; align-items: center; padding: 0 30px;
  height: 60px; position: sticky; top: 0; z-index: 100;
}
.header-brand {
  display: flex; align-items: center; gap: 8px; font-size: 16px;
  font-weight: bold; color: #409EFF; white-space: nowrap; margin-right: 30px;
}
.header-right {
  margin-left: auto; display: flex; align-items: center; gap: 20px;
}
.user-avatar { cursor: pointer; }
.driver-main { padding: 20px 30px; }
.notify-item { padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.notify-title { font-weight: 500; margin-bottom: 4px; }
.notify-content { font-size: 13px; color: #909399; }
.dispatch-dialog-content { padding: 8px 0; }
.dispatch-order-no { font-size: 13px; color: #909399; margin-bottom: 8px; }
.dispatch-content { font-size: 14px; color: #303133; line-height: 1.6; margin-bottom: 16px; }
.dispatch-countdown { display: flex; flex-direction: column; gap: 6px; }
.countdown-text { font-size: 12px; color: #909399; text-align: center; }
</style>
