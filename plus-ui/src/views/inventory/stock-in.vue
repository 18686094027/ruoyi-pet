<template>
  <div class="stock-in-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="搜索入库单号/商品" style="width:240px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.warehouseId" placeholder="仓库" clearable filterable style="width:150px">
              <el-option v-for="w in warehouseList" :key="w.id" :label="w.warehouseName" :value="w.id" />
            </el-select>
            <el-select v-model="queryParams.inType" placeholder="入库类型" clearable style="width:130px">
              <el-option label="采购入库" :value="1" />
              <el-option label="调拨入库" :value="2" />
              <el-option label="盘盈入库" :value="3" />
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
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增入库</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="orderNo" label="入库单号" width="190" />
        <el-table-column label="商品" min-width="160">
          <template #default="{ row }">{{ row.productName || '-' }}<span v-if="row.skuName" style="color:#999"> / {{ row.skuName }}</span></template>
        </el-table-column>
        <el-table-column label="仓库" width="130">
          <template #default="{ row }">{{ warehouseMap[row.warehouseId] || ('#' + row.warehouseId) }}</template>
        </el-table-column>
        <el-table-column label="数量" width="80">
          <template #default="{ row }"><span style="color:#52c41a;font-weight:600">+{{ row.quantity || 0 }}</span></template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }"><el-tag size="small">{{ inTypeMap[row.inType] || '其他' }}</el-tag></template>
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
          <el-col :span="12"><el-form-item label="入库单号"><el-input v-model="form.orderNo" placeholder="自动生成" disabled /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="入库类型" prop="inType">
              <el-select v-model.number="form.inType" style="width:100%">
                <el-option label="采购入库" :value="1" />
                <el-option label="调拨入库" :value="2" />
                <el-option label="盘盈入库" :value="3" />
                <el-option label="其他" :value="9" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="入库仓库" prop="warehouseId">
              <el-select v-model="form.warehouseId" placeholder="请选择仓库" filterable style="width:100%" @change="onWarehouseChange">
                <el-option v-for="w in warehouseList" :key="w.id" :label="w.warehouseName" :value="w.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="供应商">
              <el-select v-model="form.supplierId" placeholder="采购入库必选" filterable clearable style="width:100%">
                <el-option v-for="s in supplierList" :key="s.id" :label="s.supplierName" :value="s.id">
                  {{ s.supplierName }}<span v-if="s.contact" style="color:#999"> ({{ s.contact }})</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-divider content-position="left">入库商品</el-divider>
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item label="商品" prop="productId">
              <el-select v-model="form.productId" placeholder="请选择商品" filterable style="width:100%" @change="onProductChange">
                <el-option v-for="p in productList" :key="p.id" :label="p.productName" :value="p.id">
                  {{ p.productName }}<span v-if="p.productCode" style="color:#999"> [{{ p.productCode }}]</span>
                </el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-alert v-if="currentStock !== null" :title="`该商品在选择仓库的当前库存为：${currentStock} 件`" :type="currentStock > 0 ? 'success' : 'warning'" show-icon :closable="false" style="margin-bottom:12px" />
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="入库数量" prop="quantity"><el-input-number v-model="form.quantity" :min="1" :max="99999" controls-position="right" style="width:100%" @change="calcTotal" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="入库单价" prop="unitPrice"><el-input-number v-model="form.unitPrice" :min="0" :precision="2" controls-position="right" style="width:100%" @change="calcTotal" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="总金额"><el-input-number :model-value="calcAmount" :min="0" :precision="2" controls-position="right" style="width:100%" disabled /></el-form-item></el-col>
        </el-row>
        <el-divider content-position="left">其他信息</el-divider>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="状态">
              <el-tag type="warning" size="small">待审核（提交后由库管人员审核入库）</el-tag>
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
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getStockInPage, createStockIn, updateStockIn, deleteStockIn, approveStockIn, rejectStockIn, getWarehouseList, getSupplierList, getProductStock } from '@/api/biz/inventory'
import { getProductList, getProductByBarcode } from '@/api/biz/product'
import { useScanner } from '@/composables/useScanner'
import { formatMoney } from '@/utils/format'

const router = useRouter()

const inTypeMap: Record<number, string> = { 1: '采购入库', 2: '调拨入库', 3: '盘盈入库', 9: '其他' }
const warehouseList = ref<any[]>([])
const supplierList = ref<any[]>([])
const productList = ref<any[]>([])
const warehouseMap = computed(() => {
  const m: Record<number, string> = {}
  warehouseList.value.forEach((w: any) => { m[w.id] = w.warehouseName })
  return m
})

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref('新增入库单'); const formRef = ref<FormInstance>(); const total = ref(0)
const tableData = ref<any[]>([])
const currentStock = ref<number | null>(null)

const queryParams = reactive({ keyword: '', warehouseId: undefined as number | undefined, inType: undefined as number | undefined, status: undefined as number | undefined, pageNum: 1, pageSize: 10 })

const form = reactive<any>({
  id: null, orderNo: '', warehouseId: null, productId: null, productName: '', skuId: null, skuName: '',
  quantity: 1, unitPrice: 0, inType: 1, relationType: '', relationId: null,
  supplierId: null, totalAmount: 0, operatorId: null, operatorName: '', status: 0, remark: ''
})

const calcAmount = computed(() => formatMoney((form.quantity || 0) * (form.unitPrice || 0)))
function calcTotal() { form.totalAmount = Number(calcAmount.value) }

const rules = {
  warehouseId: [{ required: true, message: '请选择仓库', trigger: 'change' }],
  productId: [{ required: true, message: '请选择商品', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }]
}

function statusText(s: number) { return s === 0 ? '待审核' : s === 1 ? '已完成' : '已取消' }
function statusTag(s: number) { return s === 0 ? 'warning' : s === 1 ? 'success' : 'info' }

async function loadData() {
  loading.value = true
  try {
    const res: any = await getStockInPage(queryParams)
    tableData.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { tableData.value = [] } finally { loading.value = false }
}

async function loadWarehouse() { try { const res: any = await getWarehouseList(); warehouseList.value = res.data || [] } catch {} }
async function loadSupplier() { try { const res: any = await getSupplierList(); supplierList.value = res.data || [] } catch {} }
async function loadProduct() { try { const res: any = await getProductList(); productList.value = res.data || [] } catch {} }

async function checkStock() {
  if (!form.productId || !form.warehouseId) { currentStock.value = null; return }
  try {
    const res: any = await getProductStock(form.productId, form.warehouseId)
    const list = res.data || []
    const total = list.reduce((s: number, r: any) => s + (r.quantity || 0), 0)
    currentStock.value = total
  } catch { currentStock.value = null }
}

function onProductChange(val: number) {
  const p = productList.value.find((x: any) => x.id === val)
  if (p) form.productName = p.productName
  checkStock()
}

function onWarehouseChange() { checkStock() }

async function handleScan(code: string) {
  try {
    const res: any = await getProductByBarcode(code)
    const p = res.data
    if (!p) { ElMessage.warning('未找到条码: ' + code); return }
    if (!showDialog.value) handleAdd()
    if (form.productId === p.id) {
      form.quantity = (form.quantity || 1) + 1
    } else {
      form.productId = p.id
      form.productName = p.productName
      form.unitPrice = Number(p.salePrice || p.price || 0)
      form.quantity = 1
      checkStock()
    }
    ElMessage.success('已扫入: ' + p.productName + ' ×' + form.quantity)
  } catch { ElMessage.error('扫码查询失败') }
}
useScanner(handleScan)

function handleReset() { queryParams.keyword = ''; queryParams.warehouseId = undefined; queryParams.inType = undefined; queryParams.status = undefined; loadData() }

function handleDetail(row: any) { router.push({ name: 'InventoryStockInDetail', params: { id: row.id } }) }

function handleAdd() {
  dialogTitle.value = '新增入库单'
  Object.assign(form, { id: null, orderNo: '', warehouseId: null, productId: null, skuId: null, quantity: 1, unitPrice: 0, inType: 1, relationType: '', relationId: null, supplierId: null, totalAmount: 0, status: 0, remark: '' })
  currentStock.value = null
  showDialog.value = true
}

function handleEdit(row: any) {
  dialogTitle.value = '编辑入库单'
  Object.assign(form, row, { productName: undefined, operatorId: undefined, operatorName: undefined })
  checkStock()
  showDialog.value = true
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定删除入库单"${row.orderNo}"吗？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
  await deleteStockIn(row.id); ElMessage.success('删除成功'); loadData()
}

async function handleApprove(row: any) {
  await ElMessageBox.confirm(`审核通过后"${row.orderNo}"将立即入库并锁定，不可再修改和删除，确定通过吗？`, '审核确认', { confirmButtonText: '通过', cancelButtonText: '取消', type: 'warning' })
  await approveStockIn(row.id); ElMessage.success('审核通过，库存已增加'); loadData()
}

async function handleReject(row: any) {
  const res: any = await ElMessageBox.prompt('请输入驳回原因（选填）', '驳回入库单', { confirmButtonText: '确定', cancelButtonText: '取消' }).catch(() => null)
  if (!res) return
  await rejectStockIn(row.id, res.value || undefined); ElMessage.success('已驳回'); loadData()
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
    if (payload.orderNo === '') delete payload.orderNo
    if (form.id) await updateStockIn(payload); else await createStockIn(payload)
    ElMessage.success(form.id ? '更新成功' : '创建成功')
    showDialog.value = false; loadData()
  } finally { submitting.value = false }
}

onMounted(() => { loadWarehouse(); loadSupplier(); loadProduct(); loadData() })
</script>

<style lang="scss" scoped>
.stock-in-page {
  .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } }
  .pagination { margin-top: 16px; justify-content: flex-end; display: flex; }
}
</style>
