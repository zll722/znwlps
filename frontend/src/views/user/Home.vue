<template>
  <div class="user-home">
    <!-- 欢迎横幅 -->
    <div class="welcome-banner">
      <div class="banner-left">
        <div class="banner-greeting">你好，{{ userStore.userInfo?.realName || '用户' }}</div>
        <div class="banner-sub">欢迎使用智能物流配送系统，快速寄件，安心等待。</div>
        <el-button type="primary" size="large" class="banner-btn" @click="router.push('/user/place-order')">
          <el-icon><Plus /></el-icon>
          立即寄件
        </el-button>
      </div>
      <div class="banner-stats">
        <div class="bs-item" v-for="stat in statCards" :key="stat.label">
          <div class="bs-value" :style="{ color: stat.color }">{{ stat.value }}</div>
          <div class="bs-label">{{ stat.label }}</div>
        </div>
      </div>
    </div>

    <!-- 快捷功能 -->
    <el-row :gutter="16" style="margin-top:20px">
      <el-col :span="6" v-for="action in quickActions" :key="action.label">
        <div class="quick-card" @click="router.push(action.path)">
          <el-icon :size="32" :color="action.color"><component :is="action.icon" /></el-icon>
          <div class="quick-label">{{ action.label }}</div>
          <div class="quick-desc">{{ action.desc }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 最近订单 -->
    <el-card style="margin-top:20px">
      <template #header>
        <div class="card-header">
          <span>最近订单</span>
          <el-link type="primary" @click="router.push('/user/orders')">查看全部</el-link>
        </div>
      </template>
      <el-table :data="recentOrders" v-loading="loading" stripe>
        <el-table-column prop="orderNo" label="订单号" width="200" />
        <el-table-column prop="receiverAddress" label="收件地址" show-overflow-tooltip />
        <el-table-column prop="price" label="运费" width="90">
          <template #default="{ row }">¥{{ row.price }}</template>
        </el-table-column>
        <el-table-column prop="statusDesc" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ row.statusDesc }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80">
          <template #default="{ row }">
            <el-button size="small" link type="primary" @click="router.push(`/user/orders/${row.id}`)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && recentOrders.length === 0" description="暂无订单记录" :image-size="80" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/store/user'
import { orderApi } from '@/api/order'

const router = useRouter()
const userStore = useUserStore()
const recentOrders = ref<any[]>([])
const loading = ref(false)

const quickActions = [
  { label: '立即寄件', desc: '快速下单发货', icon: 'Van', color: '#409EFF', path: '/user/place-order' },
  { label: '我的订单', desc: '查看订单详情', icon: 'List', color: '#67C23A', path: '/user/orders' },
  { label: '地址管理', desc: '管理收寄地址', icon: 'Location', color: '#E6A23C', path: '/user/address' },
  { label: '个人中心', desc: '账户信息设置', icon: 'User', color: '#909399', path: '/user/profile' }
]

const statCards = computed(() => [
  { label: '进行中', value: recentOrders.value.filter(o => o.status >= 1 && o.status <= 4).length, color: '#409EFF' },
  { label: '已完成', value: recentOrders.value.filter(o => o.status === 5).length, color: '#67C23A' },
  { label: '已取消', value: recentOrders.value.filter(o => o.status === 6).length, color: '#F56C6C' }
])

function statusTagType(status: number) {
  return ['info', 'warning', '', 'primary', 'primary', 'success', 'info', 'danger', 'warning'][status] || ''
}

async function loadOrders() {
  loading.value = true
  try {
    const res: any = await orderApi.myOrders({ current: 1, size: 5 })
    recentOrders.value = res.records
  } finally { loading.value = false }
}

onMounted(loadOrders)
</script>

<style scoped>
.user-home {}

.welcome-banner {
  background: linear-gradient(135deg, #1a56db 0%, #3b82f6 50%, #60a5fa 100%);
  border-radius: 12px;
  padding: 32px 36px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #fff;
}

.banner-greeting {
  font-size: 1.8rem;
  font-weight: 700;
  margin-bottom: 8px;
}

.banner-sub {
  font-size: 14px;
  opacity: 0.85;
  margin-bottom: 24px;
}

.banner-btn {
  background: rgba(255,255,255,0.2);
  border-color: rgba(255,255,255,0.5);
  color: #fff;
  font-size: 15px;
}
.banner-btn:hover {
  background: rgba(255,255,255,0.35);
  border-color: #fff;
  color: #fff;
}

.banner-stats {
  display: flex;
  gap: 40px;
}

.bs-item {
  text-align: center;
  background: rgba(255,255,255,0.15);
  border-radius: 10px;
  padding: 16px 24px;
  min-width: 80px;
}

.bs-value {
  font-size: 2rem;
  font-weight: 700;
  color: #fff;
  line-height: 1;
}

.bs-label {
  font-size: 12px;
  color: rgba(255,255,255,0.8);
  margin-top: 6px;
}

.quick-card {
  background: #fff;
  border-radius: 10px;
  padding: 20px 16px;
  text-align: center;
  cursor: pointer;
  border: 1px solid #e4e7ed;
  transition: all 0.2s;
  box-shadow: 0 2px 8px rgba(0,0,0,0.04);
}

.quick-card:hover {
  transform: translateY(-3px);
  box-shadow: 0 8px 24px rgba(0,0,0,0.1);
  border-color: #c6e0ff;
}

.quick-label {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-top: 10px;
}

.quick-desc {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
