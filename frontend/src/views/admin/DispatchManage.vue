<template>
  <el-row :gutter="16">
    <el-col :span="15">
      <el-card>
        <template #header><span>派单记录</span></template>
        <el-table :data="logs" v-loading="loading" stripe size="small">
          <el-table-column prop="orderNo" label="订单号" width="160" show-overflow-tooltip />
          <el-table-column label="配送员" width="100">
            <template #default="{ row }">
              {{ row.driverName || '-' }}
            </template>
          </el-table-column>
          <el-table-column label="派单策略" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="row.strategy === 2 ? 'warning' : (row.strategy === 1 ? 'success' : '')">
                {{ ['距离优先', '负载均衡', 'AI辅助'][row.strategy] ?? '-' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="结果" width="72" align="center">
            <template #default="{ row }">
              <el-tag :type="row.result ? 'success' : 'danger'" size="small">
                {{ row.result ? '成功' : '失败' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="failReason" label="失败原因" min-width="140" show-overflow-tooltip />
          <el-table-column label="AI建议" min-width="120" show-overflow-tooltip>
            <template #default="{ row }">
              <span v-if="row.aiAdvice" class="ai-advice">{{ formatAiAdvice(row.aiAdvice) }}</span>
              <span v-else class="text-muted">-</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="派单时间" width="160">
            <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100" align="center">
            <template #default="{ row }">
              <el-button
                v-if="!row.result"
                size="small"
                type="primary"
                @click="retryDispatch(row.orderId)"
              >重新派单</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination v-model:current-page="logQuery.current" v-model:page-size="logQuery.size"
          :total="logTotal" layout="total, prev, pager, next" class="pagination" @change="loadLogs" />
      </el-card>
    </el-col>
    <el-col :span="9">
      <el-card>
        <template #header><span>派单规则配置</span></template>
        <div v-for="rule in rules" :key="rule.id" class="rule-item">
          <el-form :model="rule" label-width="100px" size="small">
            <el-form-item label="规则名称">
              <el-tag :type="rule.isActive ? 'success' : 'info'">{{ rule.ruleName }}</el-tag>
            </el-form-item>
            <el-form-item label="派单策略">
              <el-select v-model="rule.strategy" style="width:100%">
                <el-option label="距离优先" :value="0" />
                <el-option label="负载均衡" :value="1" />
                <el-option label="混合策略(AI)" :value="2" />
              </el-select>
            </el-form-item>
            <el-form-item label="最大距离(km)">
              <el-input-number v-model="rule.maxDistKm" :min="1" :max="50" />
            </el-form-item>
            <el-form-item label="超时时间(分)">
              <el-input-number v-model="rule.timeoutMin" :min="1" :max="30" />
            </el-form-item>
            <el-form-item label="重试次数">
              <el-input-number v-model="rule.retryCount" :min="1" :max="10" />
            </el-form-item>
            <el-form-item label="是否启用">
              <el-switch v-model="rule.isActive" :active-value="1" :inactive-value="0" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="saveRule(rule)">保存规则</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api/stat'

const logs = ref<any[]>([])
const logTotal = ref(0)
const loading = ref(false)
const rules = ref<any[]>([])
const logQuery = reactive({ current: 1, size: 10 })

async function loadLogs() {
  loading.value = true
  try {
    const res: any = await adminApi.dispatchLogs(logQuery)
    logs.value = res.records
    logTotal.value = res.total
  } finally { loading.value = false }
}

async function loadRules() {
  rules.value = await adminApi.dispatchRules() as any[]
}

async function saveRule(rule: any) {
  await adminApi.updateRule(rule.id, rule)
  ElMessage.success('规则保存成功')
}

async function retryDispatch(orderId: number) {
  await adminApi.manualDispatch(orderId)
  ElMessage.success('派单指令已下发')
  loadLogs()
}

function formatTime(t: string) {
  if (!t) return '-'
  return t.replace('T', ' ').slice(0, 16)
}

function formatAiAdvice(advice: string) {
  if (!advice) return '-'
  try {
    const obj = JSON.parse(advice)
    return obj.reason || obj.advice || advice
  } catch {
    return advice
  }
}

onMounted(() => {
  loadLogs()
  loadRules()
})
</script>

<style scoped>
.pagination { margin-top: 12px; justify-content: flex-end; }
.rule-item { border-bottom: 1px solid #f0f0f0; padding: 12px 0; }
.rule-item:last-child { border-bottom: none; }
.ai-advice { color: #E6A23C; font-size: 12px; }
.text-muted { color: #C0C4CC; }
</style>
