<template>
  <div class="ad-page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-input v-model="keyword" placeholder="搜索广告标题" clearable style="width: 240px" @keyup.enter="load" />
        <div style="flex: 1" />
        <el-button type="primary" @click="openDialog()">新增广告</el-button>
      </div>

      <el-table :data="list" stripe style="margin-top: 16px">
        <el-table-column label="ID" prop="id" width="70" />
        <el-table-column label="图片" width="110">
          <template #default="{ row }">
            <el-image :src="row.imageUrl" :preview-src-list="[row.imageUrl]" fit="cover" style="width: 90px; height: 50px; border-radius: 4px" />
          </template>
        </el-table-column>
        <el-table-column label="标题" prop="title" min-width="160" />
        <el-table-column label="链接" prop="linkUrl" min-width="200" show-overflow-tooltip />
        <el-table-column label="排序" prop="sortOrder" width="80" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间范围" min-width="200">
          <template #default="{ row }">
            <div style="font-size: 12px; color: #909399">
              {{ row.startTime?.slice(0, 16) || '不限' }} ~ {{ row.endTime?.slice(0, 16) || '不限' }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="primary" @click="openPlacement(row)">投放</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        style="margin-top: 16px; justify-content: flex-end"
        background
        layout="total, prev, pager, next"
        :total="total"
        :page-size="pageSize"
        v-model:current-page="pageNum"
        @current-change="load"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑广告' : '新增广告'" width="760px" @close="resetForm">
      <el-form :model="form" label-width="90px">
        <el-divider content-position="left">基本信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="标题" required>
              <el-input v-model="form.title" placeholder="广告标题" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="图片" required>
              <el-input v-model="form.imageUrl" placeholder="图片 URL" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="链接">
              <el-input v-model="form.linkUrl" placeholder="点击跳转链接（选填）" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="时间范围">
              <el-date-picker v-model="timeRange" type="datetimerange" start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-divider content-position="left">其他</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="form.sortOrder" :min="0" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="placementVisible" :title="`投放管理 — ${currentAd?.title || ''}`" width="700px">
      <div style="margin-bottom: 12px">
        <el-tag type="info" style="margin-right: 8px">选择广告位</el-tag>
      </div>
      <div style="margin-bottom: 16px">
        <el-select v-model="placementPositionId" placeholder="选择要投放到哪个广告位" style="width: 260px">
          <el-option v-for="p in positions" :key="p.id" :label="`${p.name} (${p.code})`" :value="p.id" />
        </el-select>
        <el-select v-model="placementStoreId" placeholder="店铺（空=全部）" clearable style="width: 220px; margin-left: 12px">
          <el-option v-for="s in stores" :key="s.id" :label="s.storeName" :value="s.id" />
        </el-select>
      </div>

      <div v-if="placementPositionId">
        <el-table :data="currentPlacements" border size="small">
          <el-table-column label="投放ID" prop="id" width="80" />
          <el-table-column label="店铺" width="120">
            <template #default="{ row }">
              {{ row.storeId ? (storeMap[row.storeId] || '-') : '全部店铺' }}
            </template>
          </el-table-column>
          <el-table-column label="排序" prop="sortOrder" width="80" />
          <el-table-column label="时间" min-width="180">
            <template #default="{ row }">
              <span style="font-size: 12px">{{ row.startTime?.slice(0, 16) || '不限' }} ~ {{ row.endTime?.slice(0, 16) || '不限' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="110">
            <template #default="{ row }">
              <el-tooltip v-if="!canRevoke(row)" :content="revokeReason(row)" placement="top">
                <el-button link type="danger" disabled>移除</el-button>
              </el-tooltip>
              <el-button v-else link type="danger" @click="removePlacement(row)">撤销投放</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div style="margin-top: 16px; padding-top: 16px; border-top: 1px solid #ebeef5">
          <strong>添加投放：</strong>
          <el-input-number v-model="newSortOrder" :min="1" style="margin-left: 12px" />
          <el-button type="primary" style="margin-left: 12px" @click="addPlacement">添加当前广告到此位置</el-button>
        </div>
      </div>
      <template #footer>
        <el-button @click="placementVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, watch, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageAds, saveAd, updateAd, deleteAd, listAdPositions, listPlacements, batchPlacements, deletePlacement as removePlacementApi } from '@/api/biz/ad'
import { getStoreList } from '@/api/biz/system'
import { useUserStore } from '@/store/modules/user'

const userStore = useUserStore()

const list = ref<any[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const keyword = ref('')

const dialogVisible = ref(false)
const placementVisible = ref(false)
const form = reactive<any>({})
const timeRange = ref<any[]>([])

const positions = ref<any[]>([])
const stores = ref<any[]>([])
const storeMap = computed(() => {
  const m: any = {}
  stores.value.forEach(s => m[s.id] = s.storeName)
  return m
})

const currentAd = ref<any>(null)
const placementPositionId = ref<number | null>(null)
const placementStoreId = ref<number | null>(null)
const currentPlacements = ref<any[]>([])
const newSortOrder = ref(1)

async function load() {
  const res: any = await pageAds({ pageNum: pageNum.value, pageSize: pageSize.value, keyword: keyword.value || undefined })
  list.value = res.data.records || []
  total.value = res.data.total || 0
}

async function loadPositions() {
  const res: any = await listAdPositions()
  positions.value = res.data || []
}

async function loadStores() {
  try {
    const res: any = await getStoreList()
    stores.value = res.data || []
  } catch {
    stores.value = []
  }
}

async function openDialog(row?: any) {
  resetForm()
  if (row) {
    Object.assign(form, row)
    if (row.startTime) timeRange.value[0] = row.startTime?.replace('T', ' ').slice(0, 19)
    if (row.endTime) timeRange.value[1] = row.endTime?.replace('T', ' ').slice(0, 19)
  } else {
    form.status = 1
    form.sortOrder = 0
  }
  dialogVisible.value = true
}

function resetForm() {
  Object.keys(form).forEach(k => delete form[k])
  timeRange.value = []
}

async function submit() {
  if (!form.title || !form.imageUrl) {
    ElMessage.warning('标题和图片必填')
    return
  }
  form.startTime = timeRange.value?.[0] || null
  form.endTime = timeRange.value?.[1] || null
  if (form.id) {
    await updateAd(form)
    ElMessage.success('已更新')
  } else {
    await saveAd(form)
    ElMessage.success('已创建')
  }
  dialogVisible.value = false
  load()
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定删除广告「${row.title}」？相关投放记录也会一起删除`, '确认', { type: 'warning' })
  await deleteAd(row.id)
  ElMessage.success('已删除')
  load()
}

function openPlacement(row: any) {
  currentAd.value = row
  placementPositionId.value = null
  placementStoreId.value = null
  currentPlacements.value = []
  placementVisible.value = true
}

watch(placementPositionId, async () => {
  if (!placementPositionId.value) { currentPlacements.value = []; return }
  const res: any = await listPlacements(placementPositionId.value)
  currentPlacements.value = (res.data || []).filter((p: any) => p.adId === currentAd.value.id)
})

async function addPlacement() {
  if (!placementPositionId.value) { ElMessage.warning('先选广告位'); return }
  await batchPlacements({
    positionId: placementPositionId.value,
    storeId: placementStoreId.value || null,
    adIds: [currentAd.value.id],
    sortOrders: [newSortOrder.value]
  })
  ElMessage.success('已添加投放')
  const res: any = await listPlacements(placementPositionId.value)
  currentPlacements.value = (res.data || []).filter((p: any) => p.adId === currentAd.value.id)
}

function canRevoke(row: any): boolean {
  const u = userStore.userInfo
  if (!u) return false
  const roleCode: string | undefined = u.roleCode
  if (roleCode === 'SUPER_ADMIN' || roleCode === 'HQ_ADMIN') return true
  if (!row.storeId) return false
  return u.storeId != null && u.storeId === row.storeId
}

function revokeReason(row: any): string {
  const u = userStore.userInfo
  if (!u) return '请先登录'
  const roleCode: string | undefined = u.roleCode
  if (roleCode === 'SUPER_ADMIN' || roleCode === 'HQ_ADMIN') return ''
  if (!row.storeId) return '全局投放仅总部管理员可撤销'
  return '无权限撤销其他店铺的投放'
}

async function removePlacement(row: any) {
  await ElMessageBox.confirm('确定撤销该投放？', '确认', { type: 'warning' })
  try {
    await removePlacementApi(row.id)
    ElMessage.success('已撤销投放')
  } catch (e: any) {
    const msg = e?.response?.data?.msg || e?.message || '操作失败'
    ElMessage.error(msg)
    return
  }
  const res: any = await listPlacements(placementPositionId.value)
  currentPlacements.value = (res.data || []).filter((p: any) => p.adId === currentAd.value.id)
}

onMounted(() => {
  load()
  loadPositions()
  loadStores()
})
</script>
