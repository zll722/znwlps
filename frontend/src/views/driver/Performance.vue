<template>
  <div v-loading="loading">
  <div v-if="perf">
    <el-row :gutter="16">
      <el-col :span="6" v-for="card in statCards" :key="card.label">
        <el-card class="stat-card" shadow="hover">
          <div class="stat-inner">
            <el-icon :size="40" :color="card.color"><component :is="card.icon" /></el-icon>
            <div>
              <div class="stat-value">{{ card.value }}</div>
              <div class="stat-label">{{ card.label }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card>
          <template #header><span>综合评分</span></template>
          <div style="text-align:center;padding:20px 0">
            <el-rate :model-value="perf.rating" disabled allow-half size="large" />
            <div style="font-size:2rem;font-weight:bold;color:#E6A23C;margin-top:12px">
              {{ perf.rating }}
            </div>
            <div style="color:#909399">基于全部评价</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span>最近评价</span></template>
          <div v-for="review in perf.recentReviews" :key="review.id" class="review-item">
            <div class="review-header">
              <el-rate :model-value="review.rating" disabled size="small" allow-half />
              <span class="review-time">{{ formatTime(review.createTime) }}</span>
            </div>
            <div v-if="review.content" class="review-content">{{ review.content }}</div>
          </div>
          <el-empty v-if="!perf.recentReviews?.length" description="暂无评价" />
        </el-card>
      </el-col>
    </el-row>
  </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { statApi } from '@/api/stat'
import dayjs from 'dayjs'

const perf = ref<any>(null)
const loading = ref(false)

const statCards = computed(() => perf.value ? [
  { label: '累计完单', value: perf.value.totalOrders, icon: 'Checked', color: '#409EFF' },
  { label: '今日完单', value: perf.value.todayOrders, icon: 'Van', color: '#67C23A' },
  { label: '综合评分', value: perf.value.rating, icon: 'Star', color: '#E6A23C' },
  { label: '累计收益', value: `¥${perf.value.totalIncome?.toFixed(2) || '0.00'}`, icon: 'Money', color: '#F56C6C' }
] : [])

function formatTime(t: string) {
  return t ? dayjs(t).format('MM-DD HH:mm') : ''
}

async function loadData() {
  loading.value = true
  try {
    perf.value = await statApi.driverPerformance()
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.stat-card { }
.stat-inner { display: flex; align-items: center; gap: 16px; padding: 8px 0; }
.stat-value { font-size: 1.6rem; font-weight: bold; }
.stat-label { font-size: 12px; color: #909399; margin-top: 4px; }
.review-item { padding: 12px 0; border-bottom: 1px solid #f5f7fa; }
.review-header { display: flex; justify-content: space-between; align-items: center; }
.review-time { font-size: 12px; color: #c0c4cc; }
.review-content { font-size: 13px; color: #606266; margin-top: 4px; }
</style>
