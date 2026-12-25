<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="项目名称/编码" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.serviceType" placeholder="分类" clearable style="width:130px">
              <el-option label="洗澡" :value="1" /><el-option label="美容" :value="2" />
              <el-option label="SPA" :value="3" /><el-option label="造型" :value="4" /><el-option label="其他" :value="9" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增项目</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="serviceCode" label="编码" width="160" />
        <el-table-column prop="serviceName" label="项目名称" width="160" />
        <el-table-column label="分类" width="100">
          <template #default="{ row }">{{ categoryMap[row.serviceType] || '-' }}</template>
        </el-table-column>
        <el-table-column prop="unit" label="单位" width="80" />
        <el-table-column label="价格" width="100">
          <template #default="{ row }">¥{{ formatMoney(row.price) }}</template>
        </el-table-column>
        <el-table-column label="会员价" width="100">
          <template #default="{ row }">
            <span v-if="row.memberPrice" class="price-member">¥{{ formatMoney(row.memberPrice) }}</span>
            <span v-else class="price-empty">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="duration" label="耗时(分钟)" width="100" />
        <el-table-column prop="commissionRate" label="提成比率(%)" width="110" />
        <el-table-column prop="description" label="说明" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'warning' : 'success'" @click="handleToggleStatus(row)">
              {{ row.status === 1 ? '停用' : '启用' }}
            </el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="720px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col v-if="form.id" :span="12"><el-form-item label="项目编码"><el-input v-model="form.serviceCode" disabled /></el-form-item></el-col>
          <el-col :span="form.id ? 12 : 24"><el-form-item label="项目名称" prop="serviceName"><el-input v-model="form.serviceName" placeholder="如 基础洗澡" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="分类" prop="serviceType"><el-select v-model.number="form.serviceType" style="width:100%">
              <el-option label="洗澡" :value="1" /><el-option label="美容" :value="2" /><el-option label="SPA" :value="3" /><el-option label="造型" :value="4" /><el-option label="其他" :value="9" />
            </el-select></el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="单位"><el-input v-model="form.unit" placeholder="次/只" /></el-form-item></el-col>
        </el-row>
        <el-divider content-position="left">价格与工时</el-divider>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="价格" prop="price"><el-input-number v-model="form.price" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="会员价"><el-input-number v-model="form.memberPrice" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12"><el-form-item label="耗时(分钟)"><el-input-number v-model="form.duration" :min="0" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="提成比率(%)"><el-input-number v-model="form.commissionRate" :min="0" :max="100" :precision="1" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="说明"><el-input v-model="form.description" type="textarea" :rows="3" /></el-form-item>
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
import { getServiceItemPage, createServiceItem, updateServiceItem, updateServiceItemStatus, deleteServiceItem } from '@/api/biz/service'

const categoryMap: Record<number, string> = { 1: '洗澡', 2: '美容', 3: 'SPA', 4: '造型', 9: '其他' }
const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const queryParams = reactive({ keyword: '', serviceType: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, serviceCode: '', serviceName: '', serviceType: 1, unit: '次', price: 0, memberPrice: 0, duration: 0, commissionRate: 0, status: 1, description: '' })
const rules = { serviceName: [{ required: true, message: '请输入项目名称', trigger: 'blur' }], serviceType: [{ required: true, message: '请选择分类', trigger: 'change' }], price: [{ required: true, message: '请输入价格', trigger: 'blur' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getServiceItemPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', serviceType: undefined, pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增项目'; Object.assign(form, { id: null, serviceCode: '', serviceName: '', serviceType: 1, unit: '次', price: 0, memberPrice: 0, duration: 0, commissionRate: 0, status: 1, description: '' }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑项目'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm(`确定删除"${row.serviceName}"吗？`, '提示', { type: 'warning' }); await deleteServiceItem(row.id); ElMessage.success('删除成功'); loadData() }
async function handleToggleStatus(row: any) {
  const next = row.status === 1 ? 0 : 1
  const label = next === 1 ? '启用' : '停用'
  await ElMessageBox.confirm(`确定${label}"${row.serviceName}"吗？`, '提示', { type: 'warning' })
  await updateServiceItemStatus(row.id, next)
  ElMessage.success(label + '成功')
  loadData()
}
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateServiceItem(form); else await createServiceItem(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => loadData())
</script>

<style lang="scss" scoped>
.page {
  .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } }
  .pagination { margin-top: 16px; justify-content: flex-end; display: flex; }

  .price-member   { font-weight: 600; color: #722ed1; }
  .price-empty    { color: #c0c4cc; }
}
</style>
