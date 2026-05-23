<template>
  <el-container class="admin-layout">
    <el-aside :width="collapsed ? '64px' : '220px'" class="sidebar">
      <div class="logo" @click="router.push('/admin/dashboard')">
        <el-icon size="24"><Van /></el-icon>
        <span v-show="!collapsed" class="logo-text">物流管理系统</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="collapsed"
        :collapse-transition="false"
        router
        background-color="#001529"
        text-color="#a6adb4"
        active-text-color="#ffffff"
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <template #title>数据总览</template>
        </el-menu-item>
        <el-sub-menu index="user">
          <template #title>
            <el-icon><User /></el-icon>
            <span>用户管理</span>
          </template>
          <el-menu-item index="/admin/users">普通用户</el-menu-item>
          <el-menu-item index="/admin/drivers">配送员</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/admin/orders">
          <el-icon><List /></el-icon>
          <template #title>订单管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/dispatch">
          <el-icon><Position /></el-icon>
          <template #title>智能派单</template>
        </el-menu-item>
        <el-sub-menu index="warehouse">
          <template #title>
            <el-icon><OfficeBuilding /></el-icon>
            <span>仓储管理</span>
          </template>
          <el-menu-item index="/admin/warehouses">仓库管理</el-menu-item>
        </el-sub-menu>
        <el-menu-item index="/admin/vehicles">
          <el-icon><Van /></el-icon>
          <template #title>车辆管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/anomalies">
          <el-icon><Warning /></el-icon>
          <template #title>异常管理</template>
        </el-menu-item>
        <el-menu-item index="/admin/statistics">
          <el-icon><TrendCharts /></el-icon>
          <template #title>统计报表</template>
        </el-menu-item>
        <el-menu-item index="/admin/system">
          <el-icon><Setting /></el-icon>
          <template #title>系统配置</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-icon size="20" class="collapse-btn" @click="collapsed = !collapsed">
            <component :is="collapsed ? 'Expand' : 'Fold'" />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/admin/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item>{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-badge :value="notifyStore.unreadCount" :max="99" :hidden="notifyStore.unreadCount === 0">
            <el-icon size="20" style="cursor:pointer" @click="notifyDrawer = true"><Bell /></el-icon>
          </el-badge>
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="32" :src="userStore.userInfo?.avatar || ''" />
              <span style="margin-left:8px">{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="password">修改密码</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>

  <!-- 消息通知抽屉 -->
  <el-drawer v-model="notifyDrawer" title="消息通知" direction="rtl" size="380px">
    <div v-for="n in notifyStore.notifications" :key="n.id" class="notify-item">
      <div class="notify-title">{{ n.title }}</div>
      <div class="notify-content">{{ n.content }}</div>
    </div>
    <el-empty v-if="!notifyStore.notifications.length" description="暂无通知" />
  </el-drawer>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { useNotifyStore } from '@/store/notify'
import { authApi } from '@/api/auth'
import { orderApi } from '@/api/order'
import { ElMessageBox, ElMessage } from 'element-plus'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const notifyStore = useNotifyStore()
const collapsed = ref(false)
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

const titleMap: Record<string, string> = {
  '/admin/dashboard': '数据总览',
  '/admin/users': '普通用户',
  '/admin/drivers': '配送员管理',
  '/admin/orders': '订单管理',
  '/admin/dispatch': '智能派单',
  '/admin/warehouses': '仓库管理',
  '/admin/vehicles': '车辆管理',
  '/admin/anomalies': '异常管理',
  '/admin/statistics': '统计报表',
  '/admin/system': '系统配置'
}
const currentTitle = computed(() => titleMap[route.path] || '管理后台')

async function handleCommand(cmd: string) {
  if (cmd === 'logout') {
    await ElMessageBox.confirm('确认退出登录？', '提示', { type: 'warning' })
    await authApi.logout()
    userStore.logout()
    router.push('/login')
  } else if (cmd === 'password') {
    ElMessage.info('请在个人中心修改密码')
  }
}
</script>

<style scoped>
.admin-layout { height: 100vh; }
.sidebar { background: #001529; transition: width 0.3s; overflow: hidden; }
.logo {
  height: 60px; display: flex; align-items: center; padding: 0 20px;
  color: #fff; cursor: pointer; gap: 10px; overflow: hidden; white-space: nowrap;
}
.logo-text { font-size: 16px; font-weight: bold; }
.header {
  background: #fff; border-bottom: 1px solid #e8e8e8;
  display: flex; align-items: center; justify-content: space-between;
  padding: 0 20px; height: 60px;
}
.header-left { display: flex; align-items: center; gap: 16px; }
.header-right { display: flex; align-items: center; gap: 20px; }
.collapse-btn { cursor: pointer; color: #606266; }
.user-info { display: flex; align-items: center; cursor: pointer; }
.main-content { background: #f5f7fa; padding: 20px; overflow-y: auto; }
.notify-item { padding: 12px 0; border-bottom: 1px solid #f0f0f0; }
.notify-title { font-weight: 500; margin-bottom: 4px; }
.notify-content { font-size: 13px; color: #909399; }
</style>
