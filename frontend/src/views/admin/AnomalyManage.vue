<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>异常订单管理</span>
        <el-select v-model="status" placeholder="全部状态" clearable style="width:130px" @change="loadList">
          <el-option label="待处理" :value="0" />
          <el-option label="已处理" :value="1" />
        </el-select>
      </div>
    </template>

    <el-table :data="list" v-loading="loading" stripe>
      <el-table-column prop="orderId" label="订单ID" width="100" />
      <el-table-column prop="driverId" label="配送员ID" width="100" />
      <el-table-column prop="anomalyType" label="异常类型" width="120" />
      <el-table-column prop="description" label="描述" show-overflow-tooltip />
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status ? 'success' : 'warning'">{{ row.status ? '已处理' : '待处理' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="220">
        <template #default="{ row }">
          <el-button size="small" @click="viewDetail(row)">详情</el-button>
          <el-button v-if="!row.aiAnalysis" size="small" type="warning" @click="doAiAnalysis(row)">AI分析</el-button>
          <el-button v-if="row.status === 0" size="small" type="primary" @click="openHandle(row)">处理</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="detailVisible" title="异常详情" width="600px">
    <div v-if="current">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="异常类型">{{ current.anomalyType }}</el-descriptions-item>
        <el-descriptions-item label="异常描述">{{ current.description }}</el-descriptions-item>
      </el-descriptions>
      <div v-if="current.aiAnalysis" style="margin-top:16px">
        <div style="font-weight:600;color:#E6A23C;margin-bottom:8px">AI 分析结果</div>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="原因分析">
            {{ parsedAi(current.aiAnalysis).cause }}
          </el-descriptions-item>
          <el-descriptions-item label="处理建议">
            {{ parsedAi(current.aiAnalysis).suggestion }}
          </el-descriptions-item>
        </el-descriptions>
      </div>
    </div>
  </el-dialog>

  <el-dialog v-model="handleVisible" title="处理异常" width="480px" @open="loadDrivers">
    <el-form label-width="90px">
      <el-form-item label="处理结果"><el-input v-model="handleForm.handleResult" type="textarea" /></el-form-item>
      <el-form-item label="转派配送员">
        <el-select v-model="handleForm.reassignDriverId" placeholder="不转派则留空" clearable filterable
                   style="width:100%" :loading="driversLoading" no-data-text="暂无在线配送员">
          <el-option v-for="d in drivers" :key="d.id"
                     :label="`${d.realName || d.username}${d.workArea ? '（' + d.workArea + '）' : ''}`"
                     :value="d.id" :disabled="d.onlineStatus !== 1">
            <div style="display:flex;justify-content:space-between;align-items:center">
              <div style="display:flex;align-items:center;gap:6px">
                <el-badge is-dot :type="d.onlineStatus === 1 ? 'success' : 'info'" />
                <span :style="d.onlineStatus !== 1 ? 'color:#c0c4cc' : ''">{{ d.realName || d.username }}</span>
              </div>
              <span style="font-size:12px;color:#909399;margin-left:12px">{{ d.workArea || '区域未设置' }}</span>
            </div>
          </el-option>
        </el-select>
        <div style="font-size:12px;color:#909399;margin-top:4px">选择后将重新派单给该配送员（订单回到待接单状态）</div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="handleVisible = false">取消</el-button>
      <el-button type="primary" @click="submitHandle">确认处理</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api/stat'
import { orderApi } from '@/api/order'
import { userApi } from '@/api/user'
import { useUserStore } from '@/store/user'

/**
 * 从 AI 返回文本中解析 JSON，兼容带 markdown 代码块的情况
 */
function parsedAi(raw: string): { cause: string; suggestion: string } {
  try {
    const cleaned = raw.replace(/^```[a-z]*\n?/i, '').replace(/\n?```$/i, '').trim()
    const obj = JSON.parse(cleaned)
    return { cause: obj.cause || '-', suggestion: obj.suggestion || '-' }
  } catch {
    return { cause: raw, suggestion: '' }
  }
}

const list = ref<any[]>([])
const loading = ref(false)
const status = ref<number | undefined>(undefined)
const detailVisible = ref(false)
const handleVisible = ref(false)
const current = ref<any>(null)
const userStore = useUserStore()
const handleForm = reactive({ handleResult: '', reassignDriverId: null as number | null })
const drivers = ref<any[]>([])
const driversLoading = ref(false)

async function loadDrivers() {
  driversLoading.value = true
  try {
    const res: any = await userApi.adminDrivers({ current: 1, size: 200 })
    drivers.value = res.records || []
  } finally {
    driversLoading.value = false
  }
}

async function loadList() {
  loading.value = true
  try {
    list.value = await adminApi.anomalies(status.value) as any[]
  } finally { loading.value = false }
}

function viewDetail(row: any) {
  current.value = row
  detailVisible.value = true
}

async function doAiAnalysis(row: any) {
  ElMessage.info('正在调用AI分析，请稍候...')
  const result: any = await adminApi.aiAnomalyAnalysis(row.id)
  row.aiAnalysis = result
  ElMessage.success('AI分析完成')
}

function openHandle(row: any) {
  current.value = row
  handleForm.handleResult = ''
  handleForm.reassignDriverId = null
  handleVisible.value = true
}

async function submitHandle() {
  if (handleForm.reassignDriverId) {
    await orderApi.adminDispatch(current.value.orderId, handleForm.reassignDriverId)
  }
  await adminApi.handleAnomaly(current.value.id, {
    handleResult: handleForm.handleResult,
    handler: userStore.userInfo?.realName || 'admin'
  })
  ElMessage.success(handleForm.reassignDriverId ? '处理成功，已转派配送员' : '处理成功')
  handleVisible.value = false
  loadList()
}

onMounted(loadList)
</script>
<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>
