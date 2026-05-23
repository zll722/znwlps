<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>车辆管理</span>
        <el-button type="primary" @click="openAdd">新增车辆</el-button>
      </div>
    </template>
    <el-table :data="list" v-loading="loading" stripe>
      <el-table-column prop="plateNo" label="车牌号" width="120" />
      <el-table-column prop="type" label="车辆类型" width="120" />
      <el-table-column prop="maxLoad" label="最大载重(kg)" width="130" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="['success','primary','warning'][row.status]">
            {{ ['空闲','配送中','维修中'][row.status] }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" />
      <el-table-column label="当前配送员" width="120">
        <template #default="{ row }">
          <span v-if="row.driverName">{{ row.driverName }}</span>
          <el-tag v-else type="info" size="small">未绑定</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="primary" @click="openBind(row)">绑定配送员</el-button>
          <el-button size="small" type="danger" @click="deleteItem(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination v-model:current-page="query.current" v-model:page-size="query.size"
      :total="total" layout="total, prev, pager, next" class="pagination" @change="loadList" />
  </el-card>

  <el-dialog v-model="formVisible" :title="form.id ? '编辑车辆' : '新增车辆'" width="420px">
    <el-form :model="form" label-width="100px">
      <el-form-item label="车牌号"><el-input v-model="form.plateNo" /></el-form-item>
      <el-form-item label="车辆类型">
        <el-select v-model="form.type" placeholder="请选择">
          <el-option label="普通快递车" value="普通快递车" />
          <el-option label="冷链车" value="冷链车" />
          <el-option label="货车" value="货车" />
          <el-option label="医药冷链车" value="医药冷链车" />
          <el-option label="专业安保车" value="专业安保车" />
        </el-select>
      </el-form-item>
      <el-form-item label="最大载重(kg)"><el-input-number v-model="form.maxLoad" :min="1" /></el-form-item>
      <el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="formVisible = false">取消</el-button>
      <el-button type="primary" @click="saveItem">保存</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="bindVisible" title="绑定配送员" width="400px" @open="loadDrivers">
    <el-form label-width="90px">
      <el-form-item label="当前绑定">
        <span v-if="currentVehicle?.driverName" style="color:#67c23a">{{ currentVehicle.driverName }}</span>
        <span v-else style="color:#909399">未绑定</span>
      </el-form-item>
      <el-form-item label="选择配送员">
        <el-select
          v-model="bindDriverId"
          filterable
          clearable
          placeholder="搜索配送员姓名"
          style="width:100%"
          :loading="driversLoading"
          no-data-text="暂无配送员"
        >
          <el-option
            v-for="d in drivers"
            :key="d.id"
            :label="`${d.realName || d.username}${d.workArea ? '（' + d.workArea + '）' : ''}`"
            :value="d.id"
          />
        </el-select>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="bindVisible = false">取消</el-button>
      <el-button type="danger" @click="unbindDriver" :disabled="!currentVehicle?.driverName">解绑</el-button>
      <el-button type="primary" @click="bindDriver">确认绑定</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api/stat'
import { userApi } from '@/api/user'

const list = ref<any[]>([])
const total = ref(0)
const loading = ref(false)
const query = reactive({ current: 1, size: 10 })
const formVisible = ref(false)
const bindVisible = ref(false)
const bindDriverId = ref<number | null>(null)
const currentVehicle = ref<any>(null)
const drivers = ref<any[]>([])
const driversLoading = ref(false)
const form = reactive<any>({ id: null, plateNo: '', type: '', maxLoad: 50, remark: '' })

async function loadList() {
  loading.value = true
  try {
    const res: any = await adminApi.vehicles(query)
    list.value = res.records
    total.value = res.total
  } finally { loading.value = false }
}

function openAdd() {
  Object.assign(form, { id: null, plateNo: '', type: '', maxLoad: 50, remark: '' })
  formVisible.value = true
}

function openEdit(row: any) {
  Object.assign(form, row)
  formVisible.value = true
}

async function loadDrivers() {
  driversLoading.value = true
  try {
    const res: any = await userApi.adminDrivers({ current: 1, size: 200 })
    drivers.value = res.records || []
  } finally {
    driversLoading.value = false
  }
}

function openBind(row: any) {
  currentVehicle.value = row
  bindDriverId.value = null
  bindVisible.value = true
}

async function saveItem() {
  if (form.id) await adminApi.updateVehicle(form.id, form)
  else await adminApi.addVehicle(form)
  ElMessage.success('保存成功')
  formVisible.value = false
  loadList()
}

async function deleteItem(row: any) {
  await ElMessageBox.confirm('确认删除该车辆？', '提示', { type: 'warning' })
  await adminApi.deleteVehicle(row.id)
  ElMessage.success('删除成功')
  loadList()
}

async function bindDriver() {
  if (!bindDriverId.value) return ElMessage.warning('请选择配送员')
  await adminApi.bindDriver(currentVehicle.value.id, bindDriverId.value)
  ElMessage.success('绑定成功')
  bindVisible.value = false
  loadList()
}

async function unbindDriver() {
  await adminApi.unbindDriver(currentVehicle.value.id)
  ElMessage.success('解绑成功')
  bindVisible.value = false
  loadList()
}

onMounted(loadList)
</script>
<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
