<template>
  <el-card style="max-width:600px;margin:0 auto">
    <template #header><span>异常上报</span></template>
    <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
      <el-form-item label="订单ID">
        <el-input :value="form.orderId" disabled />
      </el-form-item>
      <el-form-item label="异常类型" prop="anomalyType">
        <el-select v-model="form.anomalyType" placeholder="请选择异常类型" style="width:100%">
          <el-option label="地址找不到" value="地址找不到" />
          <el-option label="无人接收" value="无人接收" />
          <el-option label="物品损坏" value="物品损坏" />
          <el-option label="拒绝签收" value="拒绝签收" />
          <el-option label="交通事故" value="交通事故" />
          <el-option label="其他异常" value="其他异常" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="form.anomalyType === '其他异常'" label="自定义类型" prop="customType">
        <el-input v-model="form.customType" placeholder="请输入具体异常类型" maxlength="30" show-word-limit />
      </el-form-item>
      <el-form-item label="异常描述" prop="description">
        <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请详细描述异常情况" />
      </el-form-item>
      <el-form-item label="上传图片">
        <el-upload v-model:file-list="fileList" action="/api/file/upload"
                   :headers="uploadHeaders" list-type="picture-card" :limit="3"
                   :data="{ dir: 'anomaly' }" @success="handleUploadSuccess">
          <el-icon><Plus /></el-icon>
        </el-upload>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="submitting" @click="submitReport">提交上报</el-button>
        <el-button @click="router.back()">取消</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<script setup lang="ts">
import { ref, reactive, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import request from '@/utils/request'
import { useUserStore } from '@/store/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const submitting = ref(false)
const fileList = ref<any[]>([])
const uploadedImages = ref<string[]>([])

const form = reactive({
  orderId: route.params.orderId,
  anomalyType: '',
  customType: '',
  description: ''
})

const rules = {
  anomalyType: [{ required: true, message: '请选择异常类型', trigger: 'change' }],
  customType: [
    {
      validator: (_rule: any, value: string, callback: Function) => {
        if (form.anomalyType === '其他异常' && !value?.trim()) {
          callback(new Error('请输入具体异常类型'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  description: [
    { required: true, message: '请填写异常描述', trigger: 'blur' },
    { min: 5, message: '描述至少5个字符', trigger: 'blur' }
  ]
}

const uploadHeaders = computed(() => ({ Authorization: `Bearer ${userStore.token}` }))

function handleUploadSuccess(response: any) {
  if (response.code === 200) {
    uploadedImages.value.push(response.data)
  }
}

async function submitReport() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    const params = new URLSearchParams()
    params.append('orderId', String(form.orderId))
    const finalType = form.anomalyType === '其他异常' && form.customType.trim()
      ? form.customType.trim()
      : form.anomalyType
    params.append('anomalyType', finalType)
    if (form.description) params.append('description', form.description)
    if (uploadedImages.value.length > 0) {
      params.append('imagePaths', uploadedImages.value.join(','))
    }
    await request.post('/api/driver/anomaly?' + params.toString())
    ElMessage.success('异常上报成功，管理员将尽快处理')
    router.push('/driver/tasks')
  } finally {
    submitting.value = false
  }
}
</script>
