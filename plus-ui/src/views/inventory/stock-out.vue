<template>
  <div class="stock-out-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="搜索出库单号/商品" style="width:240px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.warehouseId" placeholder="仓库" clearable filterable style="width:150px">
              <el-option v-for="w in warehouseList" :key="w.id" :label="w.warehouseName" :value="w.id" />
            </el-select>
            <el-select v-model="queryParams.outType" placeholder="出库类型" clearable style="width:130px">
              <el-option label="销售出库" :value="1" />
              <el-option label="调拨出库" :value="2" />
              <el-option label="报损出库" :value="3" />
              <el-option label="领用出库" :value="4" />
              <el-option label="其他" :value="9" />
            </el-select>
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:110px">
              <el-option label="待审核" :value="0" />
              <el-option label="已完成" :value="1" />
              <el-option label="已取消" :value="2" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增出库</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="orderNo" label="出库单号" width="190" />
        <el-table-column label="商品" min-width="160">
          <template #default="{ row }">{{ row.productName || '-' }}<span v-if="row.skuName" style="color:#999"> / {{ row.skuName }}</span></template>
        </el-table-column>
        <el-table-column label="仓库" width="130">
          <template #default="{ row }">{{ warehouseMap[row.warehouseId] || ('#' + row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column label="数量" width="80">
          <template #default="{ row }"><span style="color:#f56c6c;font-weight:600">-{{ row.quantity || 0 }}</span></template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }"><el-tag size="small" :type="row.outType === 1 ? 'success' : 'warning'">{{ outTypeMap[row.outType] || '其他' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="100" />
        <el-table-column label="总金额" width="110">
          <template #default="{ row }">¥{{ formatMoney(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" size="small">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="160" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleDetail(row)">详情</el-button>
            <template v-if="row.status === 0">
              <el-button link type="success" @click="handleApprove(row)">审核</el-button>
              <el-button link type="warning" @click="handleReject(row)">驳回</el-button>
              <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
              <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
            </template>
            <template v-else-if="row.status === 2">
              <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
            </template>
            <span v-else style="color:#999;font-size:12px">已锁定</span>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="640px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="出库单号"><el-input v-model="form.orderNo" placeholder="自动生成" disabled /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="出库类型" prop="outType">
              <el-select v-model.number="form.outType" style="width:100%">
                <el-option label="销售出库" :value="1" />
                <el-option label="调拨出库" :value="2" />
                <el-option label="报损出库" :value="3" />
                <el-option label="领用出库" :value="4" />
                <el-option label="其他" :value="9" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="出库仓库" prop="warehouseId">
              <el-select v-model="form.warehouseId" placeholder="请选择仓库" filterable style="width:100%" @change="onWarehouseChange">
                <el-option v-for="w in warehouseList" :key="w.id" :label="w.warehouseName" :value="w.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="关联单号"><el-input v-model="form.relationId" placeholder="选填（订单号/调拨单号）" /></el-form-item></el-col>
        </el-row>
        <el-divider content-position="left">出库商品（仅显示有库存的商品）</el-divider>
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item label="商品" prop="inventoryId">
              <el-select v-model="form.inventoryId" placeholder="请先选择仓库，再选择商品" filterable style="width:100%" :disabled="!form.warehouseId" @change="onInventoryChange">
                <el-option v-for="inv in availableList" :key="inv.id" :label="productMap[inv.productId] || ('商品#' + inv.productId)" :value="inv.id">
                  <span style="color:#999">[库存:{{ inv.quantity }}]</span>
                  <span style="margin-left:6px">{{ productMap[inv.productId] || ('商品#' + inv.productId) }}</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert v-if="selectedInventory" :title="`当前商品在该仓库剩余库存为：${selectedInventory.quantity} 件`" :type="selectedInventory.quantity > 10 ? 'success' : selectedInventory.quantity > 0 ? 'warning' : 'error'" show-icon :closable="false" style="margin-bottom:12px" />
        <el-alert v-else-if="form.warehouseId && availableList.length === 0" title="该仓库暂无有库存的商品，请先入库" type="warning" show-icon :closable="false" style="margin-bottom:12px" />
        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="出库数量" prop="quantity">
              <el-input-number v-model="form.quantity" :min="1" :max="stockMax" controls-position="right" style="width:100%" @change="calcTotal" />
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="出库单价" prop="unitPrice"><el-input-number v-model="form.unitPrice" :min="0" :precision="2" controls-position="right" style="width:100%" @change="calcTotal" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="总金额"><el-input-number :model-value="calcAmount" :min="0" :precision="2" controls-position="right" style="width:100%" disabled /></el-form-item></el-col>
        </el-row>
        <el-divider content-position="left">其他信息</el-divider>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="状态">
              <el-tag type="warning" size="small">待审核（提交后由库管人员审核出库）</el-tag>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="选填" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getStockOutPage, createStockOut, updateStockOut, deleteStockOut, approveStockOut, rejectStockOut, getWarehouseList, getAvailableForOut } from '@/api/biz/inventory'
import { getProductList, getProductByBarcode } from '@/api/biz/product'
import { useScanner } from '@/composables/useScanner'
import { formatMoney } from '@/utils/format'

const router = useRouter()

const outTypeMap: Record<number, string> = { 1: '销售出库', 2: '调拨出库', 3: '报损出库', 4: '领用出库', 9: '其他' }
const warehouseList = ref<any[]>([])
const productList = ref<any[]>([])
const productMap = computed(() => {
  const m: Record<number, string> = {}
  productList.value.forEach((p: any) => { m[p.id] = p.productName })
  return m
})
const warehouseMap = computed(() => {
  const m: Record<number, string> = {}
  warehouseList.value.forEach((w: any) => { m[w.id] = w.warehouseName })
  return m
})
const availableList = ref<any[]>([])
const selectedInventory = computed(() => availableList.value.find((i: any) => i.id === form.inventoryId) || null)
const stockMax = computed(() => selectedInventory.value?.quantity || 99999)

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref('新增出库单'); const formRef = ref<FormInstance>(); const total = ref(0)
const tableData = ref<any[]>([])

const queryParams = reactive({ keyword: '', warehouseId: undefined as number | undefined, outType: undefined as number | undefined, status: undefined as number | undefined, pageNum: 1, pageSize: 10 })

const form = reactive<any>({
  id: null, orderNo: '', warehouseId: null, inventoryId: null, productId: null, productName: '', skuId: null, skuName: '',
  quantity: 1, unitPrice: 0, outType: 1, relationType: '', relationId: null,
  totalAmount: 0, operatorId: null, operatorName: '', status: 0, remark: ''
})

const calcAmount = computed(() => formatMoney((form.quantity || 0) * (form.unitPrice || 0)))
function calcTotal() { form.totalAmount = Number(calcAmount.value) }

const rules = {
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  inventoryId: [{ required: true, message: '请选择出库商品', trigger: 'change' }],
  quantity: [
    { required: true, message: '请输入数量', trigger: 'blur' },
    {
      validator: (_rule: any, value: number, cb: any) => {
        if (selectedInventory.value && value > selectedInventory.value.quantity) {
          cb(new Error(`出库数量不能超过剩余库存 ${selectedInventory.value.quantity}`))
        } else { cb() }
      },
      trigger: 'blur'
    }
  ]
}

function statusText(s: number) { return s === 0 ? '待审核' : s === 1 ? '已完成' : '已取消' }
function statusTag(s: number) { return s === 0 ? 'warning' : s === 1 ? 'success' : 'info' }

async function loadData() {
  loading.value = true
  try {
    const res: any = await getStockOutPage(queryParams)
    tableData.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { tableData.value = [] } finally { loading.value = false }
}

async function loadWarehouse() { try { const res: any = await getWarehouseList(); warehouseList.value = res.data || [] } catch {} }
async function loadProduct() { try { const res: any = await getProductList(); productList.value = res.data || [] } catch {} }

async function loadAvailable() {
  if (!form.warehouseId) { availableList.value = []; return }
  try {
    const res: any = await getAvailableForOut(form.warehouseId)
    availableList.value = res.data || []
  } catch { availableList.value = [] }
}

function onWarehouseChange() {
  form.inventoryId = null; form.productId = null; form.productName = null
  loadAvailable()
}

function onInventoryChange(val: number) {
  const inv = availableList.value.find((i: any) => i.id === val)
  if (inv) {
    form.productId = inv.productId
    form.productName = productMap.value[inv.productId] || ('商品#' + inv.productId)
    if (!form.unitPrice) form.unitPrice = inv.costPrice || 0
  }
}

async function handleScan(code: string) {
  try {
    const res: any = await getProductByBarcode(code)
    const p = res.data
    if (!p) { ElMessage.warning('未找到条码: ' + code); return }
    if (!showDialog.value) handleAdd()
    if (form.productId !== p.id) {
      if (!form.warehouseId) { ElMessage.warning('请先选择仓库'); return }
      await loadAvailable()
      const inv = availableList.value.find((i: any) => i.productId === p.id)
      if (!inv) { ElMessage.warning('该仓库无此商品库存'); return }
      form.inventoryId = inv.id
      form.productId = inv.productId
      form.productName = productMap.value[inv.productId] || ('商品#' + inv.productId)
      form.unitPrice = inv.costPrice || 0
      form.quantity = 1
    } else {
      const max = selectedInventory.value?.quantity || 99999
      if ((form.quantity || 0) + 1 > max) { ElMessage.warning('库存不足'); return }
      form.quantity = (form.quantity || 0) + 1
    }
    calcTotal()
    ElMessage.success('已扫出: ' + p.productName + ' ×' + form.quantity)
  } catch { ElMessage.error('扫码查询失败') }
}
useScanner(handleScan)

function handleReset() { queryParams.keyword = ''; queryParams.warehouseId = undefined; queryParams.outType = undefined; queryParams.status = undefined; loadData() }

function handleDetail(row: any) { router.push({ name: 'InventoryStockOutDetail', params: { id: row.id } }) }

function handleAdd() {
  dialogTitle.value = '新增出库单'
  Object.assign(form, { id: null, orderNo: '', warehouseId: null, inventoryId: null, productId: null, skuId: null, quantity: 1, unitPrice: 0, outType: 1, relationType: '', relationId: null, totalAmount: 0, status: 0, remark: '' })
  availableList.value = []
  showDialog.value = true
}

function handleEdit(row: any) {
  dialogTitle.value = '编辑出库单'
  Object.assign(form, row, { productName: undefined, skuName: undefined, operatorId: undefined, operatorName: undefined })
  loadAvailable().then(() => {
    form.inventoryId = null
    const match = availableList.value.find((i: any) => i.productId === row.productId)
    if (match) form.inventoryId = match.id
  })
  showDialog.value = true
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定删除出库单"${row.orderNo}"吗？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
  await deleteStockOut(row.id); ElMessage.success('删除成功'); loadData()
}

async function handleApprove(row: any) {
  await ElMessageBox.confirm(`审核通过后"${row.orderNo}"将立即出库并扣减库存，且不可再修改和删除，确定通过吗？`, '审核确认', { confirmButtonText: '通过', cancelButtonText: '取消', type: 'warning' })
  await approveStockOut(row.id); ElMessage.success('审核通过，库存已扣减'); loadData()
}

async function handleReject(row: any) {
  const res: any = await ElMessageBox.prompt('请输入驳回原因（选填）', '驳回出库单', { confirmButtonText: '确定', cancelButtonText: '取消' }).catch(() => null)
  if (!res) return
  await rejectStockOut(row.id, res.value || undefined); ElMessage.success('已驳回'); loadData()
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  calcTotal()
  submitting.value = true
  try {
    const payload: any = { ...form }
    delete payload.productName
    delete payload.skuName
    delete payload.operatorId
    delete payload.operatorName
    delete payload.inventoryId
    if (payload.orderNo === '') delete payload.orderNo
    if (form.id) await updateStockOut(payload); else await createStockOut(payload)
    ElMessage.success(form.id ? '更新成功' : '创建成功')
    showDialog.value = false; loadData()
  } finally { submitting.value = false }
}

onMounted(() => { loadWarehouse(); loadProduct(); loadData() })
</script>

<style lang="scss" scoped>
.stock-out-page {
  .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } }
  .pagination { margin-top: 16px; justify-content: flex-end; display: flex; }
}
</style>
