<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="套餐名称" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增套餐</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="packageName" label="套餐名称" width="180" />
        <el-table-column label="服务项目" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-for="(item, i) in row.items?.split(',')" :key="i" size="small" style="margin-right:4px">{{ item }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="总次数" width="100" align="center">
          <template #default="{ row }"><strong>{{ row.totalCount || 0 }}</strong> 次</template>
        </el-table-column>
        <el-table-column label="售价" width="120">
          <template #default="{ row }"><span style="color:#f56c6c;font-weight:600">¥{{ formatMoney(row.price) }}</span></template>
        </el-table-column>
        <el-table-column prop="validDays" label="有效期(天)" width="110" align="center" />
        <el-table-column prop="saleCount" label="已售" width="90" align="center" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '上架' : '下架' }}</el-tag></template>
        </el-table-column>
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

    <el-dialog v-model="showDialog" :title="dialogTitle" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="套餐名称" prop="packageName"><el-input v-model="form.packageName" placeholder="如 洗澡10次卡" /></el-form-item>
        <el-form-item label="服务项目" prop="itemIds">
          <el-select v-model="form.itemIds" multiple filterable placeholder="选择包含的服务项目" style="width:100%">
            <el-option v-for="it in serviceItemList" :key="it.id" :label="it.itemName + ' (¥' + it.price + ')'" :value="it.id" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="总次数"><el-input-number v-model="form.totalCount" :min="1" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="售价(元)" prop="price"><el-input-number v-model="form.price" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="有效期(天)"><el-input-number v-model="form.validDays" :min="30" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="适用范围"><el-radio-group v-model.number="form.scope"><el-radio :value="1">全场</el-radio><el-radio :value="2">指定分类</el-radio></el-radio-group></el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item>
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
import { getCardPackagePage, createCardPackage, updateCardPackage, deleteCardPackage } from '@/api/biz/memberCard'
import { getServiceItemList } from '@/api/biz/service'

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const serviceItemList = ref<any[]>([])
const queryParams = reactive({ keyword: '', pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, packageName: '', itemIds: [] as number[], totalCount: 10, price: 0, validDays: 365, scope: 1, status: 1, description: '' })
const rules = { packageName: [{ required: true, message: '请输入套餐名称', trigger: 'blur' }], itemIds: [{ required: true, message: '请选择服务项目', trigger: 'change' }], price: [{ required: true, message: '请输入售价', trigger: 'blur' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getCardPackagePage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
async function loadServiceItems() { try { const res: any = await getServiceItemList(); serviceItemList.value = res.data || [] } catch {} }
function handleReset() { Object.assign(queryParams, { keyword: '', pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增次卡套餐'; Object.assign(form, { id: null, packageName: '', itemIds: [], totalCount: 10, price: 0, validDays: 365, scope: 1, status: 1, description: '' }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑套餐'; Object.assign(form, row, { itemIds: row.itemIds ? row.itemIds.split(',').map(Number) : [] }); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm(`确定删除"${row.packageName}"吗？`, '提示', { type: 'warning' }); await deleteCardPackage(row.id); ElMessage.success('删除成功'); loadData() }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateCardPackage(form); else await createCardPackage(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => { loadServiceItems(); loadData() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>