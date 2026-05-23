<template>
  <div>
    <el-tabs v-model="activeTab" @tab-change="onTabChange">
      <el-tab-pane label="附近抢单" name="nearby" />
      <el-tab-pane label="待接单" name="1" />
      <el-tab-pane label="配送中" name="24" />
      <el-tab-pane label="已完成" name="5" />
    </el-tabs>

    <!-- 附近抢单 Tab -->
    <template v-if="activeTab === 'nearby'">
      <div class="nearby-header">
        <div class="location-bar">
          <el-icon color="#409EFF"><Location /></el-icon>
          <span v-if="currentLocation">
            当前位置已定位（{{ currentLocation.lat.toFixed(5) }}, {{ currentLocation.lng.toFixed(5) }}）
          </span>
          <span v-else class="location-unknown">位置获取中，请确保已开启定位并处于在线状态</span>
          <el-button size="small" @click="refreshNearby" :loading="nearbyLoading" style="margin-left:auto">
            刷新
          </el-button>
        </div>
        <!-- 高德地图展示配送员位置和附近订单 -->
        <div id="nearby-map" class="nearby-map" />
      </div>

      <div v-for="order in nearbyList" :key="order.id" class="task-card nearby-card">
        <div class="task-header">
          <span class="order-no">{{ order.orderNo }}</span>
          <el-tag type="success" size="small">距您 {{ order.distanceKm }} km</el-tag>
        </div>
        <div class="task-route">
          <div class="route-row">
            <el-icon color="#67C23A"><MapLocation /></el-icon>
            <div>
              <div class="route-label">取件地址</div>
              <div class="route-addr">{{ order.senderAddress }}</div>
            </div>
          </div>
          <div class="route-divider"></div>
          <div class="route-row">
            <el-icon color="#F56C6C"><MapLocation /></el-icon>
            <div>
              <div class="route-label">收件地址</div>
              <div class="route-addr">{{ order.receiverAddress }}</div>
            </div>
          </div>
        </div>
        <div class="task-info">
          <span>{{ order.itemType || '普通物品' }}</span>
          <el-tag v-if="order.requiredVehicleType" size="small" type="warning" style="margin-left:4px">
            {{ order.requiredVehicleType }}
          </el-tag>
          <span>{{ order.weight }} kg</span>
          <span class="earnings">预计收益 ¥{{ order.earnings }}</span>
        </div>
        <div class="task-actions">
          <el-button type="primary" @click="grabOrder(order)">立即抢单</el-button>
        </div>
      </div>

      <el-empty v-if="!nearbyLoading && nearbyList.length === 0" description="附近暂无可接订单" />
    </template>

    <!-- 普通任务列表 -->
    <template v-else>
      <div v-for="order in list" :key="order.id" class="task-card">
        <div class="task-header">
          <span class="order-no">{{ order.orderNo }}</span>
          <el-tag :type="statusTagType(order.status)" size="small">{{ order.statusDesc }}</el-tag>
        </div>
        <div class="task-route">
          <div class="route-row">
            <el-icon color="#67C23A"><MapLocation /></el-icon>
            <div>
              <div class="route-label">取件地址</div>
              <div class="route-addr">{{ order.senderAddress }}</div>
              <div class="route-contact">{{ order.senderName }} {{ order.senderPhone }}</div>
            </div>
          </div>
          <div class="route-divider"></div>
          <div class="route-row">
            <el-icon color="#F56C6C"><MapLocation /></el-icon>
            <div>
              <div class="route-label">收件地址</div>
              <div class="route-addr">{{ order.receiverAddress }}</div>
              <div class="route-contact">{{ order.receiverName }} {{ order.receiverPhone }}</div>
            </div>
          </div>
        </div>
        <div class="task-info">
          <span>{{ order.distanceKm }}km</span>
          <span>{{ order.itemType || '普通物品' }}</span>
          <span>¥{{ order.price }}</span>
        </div>
        <div class="task-actions">
          <el-button v-if="order.status === 1" type="primary" @click="acceptOrder(order)">接单</el-button>
          <el-button v-if="order.status === 1" type="danger" plain @click="rejectOrder(order)">拒单</el-button>
          <el-button v-if="order.status === 2" type="success" @click="pickupOrder(order)">取件并入库</el-button>
          <el-button v-if="order.status === 3" type="success" @click="startDeliver(order)">开始配送</el-button>
          <el-button v-if="order.status === 4" type="success" @click="finishOrder(order)">确认送达</el-button>
          <el-button @click="router.push(`/driver/orders/${order.id}`)">详情/导航</el-button>
          <el-button v-if="order.status >= 2 && order.status <= 4" type="warning"
                     @click="router.push(`/driver/anomaly/${order.id}`)">
            上报异常
          </el-button>
        </div>
      </div>

      <el-empty v-if="!loading && list.length === 0" description="暂无任务" />
      <el-pagination v-model:current-page="query.current" v-model:page-size="query.size"
        :total="total" layout="total, prev, pager, next" class="pagination" @change="loadList" />
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { orderApi } from '@/api/order'

const router = useRouter()
const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const activeTab = ref('nearby')
const query = reactive<any>({ current: 1, size: 10, status: 1, statusList: undefined })

const nearbyList = ref<any[]>([])
const nearbyLoading = ref(false)
const currentLocation = ref<{ lat: number; lng: number } | null>(null)
let nearbyMap: any = null
let nearbyTimer: number | null = null

function statusTagType(status: number) {
  return ['info', 'warning', '', 'primary', 'primary', 'success', 'info', 'danger', 'warning'][status] || ''
}

async function loadList() {
  loading.value = true
  if (activeTab.value === '24') {
    query.status = undefined
    query.statusList = [2, 3, 4, 8]
  } else {
    query.statusList = undefined
    query.status = activeTab.value === '1' ? 1 : 5
  }
  try {
    const res: any = await orderApi.driverOrders(query)
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

async function refreshNearby() {
  nearbyLoading.value = true
  try {
    nearbyList.value = (await orderApi.nearbyOrders()) as any[]
    updateNearbyMapMarkers()
  } catch {
    ElMessage.error('获取附近订单失败')
  } finally {
    nearbyLoading.value = false
  }
}

function initNearbyMap() {
  if (!(window as any).AMap || nearbyMap) return
  const AMap = (window as any).AMap
  nearbyMap = new AMap.Map('nearby-map', {
    zoom: 13,
    resizeEnable: true
  })
}

function updateNearbyMapMarkers() {
  if (!nearbyMap) return
  nearbyMap.clearMap()
  const AMap = (window as any).AMap

  // 配送员自身位置
  if (currentLocation.value) {
    const driverMarker = new AMap.Marker({
      position: [currentLocation.value.lng, currentLocation.value.lat],
      title: '我的位置',
      icon: new AMap.Icon({
        size: new AMap.Size(32, 32),
        image: 'https://webapi.amap.com/theme/v1.3/markers/n/mark_b.png',
        imageSize: new AMap.Size(32, 32)
      })
    })
    nearbyMap.add(driverMarker)
    nearbyMap.setCenter([currentLocation.value.lng, currentLocation.value.lat])
  }

  // 附近订单取件点标记
  nearbyList.value.forEach(order => {
    if (!order.senderLat || !order.senderLng) return
    const marker = new AMap.Marker({
      position: [Number(order.senderLng), Number(order.senderLat)],
      title: `订单 ${order.orderNo}，距您 ${order.distanceKm}km`
    })
    nearbyMap.add(marker)
  })

  if (nearbyList.value.length > 0 || currentLocation.value) {
    nearbyMap.setFitView()
  }
}

async function onTabChange(tab: string) {
  if (tab === 'nearby') {
    await nextTick()
    initNearbyMap()
    await refreshNearby()
    // 每30秒自动刷新一次
    if (!nearbyTimer) {
      nearbyTimer = window.setInterval(refreshNearby, 30000)
    }
  } else {
    if (nearbyTimer) { clearInterval(nearbyTimer); nearbyTimer = null }
    loadList()
  }
}

async function grabOrder(order: any) {
  await ElMessageBox.confirm(
    `确认抢单：${order.orderNo}？\n取件：${order.senderAddress}\n预计收益：¥${order.earnings}`,
    '确认抢单',
    { confirmButtonText: '立即抢单', cancelButtonText: '取消' }
  )
  await orderApi.accept(order.id)
  ElMessage.success('抢单成功！请尽快前往取件')
  refreshNearby()
}

async function acceptOrder(order: any) {
  await ElMessageBox.confirm(`确认接单：${order.orderNo}？`, '确认接单')
  await orderApi.accept(order.id)
  ElMessage.success('接单成功！请尽快前往取件')
  loadList()
}

async function rejectOrder(order: any) {
  const { value: reason } = await ElMessageBox.prompt(
    '请填写拒单原因（可选）',
    '确认拒单',
    {
      confirmButtonText: '确认拒单',
      cancelButtonText: '取消',
      inputPlaceholder: '如：超出配送范围、车辆故障等',
      confirmButtonClass: 'el-button--danger'
    }
  ).catch(() => ({ value: null as string | null }))
  if (reason === null) return  // 点了取消
  await orderApi.reject(order.id, reason || undefined)
  ElMessage.success('已拒单，系统将重新安排配送员')
  loadList()
}

async function pickupOrder(order: any) {
  const itemType = order.itemType || '普通物品'
  await ElMessageBox.confirm(
    `物品类型：${itemType}\n系统将根据物品类型自动分配最近仓库完成入库，请确认包裹已取到手中。`,
    '确认取件并入库',
    {
      confirmButtonText: '确认取件',
      cancelButtonText: '取消',
      type: 'info'
    }
  )
  const result: any = await orderApi.pickup(order.id)
  if (result?.warehouseName) {
    ElMessage.success(`取件成功！包裹已自动入库：${result.warehouseName}`)
  } else {
    ElMessage.success('取件成功！包裹已入库，请等待调度后开始配送')
  }
  loadList()
}

async function startDeliver(order: any) {
  await orderApi.startDeliver(order.id)
  ElMessage.success('已开始配送')
  loadList()
}

async function finishOrder(order: any) {
  await ElMessageBox.confirm('确认已送达收件地址？', '确认送达')
  await orderApi.finish(order.id)
  ElMessage.success('配送完成！')
  loadList()
}

onMounted(async () => {
  // 获取当前位置
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(pos => {
      currentLocation.value = { lat: pos.coords.latitude, lng: pos.coords.longitude }
    })
  }
  await nextTick()
  initNearbyMap()
  await refreshNearby()
  nearbyTimer = window.setInterval(refreshNearby, 30000)
})
</script>

<style scoped>
.task-card {
  background: #fff; border: 1px solid #e8e8e8; border-radius: 12px;
  padding: 16px; margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}
.task-header { display: flex; justify-content: space-between; margin-bottom: 12px; }
.order-no { font-weight: 500; color: #303133; }
.task-route { padding: 8px 0; }
.route-row { display: flex; gap: 12px; align-items: flex-start; }
.route-divider { height: 24px; width: 2px; background: #e8e8e8; margin: 4px 10px; }
.route-label { font-size: 12px; color: #909399; }
.route-addr { font-weight: 500; }
.route-contact { font-size: 13px; color: #606266; }
.task-info {
  display: flex; gap: 16px; font-size: 13px; color: #909399;
  padding: 8px 0; border-top: 1px solid #f5f7fa; margin-top: 8px;
}
.task-actions { display: flex; gap: 8px; padding-top: 12px; flex-wrap: wrap; }
.pagination { margin-top: 16px; justify-content: flex-end; }

.nearby-header { margin-bottom: 16px; }
.location-bar {
  display: flex; align-items: center; gap: 8px;
  padding: 10px 14px; background: #f0f7ff; border-radius: 8px; margin-bottom: 12px;
  font-size: 13px; color: #606266;
}
.location-unknown { color: #F56C6C; }
.nearby-map { width: 100%; height: 220px; border-radius: 8px; overflow: hidden; }
.nearby-card { border-left: 3px solid #409EFF; }
.earnings { color: #E6A23C; font-weight: 500; }
</style>
