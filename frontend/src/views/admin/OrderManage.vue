<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>全平台订单管理</span>
        <div style="display:flex;gap:12px;flex-wrap:wrap">
          <el-select v-model="query.status" placeholder="订单状态" clearable style="width:130px" @change="loadList">
            <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
          </el-select>
          <el-input v-model="query.keyword" placeholder="订单号/用户名" style="width:200px"
                    clearable @change="loadList" prefix-icon="Search" />
          <el-button type="primary" @click="loadList">查询</el-button>
        </div>
      </div>
    </template>

    <el-table :data="list" v-loading="loading" stripe>
      <el-table-column prop="orderNo" label="订单号" width="200" />
      <el-table-column prop="userName" label="用户" width="90" />
      <el-table-column prop="senderAddress" label="寄件地址" show-overflow-tooltip />
      <el-table-column prop="receiverAddress" label="收件地址" show-overflow-tooltip />
      <el-table-column prop="price" label="运费" width="80">
        <template #default="{ row }">¥{{ row.price }}</template>
      </el-table-column>
      <el-table-column prop="driverName" label="配送员" width="90">
        <template #default="{ row }">{{ row.driverName || '-' }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)" size="small">{{ row.statusDesc }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="下单时间" width="165">
        <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="viewDetail(row)">详情</el-button>
          <el-button
            v-if="row.status === 1 && !row.driverId"
            size="small" type="success"
            :loading="smartDispatchingId === row.id"
            @click="smartDispatch(row)"
          >智能派单</el-button>
          <el-button
            v-if="row.status === 1 || row.status === 7"
            size="small" type="primary"
            @click="openDispatch(row)"
          >{{ row.status === 7 ? '转派' : '手动指派' }}</el-button>
          <el-button v-if="row.status !== 5 && row.status !== 6" size="small" type="danger" @click="closeOrder(row)">关闭</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination v-model:current-page="query.current" v-model:page-size="query.size"
      :total="total" layout="total, prev, pager, next" class="pagination" @change="loadList" />
  </el-card>

  <!-- 订单详情弹窗 -->
  <el-dialog v-model="detailVisible" title="订单详情" width="700px">
    <div v-if="currentOrder">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="订单号">{{ currentOrder.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusTagType(currentOrder.status)">{{ currentOrder.statusDesc }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="寄件人">{{ currentOrder.senderName }} / {{ currentOrder.senderPhone }}</el-descriptions-item>
        <el-descriptions-item label="收件人">{{ currentOrder.receiverName }} / {{ currentOrder.receiverPhone }}</el-descriptions-item>
        <el-descriptions-item label="寄件地址" :span="2">{{ currentOrder.senderAddress }}</el-descriptions-item>
        <el-descriptions-item label="收件地址" :span="2">{{ currentOrder.receiverAddress }}</el-descriptions-item>
        <el-descriptions-item label="物品类型">{{ currentOrder.itemType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="重量">{{ currentOrder.weight || '-' }} kg</el-descriptions-item>
        <el-descriptions-item label="距离">{{ currentOrder.distanceKm }} km</el-descriptions-item>
        <el-descriptions-item label="运费">¥{{ currentOrder.price }}</el-descriptions-item>
        <el-descriptions-item label="配送员">{{ currentOrder.driverName || '暂未派单' }}</el-descriptions-item>
        <el-descriptions-item label="下单时间">{{ formatTime(currentOrder.createTime) }}</el-descriptions-item>
      </el-descriptions>
    </div>
  </el-dialog>

  <!-- 手动派单弹窗 -->
  <el-dialog v-model="dispatchVisible" title="手动派单" width="420px" @open="loadDrivers">
    <el-form label-width="80px">
      <el-form-item label="订单号">
        <span>{{ currentOrder?.orderNo }}</span>
      </el-form-item>
      <el-form-item label="配送员">
        <el-select
          v-model="dispatchDriverId"
          filterable
          placeholder="搜索配送员姓名（仅在线）"
          style="width:100%"
          :loading="driversLoading"
          no-data-text="暂无在线配送员"
        >
          <el-option
            v-for="d in drivers"
            :key="d.id"
            :label="`${d.realName || d.username}${d.workArea ? '（' + d.workArea + '）' : ''}`"
            :value="d.id"
            :disabled="d.onlineStatus !== 1"
          >
            <div style="display:flex;justify-content:space-between;align-items:center">
              <div style="display:flex;align-items:center;gap:6px">
                <el-badge is-dot :type="d.onlineStatus === 1 ? 'success' : 'info'" />
                <span :style="d.onlineStatus !== 1 ? 'color:#c0c4cc' : ''">{{ d.realName || d.username }}</span>
              </div>
              <span style="font-size:12px;color:#909399;margin-left:12px">{{ d.workArea || '区域未设置' }}</span>
            </div>
          </el-option>
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dispatchVisible = false">取消</el-button>
      <el-button type="primary" @click="submitDispatch">确认派单</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api/order'
import { userApi } from '@/api/user'
import { adminApi } from '@/api/stat'
import dayjs from 'dayjs'

const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ current: 1, size: 10, keyword: '', status: undefined as number | undefined })
const detailVisible = ref(false)
const dispatchVisible = ref(false)
const currentOrder = ref<any>(null)
const dispatchDriverId = ref<number | null>(null)
const drivers = ref<any[]>([])
const driversLoading = ref(false)
const smartDispatchingId = ref<number | null>(null)

const statusOptions = [
  { label: '待支付', value: 0 }, { label: '待接单', value: 1 },
  { label: '已接单', value: 2 }, { label: '取件中', value: 3 },
  { label: '配送中', value: 4 }, { label: '已签收', value: 5 },
  { label: '已取消', value: 6 }, { label: '异常', value: 7 },
  { label: '待签收', value: 8 }
]

function statusTagType(status: number) {
  return ['info', 'warning', '', 'primary', 'primary', 'success', 'info', 'danger', 'warning'][status] || ''
}

async function loadList() {
  loading.value = true
  try {
    const res: any = await orderApi.adminOrders(query)
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

function viewDetail(row: any) {
  currentOrder.value = row
  detailVisible.value = true
}

async function loadDrivers() {
  driversLoading.value = true
  try {
    const res: any = await userApi.adminDrivers({ current: 1, size: 200 })
    drivers.value = res.records || []
  } finally {
    driversLoading.value = false
  }
}

async function smartDispatch(row: any) {
  smartDispatchingId.value = row.id
  try {
    await adminApi.manualDispatch(row.id)
    ElMessage.success('智能派单成功，配送员已收到通知')
    loadList()
  } finally {
    smartDispatchingId.value = null
  }
}

function openDispatch(row: any) {
  currentOrder.value = row
  dispatchDriverId.value = null
  dispatchVisible.value = true
}

async function submitDispatch() {
  if (!dispatchDriverId.value) return ElMessage.warning('请选择配送员')
  await orderApi.adminDispatch(currentOrder.value.id, dispatchDriverId.value)
  ElMessage.success('派单成功')
  dispatchVisible.value = false
  loadList()
}

async function closeOrder(row: any) {
  await ElMessageBox.confirm('确认关闭该订单？', '提示', { type: 'warning' })
  await orderApi.adminClose(row.id, '管理员关闭')
  ElMessage.success('订单已关闭')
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
