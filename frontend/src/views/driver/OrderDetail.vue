<template>
  <el-row :gutter="20" v-if="order">
    <el-col :span="10">
      <el-card>
        <template #header>
          <div class="card-header">
            <span>配送详情</span>
            <el-tag :type="statusTagType(order.status)">{{ order.statusDesc }}</el-tag>
          </div>
        </template>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="订单号">{{ order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="取件">
            <div>{{ order.senderAddress }}</div>
            <div>{{ order.senderName }} {{ order.senderPhone }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="送件">
            <div>{{ order.receiverAddress }}</div>
            <div>{{ order.receiverName }} {{ order.receiverPhone }}</div>
          </el-descriptions-item>
          <el-descriptions-item label="物品类型">{{ order.itemType || '-' }}</el-descriptions-item>
          <el-descriptions-item label="重量">{{ order.weight || '-' }} kg</el-descriptions-item>
          <el-descriptions-item label="距离">{{ order.distanceKm }} km</el-descriptions-item>
          <el-descriptions-item label="收益">¥{{ order.price ? (order.price * 0.8).toFixed(2) : '-' }}</el-descriptions-item>
        </el-descriptions>

        <div class="action-btns">
          <el-button v-if="order.status === 2" type="success" block @click="pickupOrder">扫码取件完成</el-button>
          <el-button v-if="order.status === 3" type="success" block @click="startDeliver">开始配送</el-button>
          <el-button v-if="order.status === 4" type="success" block @click="finishOrder">确认送达</el-button>
          <el-button v-if="order.status >= 2 && order.status <= 4" type="warning"
                     @click="router.push(`/driver/anomaly/${order.id}`)">上报异常</el-button>
        </div>
      </el-card>
    </el-col>
    <el-col :span="14">
      <el-card>
        <template #header>
          <div class="card-header">
            <span>导航地图</span>
            <div style="display:flex;gap:8px">
              <el-button size="small" type="warning" @click="navigateTo('sender')">导航去取件</el-button>
              <el-button size="small" type="primary" @click="navigateTo('receiver')">导航去送件</el-button>
            </div>
          </div>
        </template>
        <div id="driver-map" style="height:400px;border-radius:8px"></div>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api/order'

const route = useRoute()
const router = useRouter()
const order = ref<any>(null)
let mapInstance: any = null

function statusTagType(status: number) {
  return ['info', 'warning', '', 'primary', 'primary', 'success', 'info', 'danger', 'warning'][status] || ''
}

async function loadOrder() {
  order.value = await orderApi.detail(Number(route.params.id)) as any
  await nextTick()
  initMap()
}

function initMap() {
  if (typeof (window as any).AMap === 'undefined') return
  const AMap = (window as any).AMap
  mapInstance = new AMap.Map('driver-map', { zoom: 13 })

  if (order.value?.senderLat && order.value?.senderLng) {
    new AMap.Marker({ map: mapInstance,
      position: [order.value.senderLng, order.value.senderLat], title: '取件地' })
  }
  if (order.value?.receiverLat && order.value?.receiverLng) {
    new AMap.Marker({ map: mapInstance,
      position: [order.value.receiverLng, order.value.receiverLat], title: '送件地' })
  }
}

function buildNavUrl(fromLng: number, fromLat: number, toLng: number, toLat: number,
                     fromName: string, toName: string): string {
  const params = new URLSearchParams({
    from: `${fromLng},${fromLat},${fromName}`,
    to: `${toLng},${toLat},${toName}`,
    mode: 'car',
    src: 'logistics',
    callnative: '1'
  })
  return `https://uri.amap.com/navigation?${params.toString()}`
}

function openNavigation(toLng: number, toLat: number, toName: string) {
  // status=2 已接单去取件，终点是寄件地；status=3/4 取件完成去送件，终点是收件地
  const fromName = '我的位置'

  if (!navigator.geolocation) {
    // 浏览器不支持定位，直接只传终点
    window.open(`https://uri.amap.com/navigation?to=${toLng},${toLat},${encodeURIComponent(toName)}&mode=car&src=logistics&callnative=1`, '_blank')
    return
  }

  navigator.geolocation.getCurrentPosition(
    (pos) => {
      const url = buildNavUrl(
        pos.coords.longitude, pos.coords.latitude,
        toLng, toLat,
        fromName, toName
      )
      window.open(url, '_blank')
    },
    () => {
      // 定位失败（用户拒绝或超时），给出提示并仅传终点
      ElMessage.warning('无法获取当前位置，请在高德地图中手动输入起点')
      window.open(`https://uri.amap.com/navigation?to=${toLng},${toLat},${encodeURIComponent(toName)}&mode=car&src=logistics&callnative=1`, '_blank')
    },
    { timeout: 6000, enableHighAccuracy: true }
  )
}

function navigateTo(target: 'sender' | 'receiver') {
  const o = order.value
  if (!o) return
  const isSender = target === 'sender'
  const toLng = isSender ? o.senderLng : o.receiverLng
  const toLat = isSender ? o.senderLat : o.receiverLat
  const toAddr = isSender ? (o.senderAddress || '取件地') : (o.receiverAddress || '送件地')
  if (!toLat || !toLng) {
    return ElMessage.warning(`${isSender ? '寄件' : '收件'}地址缺少坐标信息`)
  }
  openNavigation(toLng, toLat, toAddr)
}

async function pickupOrder() {
  await orderApi.pickup(order.value.id)
  ElMessage.success('取件成功！')
  loadOrder()
}

async function startDeliver() {
  await orderApi.startDeliver(order.value.id)
  ElMessage.success('开始配送！请保持联系')
  loadOrder()
}

async function finishOrder() {
  await ElMessageBox.confirm('确认已送达收件地址？', '确认送达')
  await orderApi.finish(order.value.id)
  ElMessage.success('送达成功！完成配送')
  router.push('/driver/tasks')
}

onMounted(loadOrder)
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.action-btns { display: flex; flex-direction: column; gap: 10px; margin-top: 20px; }
</style>
