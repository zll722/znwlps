<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>仓库管理</span>
        <el-button type="primary" @click="openAdd">新增仓库</el-button>
      </div>
    </template>
    <el-table :data="list" v-loading="loading" stripe>
      <el-table-column prop="name" label="仓库名称" />
      <el-table-column prop="address" label="地址" show-overflow-tooltip />
      <el-table-column prop="capacity" label="容量(件)" width="100" />
      <el-table-column prop="manager" label="负责人" width="100" />
      <el-table-column prop="phone" label="联系电话" width="130" />
      <el-table-column prop="type" label="仓库类型" width="110">
        <template #default="{ row }">
          <el-tag :type="['','warning','primary','danger'][row.type] || ''" size="small">
            {{ ['普通仓','冷藏仓','大件仓','医药仓'][row.type] ?? '普通仓' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status ? 'success' : 'info'">{{ row.status ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="success" @click="viewStock(row)">库存</el-button>
          <el-button size="small" type="danger" @click="deleteItem(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="query.current" v-model:page-size="query.size"
      :total="total" layout="total, prev, pager, next" class="pagination" @change="loadList" />
  </el-card>

  <el-dialog v-model="formVisible" :title="form.id ? '编辑仓库' : '新增仓库'" width="500px">
    <el-form :model="form" label-width="90px">
      <el-form-item label="仓库名称"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="仓库地址"><el-input v-model="form.address" /></el-form-item>
      <el-form-item label="容量(件)"><el-input-number v-model="form.capacity" :min="1" /></el-form-item>
      <el-form-item label="负责人"><el-input v-model="form.manager" /></el-form-item>
      <el-form-item label="联系电话"><el-input v-model="form.phone" /></el-form-item>
      <el-form-item label="仓库类型">
        <el-select v-model="form.type" style="width:100%">
          <el-option :value="0" label="普通仓库" />
          <el-option :value="1" label="冷藏仓库" />
          <el-option :value="2" label="大件仓库" />
          <el-option :value="3" label="医药仓库" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="formVisible = false">取消</el-button>
      <el-button type="primary" @click="saveItem">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="stockVisible" title="仓库库存" width="700px">
    <el-tabs v-model="stockTab">
      <el-tab-pane label="当前在库订单" name="instock">
        <el-table :data="inStockOrders" size="small" empty-text="暂无在库订单">
          <el-table-column prop="orderNo" label="订单号" min-width="170" />
          <el-table-column prop="itemName" label="物品描述" min-width="120" />
          <el-table-column prop="inTime" label="入库时间" min-width="150">
            <template #default="{ row }">{{ formatStockTime(row.inTime) }}</template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="全部库存记录" name="all">
        <el-table :data="stockList" size="small">
          <el-table-column prop="orderNo" label="订单号" min-width="170" />
          <el-table-column prop="itemName" label="物品描述" />
          <el-table-column prop="quantity" label="数量" width="70" />
          <el-table-column prop="status" label="状态" width="80">
            <template #default="{ row }">
              <el-tag :type="row.status ? 'success' : 'info'" size="small">{{ row.status ? '在库' : '已出库' }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api/stat'

const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ current: 1, size: 10 })
const formVisible = ref(false)
const stockVisible = ref(false)
const stockList = ref<any[]>([])
const inStockOrders = ref<any[]>([])
const stockTab = ref('instock')
const form = reactive<any>({ id: null, name: '', address: '', capacity: 1000, manager: '', phone: '', status: 1, type: 0 })

function formatStockTime(t: string) {
  return t ? t.replace('T', ' ').substring(0, 16) : '-'
}

async function loadList() {
  loading.value = true
  try {
    const res: any = await adminApi.warehouses(query)
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

function openAdd() {
  Object.assign(form, { id: null, name: '', address: '', capacity: 1000, manager: '', phone: '', status: 1, type: 0 })
  formVisible.value = true
}

function openEdit(row: any) {
  Object.assign(form, row)
  formVisible.value = true
}

async function saveItem() {
  if (form.id) await adminApi.updateWarehouse(form.id, form)
  else await adminApi.addWarehouse(form)
  ElMessage.success('保存成功')
  formVisible.value = false
  loadList()
}

async function deleteItem(row: any) {
  await ElMessageBox.confirm('确认删除该仓库？', '提示', { type: 'warning' })
  await adminApi.deleteWarehouse(row.id)
  ElMessage.success('删除成功')
  loadList()
}

async function viewStock(row: any) {
  const [all, inStock] = await Promise.all([
    adminApi.warehouseStock(row.id) as Promise<any[]>,
    adminApi.warehouseInStockOrders(row.id) as Promise<any[]>
  ])
  stockList.value = all
  inStockOrders.value = inStock
  stockTab.value = 'instock'
  stockVisible.value = true
}

onMounted(loadList)
</script>
<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
