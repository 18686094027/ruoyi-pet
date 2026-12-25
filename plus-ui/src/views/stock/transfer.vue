<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="调拨单号" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:120px">
              <el-option label="待出库" :value="0" /><el-option label="待入库" :value="1" /><el-option label="已完成" :value="2" /><el-option label="已取消" :value="3" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增调拨</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="transferNo" label="调拨单号" width="180" />
        <el-table-column label="源仓库" width="130"><template #default="{ row }">{{ row.fromWarehouseName || ('#' + row.fromWarehouseId) }}</template></el-table-column>
        <el-table-column label="→" width="50" align="center" />
        <el-table-column label="目标仓库" width="130"><template #default="{ row }">{{ row.toWarehouseName || ('#' + row.toWarehouseId) }}</template></el-table-column>
        <el-table-column label="商品数" width="90" align="center"><template #default="{ row }">{{ row.totalItems || 0 }}</template></el-table-column>
        <el-table-column label="总金额" width="110"><template #default="{ row }">{{ formatMoney(row.totalAmount) }}</template></el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="110" />
        <el-table-column label="创建时间" width="160"><template #default="{ row }">{{ formatTime(row.createdAt) }}</template></el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 0" type="warning" size="small">待出库</el-tag>
            <el-tag v-else-if="row.status === 1" type="primary" size="small">待入库</el-tag>
            <el-tag v-else-if="row.status === 2" type="success" size="small">已完成</el-tag>
            <el-tag v-else type="info" size="small">已取消</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="240" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="warning" @click="handleConfirmOut(row)">确认出库</el-button>
            <el-button v-if="row.status === 1" link type="success" @click="handleConfirmIn(row)">确认入库</el-button>
            <el-button link type="primary" @click="handleDetail(row)">查看</el-button>
            <el-button v-if="row.status === 0 || row.status === 3" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" title="新增调拨单" width="860px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-divider content-position="left">仓库选择</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="源仓库" prop="fromWarehouseId"><el-select v-model="form.fromWarehouseId" placeholder="选择源仓库" filterable style="width:100%" @change="onWarehouseChange">
              <el-option v-for="w in warehouseList" :key="w.id" :label="w.warehouseName" :value="w.id" />
            </el-select></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="目标仓库" prop="toWarehouseId"><el-select v-model="form.toWarehouseId" placeholder="选择目标仓库" filterable style="width:100%">
              <el-option v-for="w in filteredWarehouses" :key="w.id" :label="w.warehouseName" :value="w.id" />
            </el-select></el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">调拨商品</el-divider>
        <el-alert v-if="!form.fromWarehouseId" title="请先选择源仓库，再添加调拨商品" type="info" show-icon :closable="false" style="margin-bottom:12px" />
        <el-alert v-else-if="availableList.length === 0" title="该源仓库暂无库存商品，无法调拨" type="warning" show-icon :closable="false" style="margin-bottom:12px" />
        <div v-else class="add-item-bar">
          <el-select v-model="pickInventoryId" placeholder="选择源仓库中的商品" filterable style="width:420px">
            <el-option v-for="inv in availableList" :key="inv.id" :label="productMap[inv.productId] || ('商品#' + inv.productId)" :value="inv.id">
              <span style="color:#999">[库存:{{ inv.quantity }}]</span>
              <span style="margin-left:6px">{{ productMap[inv.productId] || ('商品#' + inv.productId) }}</span>
            </el-option>
          </el-select>
          <el-button type="primary" plain :disabled="!pickInventoryId" @click="addItem">添加</el-button>
        </div>
        <el-table :data="items" size="small" border empty-text="尚未添加调拨商品">
          <el-table-column prop="productName" label="商品" min-width="170" />
          <el-table-column label="源仓库库存" width="100" align="center"><template #default="{ row }">{{ row.available }}</template></el-table-column>
          <el-table-column label="调拨数量" width="150" align="center">
            <template #default="{ row }">
              <el-input-number v-model="row.quantity" :min="1" :max="row.available" :precision="0" size="small" style="width:120px" @change="calcRow(row)" />
            </template>
          </el-table-column>
          <el-table-column label="成本单价" width="120" align="center"><template #default="{ row }">{{ formatMoney(row.costPrice) }}</template></el-table-column>
          <el-table-column label="金额" width="110" align="center"><template #default="{ row }">{{ formatMoney(row.amount) }}</template></el-table-column>
          <el-table-column label="操作" width="70" align="center"><template #default="{ $index }"><el-button link type="danger" @click="items.splice($index, 1)">移除</el-button></template></el-table-column>
        </el-table>
        <div class="summary">共 {{ items.length }} 个商品，合计金额 {{ formatMoney(totalAmount) }}</div>

        <el-form-item label="备注" style="margin-top:12px"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="选填" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showDetailDialog" :title="'调拨明细 - ' + (currentTransfer?.transferNo || '')" width="760px">
      <el-table :data="detailList" size="small" v-loading="detailLoading" empty-text="该调拨单暂无明细">
        <el-table-column prop="productName" label="商品" min-width="180" />
        <el-table-column label="数量" width="90" align="center"><template #default="{ row }">{{ row.quantity }}</template></el-table-column>
        <el-table-column label="单价" width="110" align="center"><template #default="{ row }">{{ formatMoney(row.costPrice) }}</template></el-table-column>
        <el-table-column label="金额" width="110" align="center"><template #default="{ row }">{{ formatMoney(row.amount) }}</template></el-table-column>
        <el-table-column label="收货时间" width="160"><template #default="{ row }">{{ formatTime(row.receiveTime) }}</template></el-table-column>
      </el-table>
      <template #footer><el-button @click="showDetailDialog = false">关闭</el-button></template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getStockTransferPage, createStockTransfer, deleteStockTransfer, confirmTransferOut, confirmTransferIn, getStockTransferDetails } from '@/api/biz/stock'
import { getWarehouseList, getAvailableForOut } from '@/api/biz/inventory'
import { getProductList } from '@/api/biz/product'

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false); const showDetailDialog = ref(false); const detailLoading = ref(false)
const formRef = ref<FormInstance>(); const total = ref(0)
const tableData = ref<any[]>([]); const warehouseList = ref<any[]>([]); const productList = ref<any[]>([])
const availableList = ref<any[]>([]); const pickInventoryId = ref<number | null>(null)
const items = ref<any[]>([]); const detailList = ref<any[]>([]); const currentTransfer = ref<any>(null)
const queryParams = reactive({ keyword: '', status: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ fromWarehouseId: null, toWarehouseId: null, remark: '' })
const rules = {
  fromWarehouseId: [{ required: true, message: '请选择源仓库', trigger: 'change' }],
  toWarehouseId: [{ required: true, message: '请选择目标仓库', trigger: 'change' }]
}
const filteredWarehouses = computed(() => warehouseList.value.filter((w: any) => w.id !== form.fromWarehouseId))
const productMap = computed(() => {
  const m: Record<number, string> = {}
  productList.value.forEach((p: any) => { m[p.id] = p.productName })
  return m
})
const totalAmount = computed(() => items.value.reduce((s: number, i: any) => s + Number(i.amount || 0), 0))

function formatMoney(v: any) { return '¥' + Number(v || 0).toFixed(2) }
function formatTime(v: any) { return v ? String(v).replace('T', ' ').slice(0, 16) : '-' }

async function loadData() {
  loading.value = true
  try {
    const res: any = await getStockTransferPage(queryParams)
    tableData.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { tableData.value = [] } finally { loading.value = false }
}

function handleReset() { Object.assign(queryParams, { keyword: '', status: undefined, pageNum: 1 }); loadData() }

function handleAdd() {
  Object.assign(form, { fromWarehouseId: null, toWarehouseId: null, remark: '' })
  items.value = []; availableList.value = []; pickInventoryId.value = null
  showDialog.value = true
}

async function onWarehouseChange() {
  if (form.toWarehouseId === form.fromWarehouseId) form.toWarehouseId = null
  items.value = []; pickInventoryId.value = null
  if (!form.fromWarehouseId) { availableList.value = []; return }
  try {
    const res: any = await getAvailableForOut(form.fromWarehouseId)
    availableList.value = (res.data || []).filter((i: any) => (i.quantity || 0) > 0)
  } catch { availableList.value = [] }
}

function calcRow(row: any) {
  row.amount = Number(row.costPrice || 0) * Number(row.quantity || 0)
}

function addItem() {
  const inv = availableList.value.find((i: any) => i.id === pickInventoryId.value)
  if (!inv) return
  if (items.value.some((i: any) => i.productId === inv.productId && i.skuId === inv.skuId)) {
    ElMessage.warning('该商品已在调拨清单中')
    return
  }
  const row = {
    productId: inv.productId,
    productName: productMap.value[inv.productId] || ('商品#' + inv.productId),
    skuId: inv.skuId,
    quantity: 1,
    available: inv.quantity || 0,
    costPrice: Number(inv.costPrice || 0),
    amount: Number(inv.costPrice || 0)
  }
  items.value.push(row)
  pickInventoryId.value = null
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (items.value.length === 0) { ElMessage.warning('请至少添加一个调拨商品'); return }
  const invalid = items.value.find((i: any) => !i.quantity || i.quantity <= 0 || i.quantity > i.available)
  if (invalid) { ElMessage.warning(`商品「${invalid.productName}」的调拨数量不合法`); return }
  submitting.value = true
  try {
    await createStockTransfer({
      fromWarehouseId: form.fromWarehouseId,
      toWarehouseId: form.toWarehouseId,
      remark: form.remark,
      details: items.value.map((i: any) => ({
        productId: i.productId,
        productName: i.productName,
        skuId: i.skuId,
        quantity: i.quantity,
        costPrice: i.costPrice
      }))
    })
    ElMessage.success('调拨单已创建')
    showDialog.value = false
    loadData()
  } catch { /* 错误信息由请求拦截器提示 */ } finally { submitting.value = false }
}

async function handleConfirmOut(row: any) {
  try {
    await ElMessageBox.confirm('确认源仓库已出库？出库后源仓库库存将扣减。', '提示', { type: 'warning' })
  } catch { return }
  try {
    await confirmTransferOut(row.id)
    ElMessage.success('出库确认成功')
    loadData()
  } catch { /* 错误信息由请求拦截器提示 */ }
}

async function handleConfirmIn(row: any) {
  try {
    await ElMessageBox.confirm('确认目标仓库已入库？目标仓库库存将增加。', '提示', { type: 'warning' })
  } catch { return }
  try {
    await confirmTransferIn(row.id)
    ElMessage.success('入库确认成功')
    loadData()
  } catch { /* 错误信息由请求拦截器提示 */ }
}

async function handleDetail(row: any) {
  currentTransfer.value = row
  showDetailDialog.value = true
  detailLoading.value = true
  try {
    const res: any = await getStockTransferDetails(row.id)
    detailList.value = res.data || []
  } catch { detailList.value = [] } finally { detailLoading.value = false }
}

async function handleDelete(row: any) {
  try {
    await ElMessageBox.confirm('确定删除该调拨单？', '提示', { type: 'warning' })
  } catch { return }
  try {
    await deleteStockTransfer(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch { /* 错误信息由请求拦截器提示 */ }
}

onMounted(async () => {
  try { const res: any = await getWarehouseList(); warehouseList.value = res.data || [] } catch { /* 忽略 */ }
  try { const res: any = await getProductList(); productList.value = res.data || [] } catch { /* 忽略 */ }
  loadData()
})
</script>

<style lang="scss" scoped>
.page {
  .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } }
  .pagination { margin-top: 16px; justify-content: flex-end; display: flex; }
  .add-item-bar { display: flex; gap: 12px; margin-bottom: 12px; }
  .summary { margin-top: 10px; text-align: right; color: #606266; font-size: 13px; }
}
</style>