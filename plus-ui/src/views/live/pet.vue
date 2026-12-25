<template>
  <div class="page">
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card"><div class="stat-value">{{ stats.total || 0 }}</div><div class="stat-label">活体总数</div></el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card success"><div class="stat-value">{{ stats.onSale || 0 }}</div><div class="stat-label">在库</div></el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card warning"><div class="stat-value">{{ stats.sold || 0 }}</div><div class="stat-label">已售</div></el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card danger"><div class="stat-value">{{ stats.sick || 0 }}</div><div class="stat-label">治疗中</div></el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="编号/名字/品种" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.petType" placeholder="种类" clearable style="width:100px">
              <el-option v-for="item in petTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-select v-model="queryParams.stockStatus" placeholder="库存状态" clearable style="width:110px">
              <el-option v-for="item in stockStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <div class="header-right">
            <el-button :icon="Tickets" @click="openSaleRecords()">销售记录</el-button>
            <el-button type="primary" :icon="Plus" @click="handleAdd">新增活体</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="petNo" label="编号" width="130" />
        <el-table-column prop="petName" label="名字" width="100" />
        <el-table-column label="种类" width="80">
          <template #default="{ row }">{{ labelOf(petTypeOptions, row.petType) }}</template>
        </el-table-column>
        <el-table-column prop="breed" label="品种" width="120" />
        <el-table-column label="性别" width="70">
          <template #default="{ row }">{{ genderText(row.gender) }}</template>
        </el-table-column>
        <el-table-column label="年龄" width="100">
          <template #default="{ row }">{{ ageText(row.birthday) }}</template>
        </el-table-column>
        <el-table-column prop="color" label="毛色" width="100" />
        <el-table-column label="进价" width="100"><template #default="{ row }">¥{{ formatMoney(row.costPrice) }}</template></el-table-column>
        <el-table-column label="售价" width="100"><template #default="{ row }">¥{{ formatMoney(row.salePrice) }}</template></el-table-column>
        <el-table-column label="健康状态" width="100">
          <template #default="{ row }"><el-tag :type="healthTag(row.healthStatus)" size="small">{{ labelOf(healthStatusOptions, row.healthStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="库存状态" width="100">
          <template #default="{ row }"><el-tag :type="stockTag(row.stockStatus)" size="small">{{ labelOf(stockStatusOptions, row.stockStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="purchaseDate" label="入库日期" width="120" />
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.stockStatus === 1" link type="success" @click="handleSale(row)">去收银台销售</el-button>
            <el-button link type="warning" @click="openSaleRecords(row)">销售记录</el-button>
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="780px" :close-on-click-modal="false" :close-on-press-escape="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="活体编号" prop="petNo"><el-input v-model="form.petNo" placeholder="自动或手动" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="名字" prop="petName"><el-input v-model="form.petName" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="种类" prop="petType">
            <el-select v-model.number="form.petType" style="width:100%">
              <el-option v-for="item in petTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="品种" prop="breed"><el-input v-model="form.breed" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="性别">
            <el-radio-group v-model="form.gender">
              <el-radio v-for="item in genderOptions" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
            </el-radio-group>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="生日"><el-date-picker v-model="form.birthday" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="体重(kg)"><el-input-number v-model="form.weight" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="毛色"><el-input v-model="form.color" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="进价" prop="costPrice"><el-input-number v-model="form.costPrice" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="售价"><el-input-number v-model="form.salePrice" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="入库日期"><el-date-picker v-model="form.purchaseDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="健康状态">
            <el-select v-model.number="form.healthStatus" style="width:100%">
              <el-option v-for="item in healthStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="库存状态">
            <el-select v-model.number="form.stockStatus" style="width:100%">
              <el-option v-for="item in stockStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="健康描述"><el-input v-model="form.healthDesc" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showSaleRecordDialog" :title="saleRecordTitle" width="960px">
      <div class="sale-record-toolbar">
        <el-input v-model="saleQuery.keyword" placeholder="销售单号/活体编号/名字" style="width:240px" clearable @keyup.enter="loadSaleRecords">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-button type="primary" @click="loadSaleRecords">查询</el-button>
        <el-button @click="resetSaleRecords">重置</el-button>
        <el-tag v-if="saleQuery.livePetId" closable @close="clearPetFilter">{{ saleQuery.petLabel }}</el-tag>
      </div>
      <el-table :data="saleRecords" stripe v-loading="saleRecordLoading" size="small">
        <el-table-column prop="orderNo" label="销售单号" width="170" />
        <el-table-column prop="petNo" label="活体编号" width="110" />
        <el-table-column prop="petName" label="活体名字" width="110" />
        <el-table-column label="购买会员" width="120">
          <template #default="{ row }">{{ memberName(row.memberId) }}</template>
        </el-table-column>
        <el-table-column label="销售价" width="100">
          <template #default="{ row }">¥{{ formatMoney(row.salePrice) }}</template>
        </el-table-column>
        <el-table-column label="成本价" width="100">
          <template #default="{ row }">¥{{ formatMoney(row.costPrice) }}</template>
        </el-table-column>
        <el-table-column label="利润" width="100">
          <template #default="{ row }">¥{{ formatMoney(row.profit) }}</template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="110" />
        <el-table-column label="销售日期" width="110">
          <template #default="{ row }">{{ (row.saleDate || '').slice(0, 10) || '-' }}</template>
        </el-table-column>
        <el-table-column label="支付状态" width="100">
          <template #default="{ row }"><el-tag :type="payStatusTag(row.payStatus)" size="small">{{ payStatusLabel(row.payStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
      </el-table>
      <el-pagination class="pagination" v-model:current-page="saleQuery.pageNum" v-model:page-size="saleQuery.pageSize"
        :total="saleRecordTotal" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next"
        @size-change="loadSaleRecords" @current-change="loadSaleRecords" />
      <template #footer>
        <el-button @click="showSaleRecordDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus, Tickets } from '@element-plus/icons-vue'
import { getLivePetPage, createLivePet, updateLivePet, deleteLivePet, getLiveStats, getLiveSalePage } from '@/api/biz/live'
import { getMemberList } from '@/api/biz/member'
import { formatMoney } from '@/utils/format'
import { payStatusLabel, payStatusTag } from '@/enums/BizPayStatusEnum'

interface Option { label: string; value: any; tag?: string }

const petTypeOptions: Option[] = [
  { label: '狗', value: 1 }, { label: '猫', value: 2 }, { label: '兔', value: 3 }, { label: '其他', value: 4 }
]
const healthStatusOptions: Option[] = [
  { label: '健康', value: 1, tag: 'success' }, { label: '待观察', value: 2, tag: 'warning' },
  { label: '患病', value: 3, tag: 'danger' }, { label: '康复中', value: 4, tag: 'info' }
]
const stockStatusOptions: Option[] = [
  { label: '在库', value: 1, tag: 'success' }, { label: '已售', value: 2, tag: 'info' }, { label: '已预订', value: 3, tag: 'warning' }
]
const genderOptions: Option[] = [{ label: '♂ 公', value: '公' }, { label: '♀ 母', value: '母' }]

function labelOf(options: Option[], value: any) {
  const hit = options.find(o => o.value === value)
  return hit ? hit.label : '-'
}
function tagOf(options: Option[], value: any) { return options.find(o => o.value === value)?.tag || '' }
function healthTag(v: any) { return tagOf(healthStatusOptions, v) }
function stockTag(v: any) { return tagOf(stockStatusOptions, v) }
function genderText(v: any) {
  if (v === '公' || v === 1 || v === '1') return '♂'
  if (v === '母' || v === 2 || v === '2') return '♀'
  return '-'
}
function ageText(birthday: any) {
  if (!birthday) return '-'
  const d = new Date(String(birthday).replace(' ', 'T'))
  if (isNaN(d.getTime())) return '-'
  const now = new Date()
  let months = (now.getFullYear() - d.getFullYear()) * 12 + (now.getMonth() - d.getMonth())
  if (now.getDate() < d.getDate()) months--
  if (months < 0) return '-'
  const y = Math.floor(months / 12)
  const m = months % 12
  if (y > 0) return m > 0 ? `${y}岁${m}月` : `${y}岁`
  return `${m}个月`
}

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const memberList = ref<any[]>([]); const stats = ref<any>({})
const queryParams = reactive({ keyword: '', petType: undefined as number | undefined, stockStatus: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, petNo: '', petName: '', petType: 1, breed: '', gender: '公', birthday: '', weight: 0, color: '', costPrice: 0, salePrice: 0, purchaseDate: '', healthStatus: 1, stockStatus: 1, healthDesc: '', remark: '' })
const rules = { petNo: [{ required: true, message: '请输入编号', trigger: 'blur' }], petType: [{ required: true, message: '请选择种类', trigger: 'change' }], breed: [{ required: true, message: '请输入品种', trigger: 'blur' }], costPrice: [{ required: true, message: '请输入进价', trigger: 'blur' }] }
const router = useRouter()

const showSaleRecordDialog = ref(false); const saleRecordLoading = ref(false)
const saleRecords = ref<any[]>([]); const saleRecordTotal = ref(0); const saleRecordTitle = ref('销售记录')
const saleQuery = reactive<any>({ keyword: '', livePetId: undefined, petLabel: '', pageNum: 1, pageSize: 10 })

function buildQuery() {
  const q: any = { pageNum: queryParams.pageNum, pageSize: queryParams.pageSize }
  if (queryParams.keyword) q.keyword = queryParams.keyword
  if (queryParams.petType !== undefined && queryParams.petType !== null && queryParams.petType !== '') q.petType = queryParams.petType
  if (queryParams.stockStatus !== undefined && queryParams.stockStatus !== null && queryParams.stockStatus !== '') q.stockStatus = queryParams.stockStatus
  return q
}

async function loadData() {
  loading.value = true
  try { const res: any = await getLivePetPage(buildQuery()); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
async function loadStats() { try { const res: any = await getLiveStats(); stats.value = res.data || {} } catch {} }
async function loadMembers() { try { const res: any = await getMemberList(); memberList.value = res.data || [] } catch {} }
function handleReset() { Object.assign(queryParams, { keyword: '', petType: undefined, stockStatus: undefined, pageNum: 1 }); loadData() }
function handleAdd() {
  dialogTitle.value = '新增活体'
  Object.assign(form, { id: null, petNo: 'L' + Date.now().toString().slice(-6), petName: '', petType: 1, breed: '', gender: '公', birthday: '', weight: 0, color: '', costPrice: 0, salePrice: 0, purchaseDate: new Date().toISOString().slice(0, 10), healthStatus: 1, stockStatus: 1, healthDesc: '', remark: '' })
  showDialog.value = true
}
function handleEdit(row: any) {
  dialogTitle.value = '编辑活体'
  Object.assign(form, { ...row })
  form.gender = genderText(row.gender) === '♂' ? '公' : genderText(row.gender) === '♀' ? '母' : row.gender
  showDialog.value = true
}
async function handleDelete(row: any) { await ElMessageBox.confirm(`确定删除"${row.petNo || row.petName}"吗？`, '提示', { type: 'warning' }); await deleteLivePet(row.id); ElMessage.success('删除成功'); loadData(); loadStats() }
function handleSale(row: any) {
  router.push({ path: '/biz/cashier', query: { petId: row.id } })
}
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateLivePet(form); else await createLivePet(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData(); loadStats()
  } finally { submitting.value = false }
}

function memberName(id: any) {
  if (id === null || id === undefined || id === '') return '-'
  const hit = memberList.value.find((m: any) => m.value === id)
  return hit ? hit.label : `#${id}`
}

function openSaleRecords(row?: any) {
  saleQuery.keyword = ''
  saleQuery.pageNum = 1
  if (row) {
    saleQuery.livePetId = row.id
    saleQuery.petLabel = `${row.petNo || ''} ${row.petName || ''}`.trim()
    saleRecordTitle.value = `销售记录 - ${saleQuery.petLabel}`
  } else {
    saleQuery.livePetId = undefined
    saleQuery.petLabel = ''
    saleRecordTitle.value = '销售记录'
  }
  showSaleRecordDialog.value = true
  loadSaleRecords()
}
function clearPetFilter() {
  saleQuery.livePetId = undefined
  saleQuery.petLabel = ''
  saleRecordTitle.value = '销售记录'
  loadSaleRecords()
}
function resetSaleRecords() {
  saleQuery.keyword = ''
  saleQuery.pageNum = 1
  loadSaleRecords()
}
async function loadSaleRecords() {
  saleRecordLoading.value = true
  try {
    const q: any = { pageNum: saleQuery.pageNum, pageSize: saleQuery.pageSize }
    if (saleQuery.keyword) q.keyword = saleQuery.keyword
    if (saleQuery.livePetId !== undefined && saleQuery.livePetId !== null) q.livePetId = saleQuery.livePetId
    const res: any = await getLiveSalePage(q)
    saleRecords.value = res.data?.list || []
    saleRecordTotal.value = res.data?.total || 0
  } catch { saleRecords.value = []; saleRecordTotal.value = 0 } finally { saleRecordLoading.value = false }
}

onMounted(() => { loadData(); loadStats(); loadMembers() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } .header-right { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
.stat-card { text-align: center; border-radius: 8px; .stat-value { font-size: 28px; font-weight: 600; color: #409eff; } .stat-label { color: #999; margin-top: 4px; font-size: 13px; }
  &.success .stat-value { color: #67c23a; } &.warning .stat-value { color: #e6a23c; } &.danger .stat-value { color: #f56c6c; }
}
.sale-record-toolbar { display: flex; gap: 12px; align-items: center; margin-bottom: 12px; }
</style>
