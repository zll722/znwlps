<template>
  <div>
    <el-row :gutter="16">
      <el-col :span="16">
        <el-card v-loading="chartsLoading">
          <template #header>
            <div class="card-header">
              <span>订单量统计</span>
              <el-radio-group v-model="days" @change="loadCharts" size="small">
                <el-radio-button :value="7">7天</el-radio-button>
                <el-radio-button :value="30">30天</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div ref="barChartRef" style="height:320px"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card v-loading="chartsLoading">
          <template #header><span>营收统计</span></template>
          <div v-if="revenue" class="revenue-card">
            <div class="revenue-item">
              <div class="revenue-value">¥{{ revenue.totalRevenue }}</div>
              <div class="revenue-label">总营收</div>
            </div>
            <el-divider />
            <div class="revenue-item">
              <div class="revenue-value">{{ revenue.orderCount }}</div>
              <div class="revenue-label">付款订单</div>
            </div>
            <el-divider />
            <div class="revenue-item">
              <div class="revenue-value">¥{{ revenue.avgPrice }}</div>
              <div class="revenue-label">平均单价</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card v-loading="chartsLoading">
          <template #header><span>各时段订单分布</span></template>
          <div ref="hourChartRef" style="height:300px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>配送员实时位置热力图</span>
              <el-button size="small" @click="loadHeatmap">刷新</el-button>
            </div>
          </template>
          <div style="position:relative;height:300px;border-radius:8px;overflow:hidden">
            <div id="heatmap-container" style="width:100%;height:100%"></div>
            <div v-if="heatmapEmpty" class="heatmap-empty">
              <el-icon size="32" color="#c0c4cc"><Location /></el-icon>
              <p>暂无配送员位置数据</p>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { statApi } from '@/api/stat'
import { Location } from '@element-plus/icons-vue'

const days = ref(7)
const revenue = ref<any>(null)
const chartsLoading = ref(false)
const heatmapEmpty = ref(false)
const barChartRef = ref<HTMLElement>()
const hourChartRef = ref<HTMLElement>()
let barChart: echarts.ECharts | null = null
let hourChart: echarts.ECharts | null = null
let amapInstance: any = null
let heatmapLayer: any = null

async function loadCharts() {
  chartsLoading.value = true
  const [orderData, revData] = await Promise.all([
    statApi.orderStat(days.value) as Promise<any>,
    statApi.revenue(days.value) as Promise<any>
  ]).finally(() => { chartsLoading.value = false })
  revenue.value = revData

  await nextTick()
  if (!barChart && barChartRef.value) barChart = echarts.init(barChartRef.value)
  barChart?.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: (orderData.dailyOrders || []).map((d: any) => d.date) },
    yAxis: { type: 'value' },
    series: [{
      name: '订单量', type: 'bar', barRadius: [4, 4, 0, 0],
      data: (orderData.dailyOrders || []).map((d: any) => d.count),
      itemStyle: { color: '#409EFF' }
    }]
  })

  if (!hourChart && hourChartRef.value) hourChart = echarts.init(hourChartRef.value)
  hourChart?.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: (orderData.hourlyOrders || []).map((d: any) => d.hour + '时') },
    yAxis: { type: 'value' },
    series: [{
      name: '订单量', type: 'bar',
      data: (orderData.hourlyOrders || []).map((d: any) => d.count),
      itemStyle: { color: '#67C23A' }
    }]
  })
}

async function loadHeatmap() {
  if (typeof (window as any).AMap === 'undefined') return
  const AMap = (window as any).AMap

  let points: any[] = []
  try {
    points = await statApi.heatmap() as any[]
  } catch { points = [] }

  heatmapEmpty.value = !points || points.length === 0

  await nextTick()
  if (!amapInstance) {
    amapInstance = new AMap.Map('heatmap-container', {
      zoom: 11,
      center: [116.3975, 39.9085],
      mapStyle: 'amap://styles/normal'
    })
  }

  if (heatmapLayer) {
    heatmapLayer.setDataSet({ data: [], max: 100 })
  }

  if (points && points.length > 0) {
    // 根据实际数据点自动调整地图中心和缩放
    if (points.length === 1) {
      amapInstance.setCenter([points[0].lng, points[0].lat])
      amapInstance.setZoom(13)
    } else {
      const lngs = points.map((p: any) => p.lng)
      const lats = points.map((p: any) => p.lat)
      const centerLng = (Math.min(...lngs) + Math.max(...lngs)) / 2
      const centerLat = (Math.min(...lats) + Math.max(...lats)) / 2
      amapInstance.setCenter([centerLng, centerLat])
      amapInstance.setBounds(
        new AMap.Bounds(
          [Math.min(...lngs) - 0.1, Math.min(...lats) - 0.1],
          [Math.max(...lngs) + 0.1, Math.max(...lats) + 0.1]
        )
      )
    }

    if (!heatmapLayer) {
      heatmapLayer = new AMap.HeatMap(amapInstance, {
        radius: 40,
        opacity: [0, 0.9],
        gradient: { 0.4: '#0288d1', 0.65: '#f57c00', 1: '#d32f2f' }
      })
    }
    heatmapLayer.setDataSet({
      data: points.map((p: any) => ({ lng: p.lng, lat: p.lat, count: p.weight || 1 })),
      max: Math.max(...points.map((p: any) => p.weight || 1), 1)
    })
    heatmapLayer.show()
  }
}

onMounted(async () => {
  await loadCharts()
  await loadHeatmap()
})
</script>
<style scoped>
.card-header { display: flex; align-items: center; justify-content: space-between; }
.revenue-card { padding: 8px 0; }
.revenue-item { text-align: center; padding: 12px 0; }
.revenue-value { font-size: 1.6rem; font-weight: bold; color: #409EFF; }
.revenue-label { font-size: 13px; color: #909399; margin-top: 4px; }
.heatmap-empty {
  position: absolute; top: 0; left: 0; right: 0; bottom: 0;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  background: rgba(255,255,255,0.85); pointer-events: none;
}
.heatmap-empty p { color: #909399; font-size: 13px; margin-top: 8px; }
</style>
