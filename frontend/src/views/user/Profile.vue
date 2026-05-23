<template>
  <el-row :gutter="20">
    <el-col :span="8">
      <el-card>
        <div class="profile-avatar">
          <el-upload action="/api/file/avatar" :headers="uploadHeaders" :show-file-list="false"
                     accept="image/*" :on-success="handleAvatarSuccess">
            <el-avatar :size="80" :src="userInfo?.avatar || ''" class="avatar-img">
              <el-icon size="30"><User /></el-icon>
            </el-avatar>
            <div class="avatar-tip">点击更换头像</div>
          </el-upload>
          <h3>{{ userInfo?.realName }}</h3>
          <p>{{ userInfo?.username }}</p>
        </div>
      </el-card>
    </el-col>
    <el-col :span="16">
      <el-card>
        <template #header><span>个人资料</span></template>
        <el-form :model="form" label-width="90px">
          <el-form-item label="真实姓名"><el-input v-model="form.realName" /></el-form-item>
          <el-form-item label="手机号码"><el-input v-model="form.phone" /></el-form-item>
          <el-form-item>
            <el-button type="primary" @click="saveProfile" :loading="saving">保存修改</el-button>
          </el-form-item>
        </el-form>
        <el-divider />
        <el-form label-width="90px">
          <el-form-item label="原密码"><el-input v-model="pwdForm.oldPassword" type="password" show-password /></el-form-item>
          <el-form-item label="新密码"><el-input v-model="pwdForm.newPassword" type="password" show-password /></el-form-item>
          <el-form-item>
            <el-button @click="changePassword" :loading="changingPwd">修改密码</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import { userApi } from '@/api/user'
import { authApi } from '@/api/auth'

const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo)
const saving = ref(false)
const changingPwd = ref(false)
const form = reactive({ realName: '', phone: '' })
const pwdForm = reactive({ oldPassword: '', newPassword: '' })
const uploadHeaders = computed(() => ({ Authorization: `Bearer ${userStore.token}` }))

async function loadProfile() {
  const data: any = await userApi.getProfile()
  form.realName = data.realName || ''
  form.phone = data.phone || ''
}

async function saveProfile() {
  saving.value = true
  try {
    await userApi.updateProfile(form)
    ElMessage.success('保存成功')
    loadProfile()
  } finally { saving.value = false }
}

async function changePassword() {
  if (!pwdForm.newPassword || pwdForm.newPassword.length < 6) {
    return ElMessage.warning('新密码不能少于6位')
  }
  changingPwd.value = true
  try {
    await authApi.changePassword(pwdForm)
    ElMessage.success('密码修改成功，请重新登录')
    pwdForm.oldPassword = ''
    pwdForm.newPassword = ''
  } finally { changingPwd.value = false }
}

function handleAvatarSuccess(response: any) {
  if (response.code === 200) {
    userStore.updateAvatar(response.data)
    ElMessage.success('头像上传成功')
  }
}

onMounted(loadProfile)
</script>

<style scoped>
.profile-avatar { text-align: center; padding: 20px 0; cursor: pointer; }
.profile-avatar h3 { margin: 12px 0 4px; }
.profile-avatar p { color: #909399; font-size: 14px; }
.avatar-tip { font-size: 12px; color: #909399; margin-top: 8px; }
</style>
