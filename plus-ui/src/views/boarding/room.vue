<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="房间编号/名称" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.roomType" placeholder="房间类型" clearable style="width:130px">
              <el-option v-for="item in roomTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-select v-model="queryParams.petType" placeholder="适用宠物" clearable style="width:130px">
              <el-option v-for="item in petTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:120px">
              <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增房间</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="roomNo" label="房间编号" width="120" />
        <el-table-column prop="roomName" label="房间名称" min-width="140" show-overflow-tooltip />
        <el-table-column label="房间类型" width="110">
          <template #default="{ row }">{{ row.roomTypeName || labelOf(roomTypeOptions, row.roomType) }}</template>
        </el-table-column>
        <el-table-column label="适用宠物" width="110">
          <template #default="{ row }">{{ row.petTypeName || labelOf(petTypeOptions, row.petType) }}</template>
        </el-table-column>
        <el-table-column label="面积(㎡)" width="100">
          <template #default="{ row }">{{ row.area == null ? '-' : row.area }}</template>
        </el-table-column>
        <el-table-column label="价格/天" width="110">
          <template #default="{ row }">{{ row.dailyPrice == null ? '-' : '¥' + formatMoney(row.dailyPrice) }}</template>
        </el-table-column>
        <el-table-column label="价格/小时" width="110">
          <template #default="{ row }">{{ row.hourlyPrice == null ? '-' : '¥' + formatMoney(row.hourlyPrice) }}</template>
        </el-table-column>
        <el-table-column label="可容纳" width="90">
          <template #default="{ row }">{{ (row.capacity ?? 1) + ' 只' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">{{ row.statusName || labelOf(statusOptions, row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="设施描述" min-width="150" show-overflow-tooltip />
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="720px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="房间编号" prop="roomNo"><el-input v-model="form.roomNo" placeholder="如 R001" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="房间名称" prop="roomName"><el-input v-model="form.roomName" placeholder="如 1号猫房" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="房间类型" prop="roomType">
              <el-select v-model.number="form.roomType" style="width:100%">
                <el-option v-for="item in roomTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适用宠物" prop="petType">
              <el-select v-model.number="form.petType" style="width:100%">
                <el-option v-for="item in petTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="面积(㎡)"><el-input-number v-model="form.area" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="可容纳(只)"><el-input-number v-model="form.capacity" :min="1" :max="99" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="价格/天" prop="dailyPrice"><el-input-number v-model="form.dailyPrice" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="价格/小时"><el-input-number v-model="form.hourlyPrice" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="状态">
          <el-select v-model.number="form.status" style="width:100%">
            <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="设施描述"><el-input v-model="form.description" type="textarea" :rows="2" placeholder="如 独立空调、监控、地暖" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getRoomPage, createRoom, updateRoom, deleteRoom } from '@/api/biz/boarding'
import { formatMoney } from '@/utils/format'

const roomTypeOptions = [
  { label: '标准间', value: 1 },
  { label: '豪华间', value: 2 },
  { label: '套房', value: 3 }
]
const petTypeOptions = [
  { label: '猫', value: 1 },
  { label: '狗', value: 2 },
  { label: '通用', value: 3 }
]
const statusOptions = [
  { label: '空闲', value: 0 },
  { label: '使用中', value: 1 },
  { label: '维护中', value: 2 }
]
function labelOf(options: Array<{ label: string; value: number }>, value: any) {
  if (value === null || value === undefined) return '-'
  return options.find((o) => o.value === value)?.label || '-'
}
function statusTag(s: number) {
  return ({ 0: 'success', 1: 'danger', 2: 'info' } as Record<number, string>)[s] || 'info'
}

const loading = ref(false)
const submitting = ref(false)
const showDialog = ref(false)
const dialogTitle = ref('')
const formRef = ref<FormInstance>()
const total = ref(0)
const tableData = ref<any[]>([])

const queryParams = reactive({
  keyword: '',
  roomType: undefined as number | undefined,
  petType: undefined as number | undefined,
  status: undefined as number | undefined,
  pageNum: 1,
  pageSize: 10
})

const form = reactive<any>({
  id: null,
  roomNo: '',
  roomName: '',
  roomType: 1,
  petType: 3,
  area: undefined,
  dailyPrice: 0,
  hourlyPrice: undefined,
  capacity: 1,
  status: 0,
  description: '',
  remark: ''
})

const rules = {
  roomNo: [{ required: true, message: '请输入房间编号', trigger: 'blur' }],
  roomName: [{ required: true, message: '请输入房间名称', trigger: 'blur' }],
  roomType: [{ required: true, message: '请选择房间类型', trigger: 'change' }],
  petType: [{ required: true, message: '请选择适用宠物', trigger: 'change' }],
  dailyPrice: [{ required: true, message: '请输入日价', trigger: 'blur' }]
}

function buildQuery() {
  const params: any = { pageNum: queryParams.pageNum, pageSize: queryParams.pageSize }
  if (queryParams.keyword) params.keyword = queryParams.keyword
  if (queryParams.roomType != null) params.roomType = queryParams.roomType
  if (queryParams.petType != null) params.petType = queryParams.petType
  if (queryParams.status != null) params.status = queryParams.status
  return params
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getRoomPage(buildQuery())
    tableData.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch {
    tableData.value = []
  } finally {
    loading.value = false
  }
}

function handleReset() {
  Object.assign(queryParams, { keyword: '', roomType: undefined, petType: undefined, status: undefined, pageNum: 1 })
  loadData()
}

function resetForm() {
  Object.assign(form, {
    id: null,
    roomNo: '',
    roomName: '',
    roomType: 1,
    petType: 3,
    area: undefined,
    dailyPrice: 0,
    hourlyPrice: undefined,
    capacity: 1,
    status: 0,
    description: '',
    remark: ''
  })
  formRef.value?.clearValidate()
}

function handleAdd() {
  dialogTitle.value = '新增房间'
  resetForm()
  showDialog.value = true
}

function handleEdit(row: any) {
  dialogTitle.value = '编辑房间'
  resetForm()
  Object.assign(form, {
    id: row.id,
    roomNo: row.roomNo ?? '',
    roomName: row.roomName ?? '',
    roomType: row.roomType ?? 1,
    petType: row.petType ?? 3,
    area: row.area ?? undefined,
    dailyPrice: row.dailyPrice ?? 0,
    hourlyPrice: row.hourlyPrice ?? undefined,
    capacity: row.capacity ?? 1,
    status: row.status ?? 0,
    description: row.description ?? '',
    remark: row.remark ?? ''
  })
  showDialog.value = true
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定删除房间"${row.roomName}"吗？`, '提示', { type: 'warning' })
  await deleteRoom(row.id)
  ElMessage.success('删除成功')
  loadData()
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      id: form.id,
      roomNo: form.roomNo,
      roomName: form.roomName,
      roomType: form.roomType,
      petType: form.petType,
      area: form.area,
      dailyPrice: form.dailyPrice,
      hourlyPrice: form.hourlyPrice,
      capacity: form.capacity,
      status: form.status,
      description: form.description,
      remark: form.remark
    }
    if (form.id) await updateRoom(payload)
    else await createRoom(payload)
    ElMessage.success(form.id ? '更新成功' : '创建成功')
    showDialog.value = false
    loadData()
  } finally {
    submitting.value = false
  }
}

onMounted(() => loadData())
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; flex-wrap: wrap; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>
