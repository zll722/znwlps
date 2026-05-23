<template>
  <div class="place-order">
    <el-row :gutter="20">
      <el-col :span="14">
        <el-card>
          <template #header><span>填写寄件信息</span></template>
          <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
            <el-divider content-position="left">
              寄件方信息
              <el-button v-if="savedAddresses.length" text type="primary" size="small" style="margin-left:8px" @click="openAddrPicker('sender')">从地址簿选择</el-button>
            </el-divider>
            <el-form-item label="寄件人" prop="senderName">
              <el-input v-model="form.senderName" placeholder="寄件人姓名" />
            </el-form-item>
            <el-form-item label="联系电话" prop="senderPhone">
              <el-input v-model="form.senderPhone" placeholder="寄件人手机号" />
            </el-form-item>
            <el-form-item label="寄件地址" prop="senderAddress">
              <el-autocomplete
                v-model="form.senderAddress"
                :fetch-suggestions="(q, cb) => fetchAddressSuggestions(q, cb, 'sender')"
                placeholder="输入地址关键词搜索"
                style="width:100%"
                :trigger-on-focus="false"
                highlight-first-item
                @select="(item: any) => onAddressSelect(item, 'sender')"
                @clear="() => { form.senderLat = null; form.senderLng = null }"
                clearable
              >
                <template #default="{ item }">
                  <div class="addr-suggestion">
                    <span class="addr-name">{{ item.name }}</span>
                    <span class="addr-district">{{ item.district }}</span>
                  </div>
                </template>
              </el-autocomplete>
            </el-form-item>

            <el-divider content-position="left">
              收件方信息
              <el-button v-if="savedAddresses.length" text type="primary" size="small" style="margin-left:8px" @click="openAddrPicker('receiver')">从地址簿选择</el-button>
            </el-divider>
            <el-form-item label="收件人" prop="receiverName">
              <el-input v-model="form.receiverName" placeholder="收件人姓名" />
            </el-form-item>
            <el-form-item label="联系电话" prop="receiverPhone">
              <el-input v-model="form.receiverPhone" placeholder="收件人手机号" />
            </el-form-item>
            <el-form-item label="收件地址" prop="receiverAddress">
              <el-autocomplete
                v-model="form.receiverAddress"
                :fetch-suggestions="(q, cb) => fetchAddressSuggestions(q, cb, 'receiver')"
                placeholder="输入地址关键词搜索"
                style="width:100%"
                :trigger-on-focus="false"
                highlight-first-item
                @select="(item: any) => onAddressSelect(item, 'receiver')"
                @clear="() => { form.receiverLat = null; form.receiverLng = null }"
                clearable
              >
                <template #default="{ item }">
                  <div class="addr-suggestion">
                    <span class="addr-name">{{ item.name }}</span>
                    <span class="addr-district">{{ item.district }}</span>
                  </div>
                </template>
              </el-autocomplete>
            </el-form-item>

            <el-divider content-position="left">物品信息</el-divider>
            <el-row :gutter="12">
              <el-col :span="12">
                <el-form-item label="物品类型">
                  <el-select v-model="form.itemType" placeholder="请选择" style="width:100%">
                    <el-option-group label="普通配送">
                      <el-option label="文件/资料" value="文件资料" />
                      <el-option label="电子产品" value="电子产品" />
                      <el-option label="服装鞋帽" value="服装鞋帽" />
                      <el-option label="贵重物品" value="贵重物品" />
                      <el-option label="其他" value="其他" />
                    </el-option-group>
                    <el-option-group label="冷链配送（冷链车）">
                      <el-option label="生鲜食品" value="生鲜食品" />
                      <el-option label="冷冻食品" value="冷冻食品" />
                    </el-option-group>
                    <el-option-group label="大件配送（货车）">
                      <el-option label="大件货物" value="大件货物" />
                      <el-option label="家具家电" value="家具家电" />
                    </el-option-group>
                    <el-option-group label="专业配送（医药冷链车）">
                      <el-option label="医疗药品" value="医疗药品" />
                    </el-option-group>
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="重量(kg)">
                  <el-input-number v-model="form.weight" :min="0.1" :max="500" :precision="1" style="width:100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="备注">
              <el-input v-model="form.remark" type="textarea" placeholder="例如：易碎品，轻拿轻放" />
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>

      <el-col :span="10">
        <el-card class="price-card">
          <template #header><span>费用预估</span></template>
          <div class="price-detail">
            <div class="price-row">
              <span>配送距离</span>
              <span>{{ estimate.distanceKm || '-' }} km</span>
            </div>
            <div class="price-row">
              <span>物品重量</span>
              <span>{{ form.weight }} kg</span>
            </div>
            <el-divider />
            <div class="price-total">
              <span>预估运费</span>
              <span class="price-value">¥ {{ estimate.price || '--' }}</span>
            </div>
          </div>
          <el-button type="primary" style="width:100%;margin-top:16px" size="large"
                     @click="submitOrder" :loading="submitting">
            提交订单
          </el-button>
          <div class="price-note">
            <el-icon><InfoFilled /></el-icon>
            <span>基础运费8元，超5km每km加1.5元，超5kg每kg加2元</span>
          </div>
          <el-alert v-if="coldChainTip" type="warning" :closable="false" style="margin-top:10px;font-size:12px">
            {{ coldChainTip }}
          </el-alert>
        </el-card>
      </el-col>
    </el-row>

  <!-- 支付确认弹窗 -->
  <el-dialog v-model="payDialogVisible" title="确认支付" width="420px" :close-on-click-modal="false">
    <div v-if="createdOrder" class="pay-dialog-body">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="订单编号">{{ createdOrder.orderNo }}</el-descriptions-item>
        <el-descriptions-item label="寄件地址">{{ createdOrder.senderAddress }}</el-descriptions-item>
        <el-descriptions-item label="收件地址">{{ createdOrder.receiverAddress }}</el-descriptions-item>
        <el-descriptions-item label="配送距离">{{ createdOrder.distanceKm }} km</el-descriptions-item>
        <el-descriptions-item label="物品重量">{{ createdOrder.weight }} kg</el-descriptions-item>
      </el-descriptions>
      <div class="pay-total">
        <span>应付运费</span>
        <span class="pay-amount">¥ {{ createdOrder.price }}</span>
      </div>
    </div>
    <template #footer>
      <el-button @click="payLater">暂不支付</el-button>
      <el-button type="primary" :loading="paying" @click="doPay">确认支付</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="addrPickerVisible" title="选择地址" width="480px">
    <div
      v-for="addr in savedAddresses"
      :key="addr.id"
      class="addr-pick-item"
      @click="pickAddress(addr)"
    >
      <div class="addr-pick-top">
        <span class="addr-pick-receiver">{{ addr.receiver }}</span>
        <span class="addr-pick-phone">{{ addr.phone }}</span>
        <el-tag v-if="addr.isDefault" type="success" size="small">默认</el-tag>
      </div>
      <div class="addr-pick-detail">{{ addr.province }}{{ addr.city }}{{ addr.district }}{{ addr.detail }}</div>
    </div>
  </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import { orderApi } from '@/api/order'
import { userApi } from '@/api/user'
import { useUserStore } from '@/store/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const estimate = ref<any>({})
const estimating = ref(false)
const submitting = ref(false)
const payDialogVisible = ref(false)
const paying = ref(false)
const createdOrder = ref<any>(null)

const savedAddresses = ref<any[]>([])
const addrPickerVisible = ref(false)
const addrPickerTarget = ref<'sender' | 'receiver'>('receiver')

onMounted(async () => {
  try {
    savedAddresses.value = await userApi.listAddresses() as any[]
  } catch {}
})

const form = reactive({
  senderName: userStore.userInfo?.realName || '',
  senderPhone: '',
  senderAddress: '',
  senderLat: null as number | null,
  senderLng: null as number | null,
  receiverName: '',
  receiverPhone: '',
  receiverAddress: '',
  receiverLat: null as number | null,
  receiverLng: null as number | null,
  itemType: '其他',
  weight: 1,
  remark: ''
})

const rules = {
  senderName: [{ required: true, message: '请填写寄件人姓名' }],
  senderPhone: [{ required: true, message: '请填写寄件人手机' }],
  senderAddress: [{ required: true, message: '请填写寄件地址' }],
  receiverName: [{ required: true, message: '请填写收件人姓名' }],
  receiverPhone: [{ required: true, message: '请填写收件人手机' }],
  receiverAddress: [{ required: true, message: '请填写收件地址' }]
}

let autoCompleteInstance: any = null

function getAutoComplete(): Promise<any> {
  return new Promise((resolve, reject) => {
    if (typeof (window as any).AMap === 'undefined') {
      reject(new Error('地图服务未加载'))
      return
    }
    if (autoCompleteInstance) {
      resolve(autoCompleteInstance)
      return
    }
    autoCompleteInstance = new (window as any).AMap.AutoComplete({ city: '全国' })
    resolve(autoCompleteInstance)
  })
}

function fetchAddressSuggestions(
  query: string,
  callback: (suggestions: any[]) => void,
  _side: 'sender' | 'receiver'
) {
  if (!query || query.length < 2) {
    callback([])
    return
  }
  getAutoComplete()
    .then(ac => {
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
    })
    .catch(() => callback([]))
}

function onAddressSelect(item: any, side: 'sender' | 'receiver') {
  const lat: number = item.location.lat
  const lng: number = item.location.lng
  if (side === 'sender') {
    form.senderLat = lat
    form.senderLng = lng
    if (form.receiverLat) doEstimate()
  } else {
    form.receiverLat = lat
    form.receiverLng = lng
    if (form.senderLat) doEstimate()
  }
}

async function doEstimate() {
  if (!form.senderLat || !form.senderLng || !form.receiverLat || !form.receiverLng) return
  estimating.value = true
  try {
    estimate.value = await orderApi.estimate(form)
  } finally {
    estimating.value = false
  }
}

async function submitOrder() {
  try {
    await formRef.value?.validate()
  } catch {
    ElMessage.warning('请检查表单，填写所有必填项')
    return
  }
  if (!form.senderLat || !form.senderLng) {
    ElMessage.warning('寄件地址尚未定位成功，请输入更详细的地址（如省市区+街道门牌）后重新预估')
    return
  }
  if (!form.receiverLat || !form.receiverLng) {
    ElMessage.warning('收件地址尚未定位成功，请输入更详细的地址（如省市区+街道门牌）后重新预估')
    return
  }
  submitting.value = true
  try {
    const order: any = await orderApi.create(form)
    createdOrder.value = order
    payDialogVisible.value = true
  } finally {
    submitting.value = false
  }
}

async function doPay() {
  paying.value = true
  try {
    await orderApi.pay(createdOrder.value.id)
    payDialogVisible.value = false
    ElMessage.success('支付成功！等待配送员接单')
    router.push('/user/orders')
  } finally {
    paying.value = false
  }
}

function payLater() {
  payDialogVisible.value = false
  ElMessage.info('订单已保存，可在"我的订单"中稍后支付')
  router.push('/user/orders')
}

function openAddrPicker(target: 'sender' | 'receiver') {
  if (savedAddresses.value.length === 0) {
    ElMessage.info('暂无已保存地址，请前往"地址管理"添加')
    return
  }
  addrPickerTarget.value = target
  addrPickerVisible.value = true
}

function geocodeAddress(address: string, target: 'sender' | 'receiver'): Promise<void> {
  return new Promise<void>((resolve) => {
    if (typeof (window as any).AMap === 'undefined') { resolve(); return }
    const geocoder = new (window as any).AMap.Geocoder({ city: '全国' })
    geocoder.getLocation(address, (status: string, result: any) => {
      if (status === 'complete' && result.geocodes?.length > 0) {
        const loc = result.geocodes[0].location
        if (target === 'receiver') {
          form.receiverLat = loc.lat
          form.receiverLng = loc.lng
        } else {
          form.senderLat = loc.lat
          form.senderLng = loc.lng
        }
      }
      resolve()
    })
  })
}

async function pickAddress(addr: any) {
  const fullAddr = `${addr.province || ''}${addr.city || ''}${addr.district || ''}${addr.detail}`
  const target = addrPickerTarget.value
  if (target === 'receiver') {
    form.receiverName = addr.receiver
    form.receiverPhone = addr.phone
    form.receiverAddress = fullAddr
    form.receiverLat = addr.lat ? Number(addr.lat) : null
    form.receiverLng = addr.lng ? Number(addr.lng) : null
  } else {
    form.senderName = addr.receiver
    form.senderPhone = addr.phone
    form.senderAddress = fullAddr
    form.senderLat = addr.lat ? Number(addr.lat) : null
    form.senderLng = addr.lng ? Number(addr.lng) : null
  }
  addrPickerVisible.value = false
  if (!addr.lat || !addr.lng) {
    await geocodeAddress(fullAddr, target)
  }
  if (form.senderLat && form.receiverLat) doEstimate()
}

watch(() => form.weight, () => doEstimate(), { immediate: false })

const coldChainTip = computed(() => {
  const t = form.itemType
  if (t === '生鲜食品' || t === '冷冻食品') return '冷链配送：系统将自动安排冷藏仓库中转，并使用冷链车配送，确保全程温控'
  if (t === '大件货物' || t === '家具家电') return '大件配送：系统将安排货车及大件仓库，请确保已注明物品尺寸'
  if (t === '医疗药品') return '医药冷链：系统将安排医药专用冷链车和医药仓库，符合药品运输规范'
  if (t === '贵重物品') return '贵重品配送：系统将安排专业安保车辆，建议在备注中注明估值'
  return ''
})
</script>

<style scoped>
.place-order {}
.price-card {}
.price-detail { padding: 8px 0; }
.price-row { display: flex; justify-content: space-between; padding: 8px 0; color: #606266; }
.price-total { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; font-weight: 500; }
.price-value { font-size: 1.8rem; font-weight: bold; color: #F56C6C; }
.price-note { display: flex; align-items: center; gap: 6px; font-size: 12px; color: #909399; margin-top: 12px; }
.addr-suggestion { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.addr-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.addr-district { font-size: 12px; color: #909399; margin-left: 8px; flex-shrink: 0; }
.addr-pick-item {
  padding: 12px 16px; border: 1px solid #e8e8e8; border-radius: 6px;
  margin-bottom: 10px; cursor: pointer; transition: border-color .2s, background .2s;
}
.addr-pick-item:hover { border-color: #409eff; background: #f0f7ff; }
.addr-pick-top { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }
.addr-pick-receiver { font-weight: 500; }
.addr-pick-phone { color: #606266; font-size: 14px; }
.addr-pick-detail { color: #909399; font-size: 13px; }
.pay-dialog-body { padding: 4px 0 12px; }
.pay-total { display: flex; justify-content: space-between; align-items: center; margin-top: 20px; font-size: 15px; font-weight: 500; }
.pay-amount { font-size: 1.8rem; font-weight: bold; color: #F56C6C; }
</style>
