<template>
  <div class="login-page">
    <div class="login-left">
      <div class="brand">
        <el-icon size="48" color="#fff"><Van /></el-icon>
        <h1>智能物流配送系统</h1>
        <p>高效 · 智能 · 可靠</p>
      </div>
      <div class="features">
        <div class="feat-item" v-for="feat in features" :key="feat.title">
          <el-icon size="20" color="rgba(255,255,255,0.9)"><component :is="feat.icon" /></el-icon>
          <div>
            <div class="feat-title">{{ feat.title }}</div>
            <div class="feat-desc">{{ feat.desc }}</div>
          </div>
        </div>
      </div>
    </div>

    <div class="login-right">
      <div class="login-box">
        <div class="login-title">欢迎登录</div>
        <div class="login-subtitle">请选择身份并输入账号信息</div>

        <div class="role-tabs">
          <div
            v-for="role in roles"
            :key="role.value"
            class="role-tab"
            :class="{ active: loginRole === role.value }"
            @click="loginRole = role.value"
          >
            <el-icon><component :is="role.icon" /></el-icon>
            {{ role.label }}
          </div>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" style="margin-top:24px">
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="请输入用户名"
              prefix-icon="User"
              clearable
            />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              prefix-icon="Lock"
              show-password
              @keyup.enter="handleLogin"
            />
          </el-form-item>

          <el-button
            type="primary"
            :loading="loading"
            class="login-btn"
            @click="handleLogin"
          >
            登 录
          </el-button>

          <div class="login-footer">
            <span>还没有账号？</span>
            <el-link type="primary" @click="router.push('/register')">立即注册</el-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { authApi } from '@/api/auth'
import { useUserStore } from '@/store/user'
import { connectWebSocket } from '@/utils/websocket'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)
const loginRole = ref('user')

const roles = [
  { label: '普通用户', value: 'user', icon: 'User' },
  { label: '配送员', value: 'driver', icon: 'Van' },
  { label: '管理员', value: 'admin', icon: 'Setting' }
]

const features = [
  { icon: 'Lightning', title: '智能派单', desc: 'AI 驱动，自动匹配最优配送员' },
  { icon: 'Location', title: '实时追踪', desc: '全程 GPS 定位，掌握包裹动态' },
  { icon: 'DataAnalysis', title: '数据分析', desc: '多维报表，运营效率一目了然' }
]

const form = reactive({ username: '', password: '' })
const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  await formRef.value?.validate()
  loading.value = true
  try {
    const data: any = await authApi.login({ ...form, role: loginRole.value })
    userStore.setLoginInfo(data)
    connectWebSocket()

    const roleMap: Record<string, string> = {
      ROLE_ADMIN: '/admin/dashboard',
      ROLE_USER: '/user/home',
      ROLE_DRIVER: '/driver/tasks'
    }
    ElMessage.success('登录成功！')
    router.push(roleMap[data.roleName] || '/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  height: 100vh;
  display: flex;
}

.login-left {
  flex: 1;
  background: linear-gradient(145deg, #1a56db 0%, #3b82f6 60%, #60a5fa 100%);
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 60px 56px;
  color: #fff;
}

.brand h1 {
  font-size: 28px;
  font-weight: 700;
  margin: 16px 0 8px;
  color: #fff;
}

.brand p {
  font-size: 15px;
  opacity: 0.8;
  letter-spacing: 4px;
}

.features {
  margin-top: 60px;
  display: flex;
  flex-direction: column;
  gap: 28px;
}

.feat-item {
  display: flex;
  align-items: flex-start;
  gap: 14px;
}

.feat-title {
  font-size: 15px;
  font-weight: 600;
  color: #fff;
  margin-bottom: 4px;
}

.feat-desc {
  font-size: 13px;
  color: rgba(255,255,255,0.7);
}

.login-right {
  width: 480px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
}

.login-box {
  width: 380px;
  background: #fff;
  border-radius: 16px;
  padding: 44px 40px;
  box-shadow: 0 8px 40px rgba(0,0,0,0.1);
}

.login-title {
  font-size: 24px;
  font-weight: 700;
  color: #303133;
  margin-bottom: 6px;
}

.login-subtitle {
  font-size: 13px;
  color: #909399;
  margin-bottom: 28px;
}

.role-tabs {
  display: flex;
  gap: 8px;
  background: #f5f7fa;
  padding: 4px;
  border-radius: 8px;
}

.role-tab {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 8px 0;
  font-size: 13px;
  color: #606266;
  cursor: pointer;
  border-radius: 6px;
  transition: all 0.2s;
  user-select: none;
}

.role-tab.active {
  background: #fff;
  color: #409EFF;
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(0,0,0,0.08);
}

.role-tab:hover:not(.active) {
  color: #409EFF;
}

.login-btn {
  width: 100%;
  margin-top: 4px;
  height: 44px;
  font-size: 16px;
  letter-spacing: 2px;
}

.login-footer {
  text-align: center;
  margin-top: 16px;
  font-size: 14px;
  color: #606266;
}
</style>
