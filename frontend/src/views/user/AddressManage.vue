<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>收货地址管理</span>
        <el-button type="primary" @click="openAdd">添加新地址</el-button>
      </div>
    </template>

    <div v-for="addr in list" :key="addr.id" class="address-item">
      <div class="address-main">
        <div class="address-top">
          <span class="receiver">{{ addr.receiver }}</span>
          <span class="phone">{{ addr.phone }}</span>
          <el-tag v-if="addr.isDefault" type="success" size="small">默认</el-tag>
        </div>
        <div class="address-detail">{{ addr.province }}{{ addr.city }}{{ addr.district }}{{ addr.detail }}</div>
      </div>
      <div class="address-actions">
        <el-button text @click="setDefault(addr)" :disabled="addr.isDefault == 1">设为默认</el-button>
        <el-button text @click="openEdit(addr)">编辑</el-button>
        <el-button text type="danger" @click="deleteAddr(addr)">删除</el-button>
      </div>
    </div>
    <el-empty v-if="list.length === 0" description="暂无收货地址" />
  </el-card>

  <el-dialog
    v-model="formVisible"
    :title="form.id ? '编辑地址' : '新增地址'"
    width="540px"
    @opened="onDialogOpened"
    @closed="onDialogClosed"
  >
    <el-form ref="formRef" :model="form" :rules="addressRules" label-width="90px">
      <el-form-item label="收件人" prop="receiver">
        <el-input v-model="form.receiver" />
      </el-form-item>
      <el-form-item label="手机号" prop="phone">
        <el-input v-model="form.phone" />
      </el-form-item>
      <el-form-item label="地址搜索" prop="district">
        <el-autocomplete
          v-model="searchAddr"
          :fetch-suggestions="fetchSuggestions"
          placeholder="输入地址关键词搜索，或点击下方地图选点"
          style="width:100%"
          :trigger-on-focus="false"
          highlight-first-item
          @select="onAddrSelect"
          @clear="clearLocation"
          clearable
        >
          <template #default="{ item }">
            <div class="addr-sug">
              <span class="addr-sug-name">{{ item.name }}</span>
              <span class="addr-sug-district">{{ item.district }}</span>
            </div>
          </template>
        </el-autocomplete>
      </el-form-item>
      <!-- 地图选点 -->
      <el-form-item>
        <div id="addr-edit-map" class="addr-edit-map"></div>
        <div class="map-hint">点击地图可精确选点，地址自动反解析</div>
      </el-form-item>
      <!-- 门牌补充 -->
      <el-form-item label="门牌补充">
        <el-input v-model="form.detail" placeholder="如：3栋1单元101室（可选）" />
      </el-form-item>
      <el-form-item label="设为默认">
        <el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="formVisible = false">取消</el-button>
      <el-button type="primary" @click="saveAddr">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { userApi } from '@/api/user'

const list = ref<any[]>([])
const formVisible = ref(false)
const formRef = ref<FormInstance>()

const form = reactive<any>({
  id: null,
  receiver: '',
  phone: '',
  province: '',
  city: '',
  district: '',
  detail: '',
  lat: null as number | null,
  lng: null as number | null,
  isDefault: 0
})

/** 搜索框显示值（不直接写入 form，选中后回填 form.district 等字段） */
const searchAddr = ref('')

const addressRules = {
  receiver: [
    { required: true, message: '请填写收件人姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '姓名长度2-20字符', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请填写手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  district: [{ required: true, message: '请搜索并选择地址', trigger: 'change' }]
}

// ===== AMap 相关 =====
let mapInstance: any = null
let markerInstance: any = null
let autoCompleteInstance: any = null
let geocoderInstance: any = null

function getAMap(): any {
  return (window as any).AMap
}

/** 对话框 opened 事件：DOM 已就绪，初始化地图 */
function onDialogOpened() {
  nextTick(() => initMap())
}

/** 对话框 closed 事件：销毁地图实例，防止内存泄漏 */
function onDialogClosed() {
  if (mapInstance) {
    mapInstance.destroy()
    mapInstance = null
    markerInstance = null
    autoCompleteInstance = null
    geocoderInstance = null
  }
}

function initMap() {
  const AMap = getAMap()
  if (!AMap) return

  mapInstance = new AMap.Map('addr-edit-map', {
    zoom: 14,
    resizeEnable: true,
    center: form.lng && form.lat ? [form.lng, form.lat] : [116.3975, 39.9087]
  })

  geocoderInstance = new AMap.Geocoder({ city: '全国', radius: 500 })
  autoCompleteInstance = new AMap.AutoComplete({ city: '全国' })

  // 如果已有坐标（编辑模式），直接放标记
  if (form.lng && form.lat) {
    placeMarker(form.lng, form.lat)
  }

  // 点击地图：反地理编码，更新地址
  mapInstance.on('click', (e: any) => {
    const { lng, lat } = e.lnglat
    form.lat = lat
    form.lng = lng
    placeMarker(lng, lat)
    reverseGeocode(lng, lat)
  })
}

/** 在地图上放置/移动标记 */
function placeMarker(lng: number, lat: number) {
  const AMap = getAMap()
  if (!AMap || !mapInstance) return
  if (markerInstance) {
    markerInstance.setPosition([lng, lat])
  } else {
    markerInstance = new AMap.Marker({ position: [lng, lat], map: mapInstance })
  }
  mapInstance.setCenter([lng, lat])
}

/** 反地理编码：坐标 → 地址文字，按字段拆分写入 */
function reverseGeocode(lng: number, lat: number) {
  if (!geocoderInstance) return
  geocoderInstance.getAddress([lng, lat], (status: string, result: any) => {
    if (status === 'complete' && result.regeocode) {
      const info = result.regeocode.addressComponent
      const formattedAddr: string = result.regeocode.formattedAddress || ''
      // province/city/district 均 VARCHAR(30)，单独字段均在限制内
      form.province = (info.province || '').substring(0, 30)
      form.city = (info.city || info.province || '').substring(0, 30)
      form.district = (info.district || '').substring(0, 30)
      // 街道+门牌写入 detail（VARCHAR(200)），由用户进一步补充
      form.detail = `${info.street || ''}${info.streetNumber || ''}`
      searchAddr.value = formattedAddr
    }
  })
}

/** AutoComplete 搜索建议 */
function fetchSuggestions(query: string, callback: (suggestions: any[]) => void) {
  if (!query || query.length < 2) { callback([]); return }
  const ac = autoCompleteInstance || (() => {
    const AMap = getAMap()
    if (!AMap) return null
    autoCompleteInstance = new AMap.AutoComplete({ city: '全国' })
    return autoCompleteInstance
  })()
  if (!ac) { callback([]); return }
  ac.search(query, (status: string, result: any) => {
    if (status === 'complete' && result.tips?.length > 0) {
      const tips = result.tips
        .filter((t: any) => t.location)
        .map((t: any) => ({
          value: t.district ? `${t.district}${t.name}` : t.name,
          name: t.name,
          district: t.district || '',
          location: t.location
        }))
      callback(tips)
    } else {
      callback([])
    }
  })
}

/** 搜索结果选中：回填表单字段并定位地图
 *  item.district = AMap 返回的"省市区"串，如"北京市朝阳区"，≤30字符
 *  item.name     = POI 名称，如"望京SOHO"，写入 detail（VARCHAR(200)）
 */
function onAddrSelect(item: any) {
  form.province = ''
  form.city = ''
  form.district = (item.district || '').substring(0, 30)
  form.detail = item.name || ''
  form.lat = item.location.lat
  form.lng = item.location.lng
  searchAddr.value = item.value
  if (mapInstance) {
    placeMarker(item.location.lng, item.location.lat)
  }
}

/** 清除搜索时重置坐标 */
function clearLocation() {
  form.lat = null
  form.lng = null
  form.district = ''
  form.province = ''
  form.city = ''
}

// ===== 列表操作 =====
async function loadList() {
  list.value = await userApi.listAddresses() as any[]
}

function openAdd() {
  Object.assign(form, {
    id: null, receiver: '', phone: '',
    province: '', city: '', district: '', detail: '',
    lat: null, lng: null, isDefault: 0
  })
  searchAddr.value = ''
  formVisible.value = true
}

function openEdit(addr: any) {
  Object.assign(form, addr)
  // 拼接已有地址文本回填搜索框
  searchAddr.value = `${addr.province || ''}${addr.city || ''}${addr.district || ''}`
  formVisible.value = true
}

async function saveAddr() {
  await formRef.value?.validate()
  if (form.id) {
    await userApi.updateAddress(form.id, form)
  } else {
    await userApi.addAddress(form)
  }
  ElMessage.success('保存成功')
  formVisible.value = false
  loadList()
}

async function deleteAddr(addr: any) {
  await ElMessageBox.confirm('确认删除该地址？', '提示', { type: 'warning' })
  await userApi.deleteAddress(addr.id)
  ElMessage.success('删除成功')
  loadList()
}

async function setDefault(addr: any) {
  await userApi.updateAddress(addr.id, { ...addr, isDefault: 1 })
  ElMessage.success('已设为默认地址')
  loadList()
}

onMounted(loadList)
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.address-item {
  display: flex; align-items: center; justify-content: space-between;
  padding: 16px; border: 1px solid #e8e8e8; border-radius: 8px; margin-bottom: 12px;
}
.address-top { display: flex; align-items: center; gap: 12px; margin-bottom: 6px; }
.receiver { font-weight: 500; }
.phone { color: #606266; font-size: 14px; }
.address-detail { color: #909399; font-size: 14px; }
.address-actions { display: flex; gap: 8px; flex-shrink: 0; }

.addr-edit-map {
  width: 100%; height: 180px;
  border-radius: 6px; overflow: hidden;
  border: 1px solid #e8e8e8;
}
.map-hint { font-size: 12px; color: #909399; margin-top: 4px; }

.addr-sug { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.addr-sug-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.addr-sug-district { font-size: 12px; color: #909399; margin-left: 8px; flex-shrink: 0; }
</style>
