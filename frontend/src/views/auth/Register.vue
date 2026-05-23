<template>
  <div class="register-page">
    <div class="register-bg">
      <div class="register-box">
        <div class="register-header">
          <el-icon size="36" color="#409EFF"><Van /></el-icon>
          <h1>账号注册</h1>
        </div>

        <!-- 角色选择 -->
        <div class="role-tabs">
          <div
            class="role-tab"
            :class="{ active: form.role === 'USER' }"
            @click="form.role = 'USER'"
          >普通用户</div>
          <div
            class="role-tab"
            :class="{ active: form.role === 'DRIVER' }"
            @click="form.role = 'DRIVER'"
          >配送员</div>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-width="0" size="large">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="手机号（作为登录账号）" prefix-icon="Phone" />
          </el-form-item>
          <el-form-item prop="realName">
            <el-input v-model="form.realName" placeholder="真实姓名" prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="密码（6-20位）"
                      prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" placeholder="确认密码"
                      prefix-icon="Lock" show-password />
          </el-form-item>

          <!-- 配送员专属字段 -->
          <template v-if="form.role === 'DRIVER'">
            <el-form-item prop="idCard">
              <el-input v-model="form.idCard" placeholder="身份证号（必填）" prefix-icon="IdCard" />
            </el-form-item>
            <el-form-item prop="workArea">
              <el-input v-model="form.workArea" placeholder="工作区域，如：朝阳区（选填）" prefix-icon="Location" />
            </el-form-item>
          </template>

          <el-button type="primary" :loading="loading" class="register-btn" @click="handleRegister">
            立即注册
          </el-button>

          <div class="register-footer">
            <span>已有账号？</span>
            <el-link type="primary" @click="router.push('/login')">返回登录</el-link>
          </div>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { authApi } from '@/api/auth'

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  username: '',
  realName: '',
  password: '',
  confirmPassword: '',
  role: 'USER',
  idCard: '',
  workArea: ''
})

// 切换角色时清空配送员字段并重置校验
watch(() => form.role, () => {
  form.idCard = ''
  form.workArea = ''
  formRef.value?.clearValidate()
})

const validateConfirmPwd = (_: any, value: string, callback: any) => {
  if (value !== form.password) callback(new Error('两次密码不一致'))
  else callback()
}

const validateIdCard = (_: any, value: string, callback: any) => {
  if (form.role === 'DRIVER' && (!value || !value.trim())) {
    callback(new Error('身份证号不能为空'))
  } else {
    callback()
  }
}

const rules: FormRules = {
  username: [
    { required: true, message: '手机号不能为空', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '真实姓名不能为空', trigger: 'blur' }],
  password: [
    { required: true, message: '密码不能为空', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为6-20位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPwd, trigger: 'blur' }
  ],
  idCard: [{ validator: validateIdCard, trigger: 'blur' }]
}

async function handleRegister() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    await authApi.register({
      username: form.username,
      password: form.password,
      realName: form.realName,
      role: form.role,
      idCard: form.role === 'DRIVER' ? form.idCard : undefined,
      workArea: form.role === 'DRIVER' ? form.workArea : undefined
    })
    const tip = form.role === 'DRIVER' ? '注册成功！等待管理员审核后即可接单' : '注册成功！请登录'
    ElMessage.success(tip)
    router.push('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.register-page { height: 100vh; }
.register-bg {
  height: 100%; display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.register-box {
  background: #fff; border-radius: 16px; padding: 48px 40px;
  width: 420px; box-shadow: 0 20px 60px rgba(0,0,0,0.3);
}
.register-header { text-align: center; margin-bottom: 24px; }
.register-header h1 { font-size: 22px; font-weight: bold; color: #303133; margin: 12px 0; }

.role-tabs {
  display: flex; border: 1px solid #dcdfe6; border-radius: 8px;
  overflow: hidden; margin-bottom: 24px;
}
.role-tab {
  flex: 1; text-align: center; padding: 10px 0;
  font-size: 14px; cursor: pointer; color: #606266;
  transition: background 0.2s, color 0.2s;
}
.role-tab.active {
  background: #409eff; color: #fff; font-weight: 600;
}

.register-btn { width: 100%; height: 44px; font-size: 16px; margin-top: 8px; }
.register-footer { text-align: center; margin-top: 16px; font-size: 14px; }
</style>
