<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>配送员管理</span>
        <div style="display:flex;gap:12px">
          <el-select v-model="query.authStatus" placeholder="认证状态" clearable style="width:130px" @change="loadList">
            <el-option label="待审核" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已拒绝" :value="2" />
          </el-select>
          <el-input v-model="query.keyword" placeholder="搜索姓名" style="width:200px"
                    clearable @change="loadList" prefix-icon="Search" />
          <el-button type="primary" @click="openAdd">新增配送员</el-button>
        </div>
      </div>
    </template>

    <el-table :data="list" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="realName" label="姓名" width="100" />
      <el-table-column prop="username" label="手机号" width="130" />
      <el-table-column prop="workArea" label="服务区域" />
      <el-table-column prop="rating" label="评分" width="120">
        <template #default="{ row }">
          <el-rate :model-value="Number(row.rating)" disabled size="small" allow-half />
        </template>
      </el-table-column>
      <el-table-column prop="totalOrders" label="完单数" width="90" />
      <el-table-column prop="authStatus" label="认证状态" width="100">
        <template #default="{ row }">
          <el-tag :type="['warning','success','danger'][row.authStatus ?? 0]">
            {{ ['待审核','已通过','已拒绝'][row.authStatus ?? 0] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="onlineStatus" label="在线" width="80">
        <template #default="{ row }">
          <el-badge :is-dot="true" :type="row.onlineStatus ? 'success' : 'info'">
            <span>{{ row.onlineStatus ? '在线' : '离线' }}</span>
          </el-badge>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="账号" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status ? 'success' : 'danger'" size="small">
            {{ row.status ? '正常' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="250" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.authStatus === 0" type="primary" size="small" @click="openAudit(row)">审核</el-button>
          <el-button size="small" type="info" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :type="row.status ? 'warning' : 'success'" @click="toggleStatus(row)">
            {{ row.status ? '禁用' : '启用' }}
          </el-button>
          <el-button type="danger" size="small" @click="deleteDriver(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-model:current-page="query.current" v-model:page-size="query.size"
      :total="total" layout="total, prev, pager, next" class="pagination" @change="loadList" />
  </el-card>

  <!-- 审核弹窗 -->
  <el-dialog v-model="auditVisible" title="审核实名认证" width="600px">
    <div v-if="currentDriver">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="姓名">{{ currentDriver.realName }}</el-descriptions-item>
        <el-descriptions-item label="手机号">{{ currentDriver.username }}</el-descriptions-item>
        <el-descriptions-item label="身份证号" :span="2">{{ currentDriver.idCard || '未填写' }}</el-descriptions-item>
      </el-descriptions>

      <div class="id-card-section">
        <div class="id-card-item">
          <div class="id-card-label">身份证正面</div>
          <el-image v-if="currentDriver.idCardFront"
            :src="currentDriver.idCardFront"
            :preview-src-list="[currentDriver.idCardFront]"
            fit="contain" class="id-card-img" />
          <el-empty v-else description="未上传" :image-size="60" />
        </div>
        <div class="id-card-item">
          <div class="id-card-label">身份证背面</div>
          <el-image v-if="currentDriver.idCardBack"
            :src="currentDriver.idCardBack"
            :preview-src-list="[currentDriver.idCardBack]"
            fit="contain" class="id-card-img" />
          <el-empty v-else description="未上传" :image-size="60" />
        </div>
      </div>

      <el-divider>审核结果</el-divider>
      <el-form>
        <el-form-item label="审核意见">
          <el-radio-group v-model="auditForm.authStatus">
            <el-radio :value="1" border>通过</el-radio>
            <el-radio :value="2" border>拒绝</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="auditForm.remark" type="textarea" placeholder="可填写审核备注" />
        </el-form-item>
      </el-form>
    </div>
    <template #footer>
      <el-button @click="auditVisible = false">取消</el-button>
      <el-button type="primary" @click="submitAudit">确认审核</el-button>
    </template>
  </el-dialog>

  <!-- 新增/编辑弹窗 -->
  <el-dialog v-model="dialogVisible" :title="editingId ? '编辑配送员' : '新增配送员'" width="460px"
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

const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ current: 1, size: 10, keyword: '', authStatus: undefined as number | undefined })

// 审核相关
const auditVisible = ref(false)
const currentDriver = ref<any>(null)
const auditForm = reactive({ authStatus: 1, remark: '' })

// 新增/编辑相关
const dialogVisible = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()
const form = reactive({ username: '', realName: '', phone: '', password: '' })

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
  ]
}

async function loadList() {
  loading.value = true
  try {
    const res: any = await userApi.adminDrivers(query)
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

function openAudit(row: any) {
  currentDriver.value = row
  auditForm.authStatus = 1
  auditForm.remark = ''
  auditVisible.value = true
}

async function submitAudit() {
  await userApi.auditDriver(currentDriver.value.id, auditForm.authStatus, auditForm.remark)
  ElMessage.success('审核成功')
  auditVisible.value = false
  loadList()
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
  dialogVisible.value = true
}

function resetForm() {
  form.username = ''
  form.realName = ''
  form.phone = ''
  form.password = ''
  editingId.value = null
  formRef.value?.clearValidate()
}

async function submitForm() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    if (editingId.value) {
      await userApi.updateDriver(editingId.value, {
        realName: form.realName,
        phone: form.phone,
        password: form.password || undefined
      })
      ElMessage.success('编辑成功')
    } else {
      await userApi.createDriver({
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
  await ElMessageBox.confirm(`确认${newStatus ? '启用' : '禁用'}该配送员？`, '提示', { type: 'warning' })
  await userApi.updateStatus(row.id, newStatus)
  ElMessage.success('操作成功')
  loadList()
}

async function deleteDriver(row: any) {
  await ElMessageBox.confirm('确认删除该配送员账号？此操作不可恢复！', '危险操作', { type: 'error' })
  await userApi.deleteDriver(row.id)
  ElMessage.success('删除成功')
  loadList()
}

onMounted(loadList)
</script>
<style scoped>
.card-header { display: flex; align-items: center; justify-content: space-between; }
.pagination { margin-top: 16px; justify-content: flex-end; }

.id-card-section {
  display: flex;
  gap: 16px;
  margin: 16px 0;
}

.id-card-item {
  flex: 1;
  text-align: center;
}

.id-card-label {
  font-size: 13px;
  color: #606266;
  margin-bottom: 8px;
}

.id-card-img {
  width: 100%;
  height: 160px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  cursor: pointer;
}
</style>
