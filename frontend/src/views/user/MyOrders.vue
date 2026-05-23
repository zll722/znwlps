<template>
  <div>
    <el-card>
      <template #header>
        <div class="card-header">
          <span>我的订单</span>
          <el-radio-group v-model="filterStatus" @change="loadList" size="small">
            <el-radio-button :value="undefined">全部</el-radio-button>
            <el-radio-button :value="0">待支付</el-radio-button>
            <el-radio-button :value="1">待接单</el-radio-button>
            <el-radio-button :value="4">配送中</el-radio-button>
            <el-radio-button :value="8">待签收</el-radio-button>
            <el-radio-button :value="5">已完成</el-radio-button>
            <el-radio-button :value="6">已取消</el-radio-button>
          </el-radio-group>
        </div>
      </template>

      <div v-for="order in list" :key="order.id" class="order-item" @click="router.push(`/user/orders/${order.id}`)">
        <div class="order-header">
          <span class="order-no">{{ order.orderNo }}</span>
          <el-tag :type="statusTagType(order.status)" size="small">{{ order.statusDesc }}</el-tag>
        </div>
        <div class="order-route">
          <div class="route-point">
            <el-icon color="#67C23A"><Location /></el-icon>
            <span>{{ order.senderAddress }}</span>
          </div>
          <div class="route-arrow">↓</div>
          <div class="route-point">
            <el-icon color="#F56C6C"><Location /></el-icon>
            <span>{{ order.receiverAddress }}</span>
          </div>
        </div>
        <div class="order-footer">
          <span class="order-price">¥{{ order.price }}</span>
          <span class="order-time">{{ formatTime(order.createTime) }}</span>
          <div class="order-actions" @click.stop>
            <el-button v-if="order.status === 0" size="small" type="primary"
                       @click="payOrder(order)">去支付</el-button>
            <el-button v-if="order.status === 0" size="small"
                       @click="cancelOrder(order)">取消</el-button>
            <el-button v-if="order.status === 5" size="small" type="warning"
                       @click="router.push(`/user/orders/${order.id}`)">评价</el-button>
            <el-button v-if="order.status === 1" size="small" type="danger"
                       @click="cancelOrder(order)">取消</el-button>
            <el-button v-if="order.status === 8" size="small" type="success"
                       @click="confirmReceive(order)">确认签收</el-button>
          </div>
        </div>
      </div>

      <el-empty v-if="!loading && list.length === 0" description="暂无订单" />

      <el-pagination v-model:current-page="query.current" v-model:page-size="query.size"
        :total="total" layout="total, prev, pager, next" class="pagination" @change="loadList" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api/order'
import dayjs from 'dayjs'

const router = useRouter()
const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const filterStatus = ref<number | undefined>(undefined)
const query = reactive({ current: 1, size: 10, status: undefined as number | undefined })

function statusTagType(status: number) {
  return ['info', 'warning', '', 'primary', 'primary', 'success', 'info', 'danger', 'warning'][status] || ''
}

async function loadList() {
  loading.value = true
  query.status = filterStatus.value
  try {
    const res: any = await orderApi.myOrders(query)
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

async function payOrder(order: any) {
  await ElMessageBox.confirm(`确认支付运费 ¥${order.price}？`, '支付确认', { type: 'info', confirmButtonText: '确认支付' })
  await orderApi.pay(order.id)
  ElMessage.success('支付成功！等待配送员接单')
  loadList()
}

async function cancelOrder(order: any) {
  await ElMessageBox.confirm('确认取消该订单？', '提示', { type: 'warning' })
  await orderApi.cancel(order.id, '用户主动取消')
  ElMessage.success('取消成功')
  loadList()
}

async function confirmReceive(order: any) {
  await ElMessageBox.confirm('确认已收到包裹？', '确认签收')
  await orderApi.confirm(order.id)
  ElMessage.success('签收成功！感谢使用')
  loadList()
}

function formatTime(t: string) {
  return t ? dayjs(t).format('MM-DD HH:mm') : ''
}

onMounted(loadList)
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.order-item {
  border: 1px solid #e8e8e8; border-radius: 8px; padding: 16px;
  margin-bottom: 12px; cursor: pointer; transition: all 0.2s;
}
.order-item:hover { border-color: #409EFF; box-shadow: 0 2px 8px rgba(64,158,255,0.15); }
.order-header { display: flex; justify-content: space-between; margin-bottom: 12px; }
.order-no { font-weight: 500; color: #303133; }
.order-route { padding: 8px 0; }
.route-point { display: flex; align-items: center; gap: 8px; color: #606266; font-size: 14px; }
.route-arrow { color: #c0c4cc; padding: 2px 0 2px 8px; font-size: 12px; }
.order-footer { display: flex; align-items: center; margin-top: 12px; border-top: 1px solid #f5f7fa; padding-top: 12px; }
.order-price { font-size: 1.1rem; font-weight: bold; color: #F56C6C; margin-right: auto; }
.order-time { font-size: 12px; color: #c0c4cc; margin-right: 16px; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
