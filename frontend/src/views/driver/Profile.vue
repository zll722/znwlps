<template>
  <el-row :gutter="20">
    <el-col :span="8">
      <el-card>
        <div class="profile-avatar">
          <el-avatar :size="80" :src="userStore.userInfo?.avatar || ''" />
          <h3>{{ userStore.userInfo?.realName }}</h3>
          <p>{{ userStore.userInfo?.username }}</p>
          <el-tag v-if="authStatus === 1" type="success" style="margin-top:8px">已实名认证</el-tag>
          <el-tag v-else-if="authStatus === 0" type="warning" style="margin-top:8px">认证待审核</el-tag>
          <el-tag v-else type="danger" style="margin-top:8px">未认证</el-tag>
        </div>
      </el-card>
    </el-col>
    <el-col :span="16">
      <el-card>
        <template #header>
          <el-tabs v-model="tab">
            <el-tab-pane label="个人资料" name="profile" />
            <el-tab-pane label="实名认证" name="auth" />
          </el-tabs>
        </template>

        <div v-if="tab === 'profile'">
          <el-form :model="form" label-width="90px">
            <el-form-item label="真实姓名"><el-input v-model="form.realName" /></el-form-item>
            <el-form-item label="手机号码"><el-input v-model="form.phone" /></el-form-item>
            <el-form-item label="服务区域"><el-input v-model="form.workArea" placeholder="如：北京市海淀区" /></el-form-item>
            <el-form-item>
              <el-button type="primary" @click="saveProfile">保存</el-button>
            </el-form-item>
          </el-form>
          <el-divider content-position="left">我的车辆</el-divider>
          <div v-if="myVehicle" class="vehicle-info">
            <el-descriptions :column="2" border size="small">
              <el-descriptions-item label="车牌号">{{ myVehicle.plateNo }}</el-descriptions-item>
              <el-descriptions-item label="车辆类型">{{ myVehicle.type }}</el-descriptions-item>
              <el-descriptions-item label="最大载重">{{ myVehicle.maxLoad }} kg</el-descriptions-item>
              <el-descriptions-item label="车辆状态">
                <el-tag :type="['success','primary','warning'][myVehicle.status]" size="small">
                  {{ ['空闲','配送中','维修中'][myVehicle.status] }}
                </el-tag>
              </el-descriptions-item>
              <el-descriptions-item v-if="myVehicle.remark" label="备注" :span="2">{{ myVehicle.remark }}</el-descriptions-item>
            </el-descriptions>
          </div>
          <el-empty v-else description="暂未绑定车辆，请联系管理员分配" :image-size="60" />

          <el-divider />
          <el-form label-width="90px">
            <el-form-item label="原密码"><el-input v-model="pwdForm.oldPassword" type="password" show-password /></el-form-item>
            <el-form-item label="新密码"><el-input v-model="pwdForm.newPassword" type="password" show-password /></el-form-item>
            <el-form-item>
              <el-button @click="changePassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </div>

        <div v-if="tab === 'auth'">
          <el-alert v-if="authStatus === 0" title="实名认证审核中，请耐心等待" type="warning" :closable="false" style="margin-bottom:16px" />
          <el-form :model="authForm" label-width="100px">
            <el-form-item label="真实姓名"><el-input v-model="authForm.realName" /></el-form-item>
            <el-form-item label="身份证号"><el-input v-model="authForm.idCard" /></el-form-item>
            <el-form-item label="身份证正面">
              <el-upload action="/api/file/upload" :data="{ dir: 'id-card' }"
                         :headers="uploadHeaders" :show-file-list="false"
                         accept="image/*" :on-success="(r: any) => authForm.idCardFront = r.data">
                <img v-if="authForm.idCardFront" :src="authForm.idCardFront" class="id-card-img" />
                <el-button v-else>上传身份证正面</el-button>
              </el-upload>
            </el-form-item>
            <el-form-item label="身份证背面">
              <el-upload action="/api/file/upload" :data="{ dir: 'id-card' }"
                         :headers="uploadHeaders" :show-file-list="false"
                         accept="image/*" :on-success="(r: any) => authForm.idCardBack = r.data">
                <img v-if="authForm.idCardBack" :src="authForm.idCardBack" class="id-card-img" />
                <el-button v-else>上传身份证背面</el-button>
              </el-upload>
            </el-form-item>
            <el-form-item label="服务区域"><el-input v-model="authForm.workArea" /></el-form-item>
            <el-form-item>
              <el-button type="primary" @click="submitAuth" :disabled="authStatus === 0">
                {{ authStatus === 0 ? '审核中' : '提交认证' }}
              </el-button>
            </el-form-item>
          </el-form>
        </div>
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
const tab = ref('profile')
const authStatus = ref(-1)
const form = reactive({ realName: '', phone: '', workArea: '' })
const authForm = reactive({ realName: '', idCard: '', idCardFront: '', idCardBack: '', workArea: '' })
const pwdForm = reactive({ oldPassword: '', newPassword: '' })
const uploadHeaders = computed(() => ({ Authorization: `Bearer ${userStore.token}` }))
const myVehicle = ref<any>(null)

async function loadProfile() {
  const [profileData, vehicleData]: any[] = await Promise.all([
    userApi.getDriverProfile(),
    userApi.getMyVehicle()
  ])
  form.realName = profileData.realName || ''
  form.phone = profileData.phone || ''
  form.workArea = profileData.workArea || ''
  authStatus.value = profileData.authStatus ?? -1
  myVehicle.value = vehicleData
}

async function saveProfile() {
  await userApi.updateDriverProfile(form)
  ElMessage.success('保存成功')
}

async function changePassword() {
  if (!pwdForm.newPassword || pwdForm.newPassword.length < 6) {
    return ElMessage.warning('新密码不能少于6位')
  }
  await authApi.changePassword(pwdForm)
  ElMessage.success('密码修改成功')
}

async function submitAuth() {
  await userApi.submitAuth(authForm)
  ElMessage.success('认证信息已提交，等待审核')
  authStatus.value = 0
}

onMounted(loadProfile)
</script>

<style scoped>
.profile-avatar { text-align: center; padding: 20px 0; }
.profile-avatar h3 { margin: 12px 0 4px; }
.profile-avatar p { color: #909399; }
.id-card-img { width: 160px; height: 100px; object-fit: cover; border-radius: 4px; }
.vehicle-info { margin-bottom: 8px; }
</style>
