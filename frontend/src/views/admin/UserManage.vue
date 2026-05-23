<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>普通用户管理</span>
        <div style="display:flex;gap:12px">
          <el-input v-model="query.keyword" placeholder="搜索姓名/手机号" style="width:220px"
                    clearable @change="loadList" prefix-icon="Search" />
          <el-button type="primary" @click="openAdd">新增用户</el-button>
        </div>
      </div>
    </template>

    <el-table :data="list" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="手机号" width="130" />
      <el-table-column prop="realName" label="姓名" width="100" />
      <el-table-column prop="phone" label="联系电话" width="130" />
      <el-table-column prop="createTime" label="注册时间" width="180">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status ? 'success' : 'danger'">
            {{ row.status ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="230">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :type="row.status ? 'warning' : 'success'"
                     @click="toggleStatus(row)">
            {{ row.status ? '禁用' : '启用' }}
          </el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-model:current-page="query.current" v-model:page-size="query.size"
      :total="total" layout="total, prev, pager, next" class="pagination"
      @change="loadList" />
  </el-card>

  <!-- 新增/编辑弹窗 -->
  <el-dialog v-model="dialogVisible" :title="editingId ? '编辑用户' : '新增用户'" width="460px"
             @close="resetForm">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="手机号" prop="username">
        <el-input v-model="form.username" :disabled="!!editingId" placeholder="作为登录账号" />
      </el-form-item>
      <el-form-item label="姓名" prop="realName">
        <el-input v-model="form.realName" />
      </el-form-item>
      <el-form-item label="联系电话" prop="phone">
        <el-input v-model="form.phone" />
      </el-form-item>
      <el-form-item :label="editingId ? '重置密码' : '密码'" prop="password">
        <el-input v-model="form.password" type="password" show-password
                  :placeholder="editingId ? '留空则不修改' : '至少6位'" />
      </el-form-item>
      <el-form-item v-if="!editingId || form.password" label="确认密码" prop="confirmPassword">
        <el-input v-model="form.confirmPassword" type="password" show-password placeholder="再次输入密码" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitForm">确认</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { userApi } from '@/api/user'
import dayjs from 'dayjs'

const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ current: 1, size: 10, keyword: '' })

const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive({ username: '', realName: '', phone: '', password: '', confirmPassword: '' })

const rules: FormRules = {
  username: [
    {
      validator: (_rule: any, value: string, callback: Function) => {
        if (editingId.value) { callback(); return }
        if (!value) { callback(new Error('请输入手机号')); return }
        if (!/^1[3-9]\d{9}$/.test(value)) { callback(new Error('手机号格式不正确')); return }
        callback()
      },
      trigger: 'blur'
    }
  ],
  password: [
    {
      validator: (_rule: any, value: string, callback: Function) => {
        if (!editingId.value && (!value || value.length < 6)) {
          callback(new Error('密码不能少于6位'))
        } else if (value && value.length > 0 && value.length < 6) {
          callback(new Error('密码不能少于6位'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    {
      validator: (_rule: any, value: string, callback: Function) => {
        // 新增时必须填写；编辑时填了密码才校验
        if (!editingId.value || form.password) {
          if (!value) { callback(new Error('请确认密码')); return }
          if (value !== form.password) { callback(new Error('两次密码不一致')); return }
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

async function loadList() {
  loading.value = true
  try {
    const res: any = await userApi.adminUsers(query)
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function openAdd() {
  editingId.value = null
  dialogVisible.value = true
}

function openEdit(row: any) {
  editingId.value = row.id
  form.username = row.username
  form.realName = row.realName || ''
  form.phone = row.phone || ''
  form.password = ''
  form.confirmPassword = ''
  dialogVisible.value = true
}

function resetForm() {
  form.username = ''
  form.realName = ''
  form.phone = ''
  form.password = ''
  form.confirmPassword = ''
  editingId.value = null
  formRef.value?.clearValidate()
}

async function submitForm() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (editingId.value) {
      await userApi.updateUser(editingId.value, {
        realName: form.realName,
        phone: form.phone,
        password: form.password || undefined
      })
      ElMessage.success('编辑成功')
    } else {
      await userApi.createUser({
        username: form.username,
        realName: form.realName,
        phone: form.phone,
        password: form.password
      })
      ElMessage.success('新增成功')
    }
    dialogVisible.value = false
    loadList()
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(row: any) {
  const newStatus = row.status ? 0 : 1
  await ElMessageBox.confirm(`确认${newStatus ? '启用' : '禁用'}该用户？`, '提示', { type: 'warning' })
  await userApi.updateStatus(row.id, newStatus)
  ElMessage.success('操作成功')
  loadList()
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确认删除用户「${row.realName || row.username}」？此操作不可恢复！`, '危险操作', { type: 'error' })
  await userApi.deleteUser(row.id)
  ElMessage.success('删除成功')
  loadList()
}

function formatTime(t: string) {
  return t ? dayjs(t).format('YYYY-MM-DD HH:mm') : '-'
}

onMounted(loadList)
</script>
<style scoped>
.card-header { display: flex; align-items: center; justify-content: space-between; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
