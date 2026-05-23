<template>
  <div v-if="order">
    <el-row :gutter="20">
      <el-col :span="14">
        <!-- 订单信息 -->
        <el-card>
          <template #header>
            <div class="card-header">
              <span>订单详情</span>
              <el-tag :type="statusTagType(order.status)">{{ order.statusDesc }}</el-tag>
            </div>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="订单号" :span="2">{{ order.orderNo }}</el-descriptions-item>
            <el-descriptions-item label="寄件人">{{ order.senderName }} / {{ order.senderPhone }}</el-descriptions-item>
            <el-descriptions-item label="收件人">{{ order.receiverName }} / {{ order.receiverPhone }}</el-descriptions-item>
            <el-descriptions-item label="寄件地址" :span="2">{{ order.senderAddress }}</el-descriptions-item>
            <el-descriptions-item label="收件地址" :span="2">{{ order.receiverAddress }}</el-descriptions-item>
            <el-descriptions-item label="物品类型">{{ order.itemType || '-' }}</el-descriptions-item>
            <el-descriptions-item label="重量">{{ order.weight || '-' }} kg</el-descriptions-item>
            <el-descriptions-item label="距离">{{ order.distanceKm }} km</el-descriptions-item>
            <el-descriptions-item label="运费"><span style="color:#F56C6C;font-weight:bold">¥{{ order.price }}</span></el-descriptions-item>
            <el-descriptions-item label="下单时间">{{ formatTime(order.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="预计送达">{{ formatTime(order.deliverTime) }}</el-descriptions-item>
            <el-descriptions-item v-if="order.warehouseName" label="中转仓库" :span="2">
              <el-tag type="warning" size="small">{{ order.warehouseName }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>

          <div v-if="order.driverName" class="driver-info">
            <el-divider>配送员信息</el-divider>
            <div style="display:flex;align-items:center;gap:12px">
              <el-avatar :src="order.driverAvatar || ''" />
              <div>
                <div style="font-weight:500">{{ order.driverName }}</div>
                <div style="color:#909399;font-size:13px">{{ order.driverPhone }}</div>
              </div>
            </div>
          </div>

          <!-- 操作按钮 -->
          <div class="order-actions">
            <el-button v-if="order.status === 0" type="primary" :loading="paying" @click="payOrder">去支付</el-button>
            <el-button v-if="order.status === 0 || order.status === 1" type="danger" @click="cancelOrder">取消订单</el-button>
            <el-button v-if="order.status === 8 || order.status === 5" type="success" @click="confirmReceive"
                       :disabled="order.status === 5">
              {{ order.status === 5 ? '已签收' : '确认签收' }}
            </el-button>
          </div>
        </el-card>

        <!-- 评价 -->
        <el-card v-if="order.status === 5" style="margin-top:16px">
          <template #header><span>订单评价</span></template>
          <div v-if="reviewed" style="text-align:center;padding:24px;color:#67C23A;font-size:15px">
            <el-icon style="font-size:32px;display:block;margin:0 auto 8px"><CircleCheck /></el-icon>
            已评价，感谢您的反馈！
          </div>
          <el-form v-else label-width="80px">
            <el-form-item label="评分">
              <el-rate v-model="reviewForm.rating" />
            </el-form-item>
            <el-form-item label="评价">
              <el-input v-model="reviewForm.content" type="textarea" placeholder="请对本次配送服务进行评价" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="submitReview">提交评价</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :span="10">
        <!-- 物流时间线 -->
        <el-card>
          <template #header><span>物流轨迹</span></template>
          <el-timeline>
            <el-timeline-item v-for="track in tracks" :key="track.id"
                               :timestamp="formatTime(track.trackTime)" placement="top">
              <div>{{ track.remark || `经过 (${track.lat}, ${track.lng})` }}</div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-if="tracks.length === 0" description="暂无轨迹信息" />
        </el-card>

        <!-- 地图展示 -->
        <el-card style="margin-top:16px">
          <template #header><span>配送地图</span></template>
          <div id="order-map" style="height:300px;border-radius:8px"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
  <el-skeleton v-else :rows="10" animated />
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { CircleCheck } from '@element-plus/icons-vue'
import { orderApi } from '@/api/order'
import dayjs from 'dayjs'

const route = useRoute()
const router = useRouter()
const order = ref<any>(null)
const tracks = ref<any[]>([])
const reviewed = ref(false)
const reviewForm = reactive({ rating: 5, content: '' })
const paying = ref(false)
const mapInstance = ref<any>(null)

function statusTagType(status: number) {
  return ['info', 'warning', '', 'primary', 'primary', 'success', 'info', 'danger', 'warning'][status] || ''
}

function formatTime(t: string) {
  return t ? dayjs(t).format('YYYY-MM-DD HH:mm') : '-'
}

async function loadData() {
  const id = Number(route.params.id)
  const [orderData, trackData] = await Promise.all([
    orderApi.detail(id) as Promise<any>,
    orderApi.track(id) as Promise<any>
  ])
  order.value = orderData
  reviewed.value = !!orderData.hasReviewed
  tracks.value = trackData

  await nextTick()
  initMap()
}

function initMap() {
  if (typeof (window as any).AMap === 'undefined') return
  const AMap = (window as any).AMap

  // 销毁旧实例，防止跨订单导航时同一容器上重复初始化报 LngLat(NaN,NaN)
  if (mapInstance.value) {
    mapInstance.value.destroy()
    mapInstance.value = null
  }

  // 默认中心点北京，避免 setFitView 前地图停在 AMap 默认位置（苏州）
  const map = new AMap.Map('order-map', { zoom: 12, center: [116.397, 39.909] })
  mapInstance.value = map

  if (order.value?.senderLat && order.value?.senderLng) {
    new AMap.Marker({
      map,
      icon: '//a.amap.com/jsapi_demos/static/demo-center/icons/poi-marker-1.png',
      position: [Number(order.value.senderLng), Number(order.value.senderLat)],
      title: '寄件地'
    })
  }
  if (order.value?.receiverLat && order.value?.receiverLng) {
    new AMap.Marker({
      map,
      icon: '//a.amap.com/jsapi_demos/static/demo-center/icons/poi-marker-2.png',
      position: [Number(order.value.receiverLng), Number(order.value.receiverLat)],
      title: '收件地'
    })
  }
  if (tracks.value.length > 0) {
    const path = tracks.value
      .filter((t: any) => t.lng != null && t.lat != null)
      .map((t: any) => [Number(t.lng), Number(t.lat)])
    if (path.length > 0) {
      new AMap.Polyline({ map, path, strokeColor: '#409EFF', strokeWeight: 6, strokeOpacity: 1 })
    }
  }
  // 无论是否有轨迹，始终自适应视野以显示全部标记
  map.setFitView(null, false, [40, 40, 40, 40])
}

onUnmounted(() => {
  if (mapInstance.value) {
    mapInstance.value.destroy()
    mapInstance.value = null
  }
})

async function payOrder() {
  await ElMessageBox.confirm(`确认支付运费 ¥${order.value.price}？`, '支付确认', { type: 'info', confirmButtonText: '确认支付' })
  paying.value = true
  try {
    await orderApi.pay(Number(route.params.id))
    ElMessage.success('支付成功！等待配送员接单')
    loadData()
  } finally {
    paying.value = false
  }
}

async function cancelOrder() {
  await ElMessageBox.confirm('确认取消订单？', '提示', { type: 'warning' })
  await orderApi.cancel(Number(route.params.id), '用户主动取消')
  ElMessage.success('订单已取消')
  router.push('/user/orders')
}

async function confirmReceive() {
  await ElMessageBox.confirm('确认已收到包裹？', '确认签收')
  await orderApi.confirm(Number(route.params.id))
  ElMessage.success('签收成功！')
  loadData()
}

async function submitReview() {
  await orderApi.review(Number(route.params.id), reviewForm)
  reviewed.value = true
  ElMessage.success('评价提交成功，感谢您的反馈！')
}

onMounted(loadData)
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.driver-info { margin-top: 16px; }
.order-actions { margin-top: 20px; display: flex; gap: 12px; justify-content: flex-end; }
</style>
