<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="盘点单号" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:110px">
              <el-option label="盘点中" :value="0" /><el-option label="已完成" :value="1" /><el-option label="已取消" :value="2" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">发起盘点</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="checkNo" label="盘点单号" width="180" />
        <el-table-column prop="warehouseName" label="仓库" width="140" />
        <el-table-column prop="operatorName" label="操作人" width="110" />
        <el-table-column label="商品数" width="90" align="center"><template #default="{ row }">{{ row.totalItems || 0 }}</template></el-table-column>
        <el-table-column label="盘盈" width="100" align="center"><template #default="{ row }"><span style="color:#67c23a">+{{ row.profitCount || 0 }}</span></template></el-table-column>
        <el-table-column label="盘亏" width="100" align="center"><template #default="{ row }"><span style="color:#f56c6c">-{{ row.lossCount || 0 }}</span></template></el-table-column>
        <el-table-column label="盘点日期" width="120"><template #default="{ row }">{{ formatDate(row.checkDate) }}</template></el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : row.status === 2 ? 'info' : 'warning'" size="small">{{ row.status === 1 ? '已完成' : row.status === 2 ? '已取消' : '盘点中' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="success" @click="handleConfirm(row)">确认盘点</el-button>
            <el-button link type="primary" @click="handleDetail(row)">查看</el-button>
            <el-button v-if="row.status !== 1" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" title="发起盘点" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="选择仓库" prop="warehouseId"><el-select v-model="form.warehouseId" placeholder="选择仓库" filterable style="width:100%">
              <el-option v-for="w in warehouseList" :key="w.id" :label="w.warehouseName" :value="w.id" />
            </el-select></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="盘点类型"><el-radio-group v-model="form.checkType"><el-radio :value="1">全面盘点</el-radio><el-radio :value="2">抽盘</el-radio></el-radio-group></el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="选填" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showDetailDialog" :title="'盘点明细 - ' + (currentCheck?.checkNo || '')" width="880px">
      <el-alert v-if="isEditable" type="info" :closable="false" show-icon title="盘点中可直接修改实际数量，修改后自动保存；确认盘点后系统按实际数量调整库存。" style="margin-bottom:12px" />
      <el-table :data="detailList" size="small" v-loading="detailLoading" max-height="440">
        <el-table-column prop="productName" label="商品" min-width="180" />
        <el-table-column prop="systemQty" label="系统数量" width="100" align="center" />
        <el-table-column label="实际数量" width="150" align="center">
          <template #default="{ row }">
            <el-input-number v-if="isEditable" v-model="row.actualQty" :min="0" :precision="0" size="small" style="width:120px" @change="handleQtyChange(row)" />
            <span v-else>{{ row.actualQty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="差异" width="100" align="center">
          <template #default="{ row }">
            <span :style="{ color: row.diffQty > 0 ? '#67c23a' : row.diffQty < 0 ? '#f56c6c' : '#999' }">{{ row.diffQty > 0 ? '+' : '' }}{{ row.diffQty || 0 }}</span>
          </template>
        </el-table-column>
        <el-table-column label="差异金额" width="110" align="center">
          <template #default="{ row }">{{ formatMoney(row.diffAmount) }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="showDetailDialog = false">关闭</el-button>
        <el-button v-if="isEditable" type="success" :loading="confirming" @click="handleConfirmInDetail">确认盘点</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getStockCheckPage, createStockCheck, deleteStockCheck, confirmStockCheck, getStockCheckDetails, updateStockCheckDetail } from '@/api/biz/stock'
import { getWarehouseList } from '@/api/biz/inventory'

const loading = ref(false); const submitting = ref(false); const confirming = ref(false)
const showDialog = ref(false); const showDetailDialog = ref(false); const detailLoading = ref(false)
const formRef = ref<FormInstance>(); const total = ref(0)
const tableData = ref<any[]>([]); const warehouseList = ref<any[]>([]); const detailList = ref<any[]>([])
const currentCheck = ref<any>(null)
const queryParams = reactive({ keyword: '', status: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ warehouseId: null, checkType: 1, remark: '' })
const rules = { warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }] }
const isEditable = computed(() => currentCheck.value?.status === 0)

function formatDate(v: any) { return v ? String(v).slice(0, 10) : '-' }
function formatMoney(v: any) { return '¥' + Number(v || 0).toFixed(2) }

async function loadData() {
  loading.value = true
  try {
    const res: any = await getStockCheckPage(queryParams)
    tableData.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { tableData.value = [] } finally { loading.value = false }
}

function handleReset() { Object.assign(queryParams, { keyword: '', status: undefined, pageNum: 1 }); loadData() }

function handleAdd() { Object.assign(form, { warehouseId: null, checkType: 1, remark: '' }); showDialog.value = true }

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await createStockCheck(form)
    ElMessage.success('盘点单已创建')
    showDialog.value = false
    loadData()
  } catch { /* 错误信息由请求拦截器提示 */ } finally { submitting.value = false }
}

async function handleDetail(row: any) {
  currentCheck.value = row
  showDetailDialog.value = true
  detailLoading.value = true
  try {
    const res: any = await getStockCheckDetails(row.id)
    detailList.value = (res.data || []).map((d: any) => ({ ...d }))
  } catch { detailList.value = [] } finally { detailLoading.value = false }
}

function recalc(row: any) {
  const systemQty = Number(row.systemQty || 0)
  const actualQty = Number(row.actualQty || 0)
  row.diffQty = actualQty - systemQty
  row.diffAmount = Number(row.costPrice || 0) * row.diffQty
}

async function handleQtyChange(row: any) {
  recalc(row)
  try {
    await updateStockCheckDetail({ id: row.id, actualQty: row.actualQty, costPrice: row.costPrice })
    ElMessage.success('实际数量已保存')
  } catch { ElMessage.error('保存失败，请重试') }
}

async function handleConfirm(row: any) {
  try {
    await ElMessageBox.confirm('确认完成盘点？系统将按实际数量自动调整库存。', '提示', { confirmButtonText: '确认完成', cancelButtonText: '继续盘点', type: 'warning' })
  } catch { return }
  confirming.value = true
  try {
    await confirmStockCheck(row.id)
    ElMessage.success('盘点完成')
    showDetailDialog.value = false
    loadData()
  } catch { /* 错误信息由请求拦截器提示 */ } finally { confirming.value = false }
}

async function handleConfirmInDetail() {
  if (!currentCheck.value) return
  await handleConfirm(currentCheck.value)
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm('确定删除该盘点单？', '提示', { type: 'warning' })
  } catch { return }
  try {
    await deleteStockCheck(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch { /* 错误信息由请求拦截器提示 */ }
}

onMounted(async () => {
  try { const res: any = await getWarehouseList(); warehouseList.value = res.data || [] } catch { /* 忽略仓库加载失败 */ }
  loadData()
})
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>