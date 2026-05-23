<template>
  <div>
    <!-- 发布 / 编辑 公告 -->
    <el-card style="margin-bottom: 16px">
      <template #header>
        <span>{{ editingId ? '编辑公告' : '发布系统公告' }}</span>
      </template>
      <el-form :model="form" label-width="90px" style="max-width: 600px">
        <el-form-item label="公告标题">
          <el-input v-model="form.title" placeholder="请输入公告标题" />
        </el-form-item>
        <el-form-item label="公告内容">
          <el-input v-model="form.content" type="textarea" :rows="5" placeholder="请输入公告内容" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            {{ editingId ? '保存修改' : '发布公告（推送全体用户）' }}
          </el-button>
          <el-button v-if="editingId" @click="cancelEdit" style="margin-left: 8px">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 公告列表 -->
    <el-card>
      <template #header>
        <span>已发布公告</span>
      </template>
      <el-table :data="announcements" v-loading="loading" border stripe>
        <el-table-column label="标题" prop="title" min-width="160" />
        <el-table-column label="内容" prop="content" min-width="280" show-overflow-tooltip />
        <el-table-column label="发布时间" prop="createTime" width="180">
          <template #default="{ row }">
            {{ formatTime(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="startEdit(row)">编辑</el-button>
            <el-popconfirm
              title="确认删除该公告？"
              @confirm="handleDelete(row.id)"
            >
              <template #reference>
                <el-button type="danger" link>删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '@/api/stat'

const announcements = ref<any[]>([])
const loading = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ title: '', content: '' })

/**
 * 格式化后端返回的 LocalDateTime 数组为可读字符串
 * @param val - 后端返回的时间值（数组或字符串）
 * @returns 格式化后的时间字符串
 */
function formatTime(val: any): string {
  if (!val) return ''
  if (Array.isArray(val)) {
    const [y, mo, d, h = 0, m = 0, s = 0] = val
    return `${y}-${String(mo).padStart(2, '0')}-${String(d).padStart(2, '0')} ${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
  }
  return String(val).replace('T', ' ').substring(0, 19)
}

async function loadList() {
  loading.value = true
  try {
    const res: any = await adminApi.announcements()
    announcements.value = res || []
  } finally {
    loading.value = false
  }
}

async function handleSubmit() {
  if (!form.title.trim() || !form.content.trim()) {
    return ElMessage.warning('请填写完整的公告信息')
  }
  submitting.value = true
  try {
    if (editingId.value) {
      await adminApi.updateAnnouncement(editingId.value, { title: form.title, content: form.content })
      ElMessage.success('公告已更新')
    } else {
      await adminApi.sendAnnouncement({ title: form.title, content: form.content })
      ElMessage.success('公告发布成功，已推送给所有用户')
    }
    cancelEdit()
    await loadList()
  } finally {
    submitting.value = false
  }
}

function startEdit(row: any) {
  editingId.value = row.id
  form.title = row.title
  form.content = row.content
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function cancelEdit() {
  editingId.value = null
  form.title = ''
  form.content = ''
}

async function handleDelete(id: number) {
  await adminApi.deleteAnnouncement(id)
  ElMessage.success('删除成功')
  await loadList()
}

onMounted(loadList)
</script>
