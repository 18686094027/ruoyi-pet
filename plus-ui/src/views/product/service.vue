<template>
  <div class="service-page">
    <el-card>
      <div class="page-header">
        <div class="header-left">
          <el-input
            v-model="queryParams.keyword"
            placeholder="搜索服务名称/编码"
            :prefix-icon="Search"
            clearable
            style="width: 260px"
            @keyup.enter="handleSearch"
          />
          <el-select v-model="queryParams.status" placeholder="状态" clearable style="width: 120px">
            <el-option label="上架" :value="1" />
            <el-option label="下架" :value="0" />
          </el-select>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
        <div class="header-right">
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增服务</el-button>
        </div>
      </div>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="服务名称" min-width="200">
          <template #default="{ row }">
            <div class="product-name">{{ row.productName }}</div>
            <div class="product-code" v-if="row.productCode">编码：{{ row.productCode }}</div>
          </template>
        </el-table-column>
        <el-table-column label="服务分类" width="120">
          <template #default="{ row }">{{ categoryMap[row.categoryId] || '-' }}</template>
        </el-table-column>
        <el-table-column prop="price" label="售价" width="100">
          <template #default="{ row }">
            <span style="color: #f56c6c; font-weight: 600">¥{{ formatMoney(row.price) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="会员价" width="100">
          <template #default="{ row }">
            <span v-if="row.memberPrice && Number(row.memberPrice) > 0" style="color:#e6a23c">¥{{ formatMoney(row.memberPrice) }}</span>
            <span v-else style="color:#bbb">-</span>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="90">
          <template #default="{ row }">
            {{ row.duration ? row.duration + '分钟' : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="创建时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="loadData"
        @current-change="loadData"
      />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-divider content-position="left">基本信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="服务名称" prop="productName"><el-input v-model="form.productName" placeholder="请输入服务名称" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="服务编码"><el-input v-model="form.productCode" placeholder="自动生成" disabled /></el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="服务分类">
              <el-select v-model="form.categoryId" placeholder="请选择分类" clearable filterable style="width:100%">
                <el-option v-for="c in categoryList" :key="c.id" :label="c.categoryName" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model.number="form.sort" :min="0" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">价格设置</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="售价" prop="price">
              <el-input-number v-model="form.price" :min="0" :precision="2" :step="10" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="会员价">
              <el-input-number v-model="form.memberPrice" :min="0" :precision="2" :step="10" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="成本价">
              <el-input-number v-model="form.costPrice" :min="0" :precision="2" :step="10" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="原价">
              <el-input-number v-model="form.originalPrice" :min="0" :precision="2" :step="10" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">服务参数</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="耗时(分钟)">
              <el-input-number v-model="form.duration" :min="5" :step="5" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model.number="form.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" style="margin-top: 6px" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="服务描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="选填，简单描述一下服务内容" />
        </el-form-item>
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
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getProductPage, createProduct, updateProduct, deleteProduct, getProductCategoryList } from '@/api/biz/product'
import { generateCode } from '@/api/biz/common'

const loading = ref(false)
const submitting = ref(false)
const showDialog = ref(false)
const dialogTitle = ref('新增服务')
const formRef = ref<FormInstance>()
const total = ref(0)
const tableData = ref<any[]>([])
const categoryList = ref<any[]>([])

const categoryMap = computed(() => {
  const map: Record<number, string> = {}
  categoryList.value.forEach((c: any) => { map[c.id] = c.categoryName })
  return map
})

const DEFAULT_CATEGORIES = [
  { id: 1, parentId: 0, categoryName: '宠物食品', categoryType: 1, sort: 1, status: 1 },
  { id: 2, parentId: 0, categoryName: '宠物用品', categoryType: 1, sort: 2, status: 1 },
  { id: 3, parentId: 0, categoryName: '宠物玩具', categoryType: 1, sort: 3, status: 1 },
  { id: 4, parentId: 0, categoryName: '洗护用品', categoryType: 1, sort: 4, status: 1 },
  { id: 5, parentId: 0, categoryName: '医疗用品', categoryType: 1, sort: 5, status: 1 },
  { id: 6, parentId: 0, categoryName: '美容服务', categoryType: 2, sort: 6, status: 1 },
  { id: 7, parentId: 0, categoryName: '寄养服务', categoryType: 2, sort: 7, status: 1 },
  { id: 8, parentId: 0, categoryName: '训练服务', categoryType: 2, sort: 8, status: 1 }
]

async function loadCategoryList() {
  try {
    const res: any = await getProductCategoryList()
    const data = res.data
    if (Array.isArray(data) && data.length > 0) {
      categoryList.value = data
    } else {
      categoryList.value = DEFAULT_CATEGORIES
    }
  } catch {
    categoryList.value = DEFAULT_CATEGORIES
  }
}

const queryParams = reactive({
  keyword: '',
  productType: 2,
  status: undefined as number | undefined,
  pageNum: 1,
  pageSize: 10
})

const form = reactive<any>({
  id: null, productName: '', productCode: '', categoryId: null,
  productType: 2, price: 0, memberPrice: 0, costPrice: 0, originalPrice: 0,
  duration: 30, sort: 0, status: 1, description: ''
})

const rules: FormRules = {
  productName: [{ required: true, message: '请输入服务名称', trigger: 'blur' }],
  price: [{ required: true, message: '请输入售价', trigger: 'blur' }]
}

function formatTime(t: string) {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 19)
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getProductPage(queryParams)
    const list = res.data?.list || []
    tableData.value = list.map(normalizeRow)
    total.value = res.data?.total || 0
  } catch {
    tableData.value = []
  } finally {
    loading.value = false
  }
}

function normalizeRow(row: any) {
  if (!row) return row
  return {
    ...row,
    productName: row.productName ?? row.product_name,
    productCode: row.productCode ?? row.product_code,
    categoryId: row.categoryId ?? row.category_id,
    price: row.price ?? 0,
    memberPrice: row.memberPrice ?? row.member_price ?? 0,
    costPrice: row.costPrice ?? row.cost_price ?? 0,
    originalPrice: row.originalPrice ?? row.original_price ?? 0,
    duration: row.duration ?? row.service_duration ?? 30,
    sort: row.sort ?? 0,
    status: row.status ?? 1,
    description: row.description ?? ''
  }
}

function handleSearch() { queryParams.pageNum = 1; loadData() }
function handleReset() { queryParams.keyword = ''; queryParams.status = undefined; handleSearch() }

async function handleAdd() {
  dialogTitle.value = '新增服务'
  Object.assign(form, { id: null, productName: '', productCode: '', categoryId: null, productType: 2, price: 0, memberPrice: 0, costPrice: 0, originalPrice: 0, duration: 30, sort: 0, status: 1, description: '' })
  try {
    const res: any = await generateCode('product')
    form.productCode = res.data || res
  } catch {}
  showDialog.value = true
}

function handleEdit(row: any) {
  dialogTitle.value = '编辑服务'
  Object.assign(form, {
    id: null, productName: '', productCode: '', categoryId: null, productType: 2,
    price: 0, memberPrice: 0, costPrice: 0, originalPrice: 0,
    duration: 30, sort: 0, status: 1, description: ''
  }, row)
  form.memberPrice = Number(row.memberPrice) || 0
  form.duration = Number(row.duration) || 30
  form.price = Number(row.price) || 0
  form.costPrice = Number(row.costPrice) || 0
  form.originalPrice = Number(row.originalPrice) || 0
  form.sort = Number(row.sort) || 0
  showDialog.value = true
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定要删除服务"${row.productName}"吗？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
  await deleteProduct(row.id)
  ElMessage.success('删除成功')
  loadData()
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const price = Number(form.price) || 0
    const memberPrice = Number(form.memberPrice) || 0
    const costPrice = Number(form.costPrice) || 0
    const originalPrice = Number(form.originalPrice) || 0
    const duration = Number(form.duration) || 30
    const sort = Number(form.sort) || 0
    const status = form.status === 1 || form.status === '1' ? 1 : 0
    const payload = {
      id: form.id,
      productName: form.productName,
      product_name: form.productName,
      productCode: form.productCode,
      product_code: form.productCode,
      categoryId: form.categoryId,
      category_id: form.categoryId,
      productType: 2,
      product_type: 2,
      price,
      memberPrice,
      member_price: memberPrice,
      costPrice,
      cost_price: costPrice,
      originalPrice,
      original_price: originalPrice,
      duration,
      sort,
      status,
      description: form.description || ''
    }
    if (form.id) await updateProduct(payload); else await createProduct(payload)
    ElMessage.success(form.id ? '更新成功' : '创建成功')
    showDialog.value = false
    loadData()
  } finally { submitting.value = false }
}

onMounted(() => { loadData(); loadCategoryList() })
</script>

<style lang="scss" scoped>
.service-page {
  .page-header {
    display: flex;
    justify-content: space-between;
    margin-bottom: 16px;

    .header-left {
      display: flex;
      gap: 12px;
    }
  }

  .product-name { font-weight: 500; color: #333; }
  .product-code { font-size: 12px; color: #999; margin-top: 2px; }

  .pagination {
    margin-top: 16px;
    justify-content: flex-end;
  }
}
</style>
