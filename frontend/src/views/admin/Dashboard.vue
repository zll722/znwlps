<template>
  <div class="dashboard">
    <!-- 核心指标卡片 -->
    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="card in statCards" :key="card.label">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-inner">
            <el-icon :size="40" :color="card.color" class="stat-icon">
              <component :is="card.icon" />
            </el-icon>
            <div class="stat-info">
              <div class="stat-value">{{ card.value }}</div>
              <div class="stat-label">{{ card.label }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="16">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>近7天订单趋势</span>
              <el-radio-group v-model="chartDays" size="small" @change="loadOrderChart">
                <el-radio-button :value="7">7天</el-radio-button>
                <el-radio-button :value="30">30天</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div ref="orderChartRef" style="height:300px"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header><span>订单状态分布</span></template>
          <div ref="statusChartRef" style="height:300px"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 配送员排行 & 快速操作 -->
    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card>
          <template #header><span>配送员业绩排行</span></template>
          <el-table :data="driverRank" size="small">
            <el-table-column type="index" label="排名" width="60" />
            <el-table-column prop="driverName" label="姓名" />
            <el-table-column prop="totalOrders" label="完单数" />
            <el-table-column prop="rating" label="评分">
              <template #default="{ row }">
                <el-rate :model-value="row.rating" disabled size="small" allow-half />
              </template>
            </el-table-column>
            <el-table-column prop="onlineStatus" label="状态">
              <template #default="{ row }">
                <el-tag :type="row.onlineStatus ? 'success' : 'info'" size="small">
                  {{ row.onlineStatus ? '在线' : '离线' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>AI 订单预测</span>
              <el-button v-if="forecastData" text size="small" @click="forecastData = null">重新预测</el-button>
            </div>
          </template>
          <div v-if="!forecastData" style="text-align:center;padding:40px 30px">
            <el-icon size="48" color="#c0c4cc" style="display:block;margin-bottom:12px"><MagicStick /></el-icon>
            <p style="color:#909399;margin-bottom:16px;font-size:13px">基于历史订单数据，AI 预测明日各时段订单量</p>
            <el-button type="primary" @click="loadForecast" :loading="forecastLoading">
              <el-icon><MagicStick /></el-icon>
              获取AI预测报告
            </el-button>
          </div>
          <div v-else class="forecast-container">
            <el-alert :title="forecastData.summary" type="info" :closable="false" style="margin-bottom:12px" />
            <div ref="forecastChartRef" style="height:180px"></div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { statApi, adminApi } from '@/api/stat'

const overview = ref<any>({})
const driverRank = ref<any[]>([])
const forecastData = ref<any>(null)
const forecastLoading = ref(false)
const chartDays = ref(7)
const orderChartRef = ref<HTMLElement>()
const statusChartRef = ref<HTMLElement>()
const forecastChartRef = ref<HTMLElement>()
let orderChart: echarts.ECharts | null = null
let statusChart: echarts.ECharts | null = null
let forecastChart: echarts.ECharts | null = null

const statCards = ref([
  { label: '今日订单', value: 0, icon: 'List', color: '#409EFF' },
  { label: '在线配送员', value: 0, icon: 'User', color: '#67C23A' },
  { label: '异常订单', value: 0, icon: 'Warning', color: '#F56C6C' },
  { label: '完成率', value: '0%', icon: 'TrendCharts', color: '#E6A23C' }
])

async function loadOverview() {
  const data: any = await statApi.overview()
  overview.value = data
  statCards.value[0].value = data.todayOrders
  statCards.value[1].value = data.onlineDrivers
  statCards.value[2].value = data.anomalyOrders
  statCards.value[3].value = data.finishRate + '%'
}

async function loadOrderChart() {
  const data: any = await statApi.orderStat(chartDays.value)
  const daily = data.dailyOrders || []
  await nextTick()
  if (!orderChart && orderChartRef.value) {
    orderChart = echarts.init(orderChartRef.value)
  }
  orderChart?.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: daily.map((d: any) => d.date) },
    yAxis: { type: 'value' },
    series: [{
      name: '订单量',
      type: 'line',
      smooth: true,
      data: daily.map((d: any) => d.count),
      areaStyle: { color: 'rgba(64,158,255,0.1)' },
      lineStyle: { color: '#409EFF' },
      itemStyle: { color: '#409EFF' }
    }]
  })
}

async function loadDriverRank() {
  driverRank.value = await statApi.driverRank()
}

async function loadStatusChart() {
  const data: any = overview.value
  await nextTick()
  if (!statusChart && statusChartRef.value) {
    statusChart = echarts.init(statusChartRef.value)
  }
  statusChart?.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: '60%',
      data: [
        { value: data.finishedOrders || 0, name: '已完成' },
        { value: (data.totalOrders || 0) - (data.finishedOrders || 0) - (data.anomalyOrders || 0), name: '进行中' },
        { value: data.anomalyOrders || 0, name: '异常' }
      ]
    }]
  })
}

async function loadForecast() {
  forecastLoading.value = true
  try {
    const result: any = await adminApi.aiForecast()
    let parsed: any = null
    if (typeof result === 'string') {
      const match = result.match(/\{[\s\S]*\}/)
      if (match) {
        try { parsed = JSON.parse(match[0]) } catch { parsed = null }
      }
    } else if (typeof result === 'object') {
      parsed = result
    }
    if (parsed) {
      forecastData.value = parsed
      await nextTick()
      renderForecastChart(parsed.forecast || [])
    }
  } finally {
    forecastLoading.value = false
  }
}

function renderForecastChart(items: any[]) {
  if (!forecastChartRef.value) return
  if (!forecastChart) forecastChart = echarts.init(forecastChartRef.value)
  forecastChart.setOption({
    tooltip: { trigger: 'axis', formatter: (p: any) => `${p[0].name}<br/>预测订单量：${p[0].value}` },
    grid: { top: 20, bottom: 30, left: 40, right: 20 },
    xAxis: { type: 'category', data: items.map((i: any) => i.period), axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      type: 'bar',
      data: items.map((i: any) => i.predicted_count),
      itemStyle: {
        color: (p: any) => {
          const trend = items[p.dataIndex]?.trend || ''
          if (trend.includes('上升')) return '#67C23A'
          if (trend.includes('下降')) return '#F56C6C'
          return '#409EFF'
        },
        borderRadius: [4, 4, 0, 0]
      },
      label: { show: true, position: 'top', fontSize: 11 }
    }]
  })
}

onMounted(async () => {
  await loadOverview()
  await loadStatusChart()
  await loadOrderChart()
  await loadDriverRank()
})
</script>

<style scoped>
.dashboard { padding: 0; }
.stat-row { }
.stat-card { border-radius: 8px; }
.stat-inner { display: flex; align-items: center; gap: 16px; padding: 8px 0; }
.stat-icon { flex-shrink: 0; }
.stat-value { font-size: 1.8rem; font-weight: bold; color: #303133; }
.stat-label { font-size: 13px; color: #909399; margin-top: 4px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.forecast-container { padding: 4px 0; }
</style>
