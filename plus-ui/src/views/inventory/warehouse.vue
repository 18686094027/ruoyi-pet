<template>
  <div class="warehouse-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="搜索仓库名称/编码" style="width:240px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-tree-select
              v-if="isHqLevel"
              v-model="queryParams.storeId"
              :data="deptTree"
              :props="{ label: 'deptName', value: 'deptId', children: 'children' }"
              check-strictly
              clearable
              placeholder="所属部门"
              style="width:180px"
              @change="loadData"
            />
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:120px">
              <el-option label="启用" :value="1" />
              <el-option label="禁用" :value="0" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增仓库</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="warehouseName" label="仓库名称" min-width="140">
          <template #default="{ row }">
            {{ row.warehouseName }}
            <el-tag v-if="row.isDefault === 1" type="success" size="small" style="margin-left:6px">默认</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="warehouseCode" label="仓库编码" width="140" />
        <el-table-column v-if="isHqLevel" label="所属部门" width="140">
          <template #default="{ row }">{{ row.storeId ? (deptMap[row.storeId] || '-') : '总部共用' }}</template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }"><el-tag size="small">{{ warehouseTypeMap[row.warehouseType] || '门店仓' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
        <el-table-column prop="manager" label="负责人" width="100" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column prop="contact" label="联系人" width="100" />
        <el-table-column prop="contactPhone" label="联系人电话" width="130" />
        <el-table-column prop="area" label="面积(㎡)" width="100" />
        <el-table-column label="状态" width="80">
          <template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="仓库名称" prop="warehouseName"><el-input v-model="form.warehouseName" placeholder="必填" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="仓库编码"><el-input v-model="form.warehouseCode" placeholder="选填" /></el-form-item></el-col>
        </el-row>
        <el-row v-if="isHqLevel" :gutter="12">
          <el-col :span="12">
            <el-form-item label="所属部门">
              <el-tree-select
                v-model="form.storeId"
                :data="deptTree"
                :props="{ label: 'deptName', value: 'deptId', children: 'children' }"
                check-strictly
                clearable
                placeholder="不选则为总部共用仓"
                style="width:100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="仓库类型">
              <el-select v-model.number="form.warehouseType" style="width:100%">
                <el-option label="门店仓" :value="1" />
                <el-option label="中央仓" :value="2" />
                <el-option label="暂存仓" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="负责人"><el-input v-model="form.manager" placeholder="选填" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="联系电话"><el-input v-model="form.phone" placeholder="选填" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="面积(㎡)"><el-input-number v-model="form.area" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="联系人"><el-input v-model="form.contact" placeholder="选填" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="联系人电话"><el-input v-model="form.contactPhone" placeholder="选填" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="仓库地址"><el-input v-model="form.address" placeholder="选填" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="是否默认"><el-switch v-model.number="form.isDefault" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="状态"><el-switch v-model.number="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" /></el-form-item></el-col>
        </el-row>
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
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getWarehousePage, createWarehouse, updateWarehouse, deleteWarehouse, getWarehouseScope } from '@/api/biz/inventory'
import { handleTree } from '@/utils/ruoyi'

const warehouseTypeMap: Record<number, string> = { 1: '门店仓', 2: '中央仓', 3: '暂存仓' }
const depts = ref<any[]>([])
const deptTree = computed<any[]>(() => handleTree(depts.value, 'deptId'))
const deptMap = computed(() => {
  const m: any = {}
  depts.value.forEach((d: any) => { m[d.deptId] = d.deptName })
  return m
})
const isHqLevel = ref(false)
const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref('新增仓库'); const formRef = ref<FormInstance>(); const total = ref(0)
const tableData = ref<any[]>([])

const queryParams = reactive({ keyword: '', storeId: undefined as number | undefined, status: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, storeId: null, warehouseName: '', warehouseCode: '', warehouseType: 1, address: '', manager: '', phone: '', contact: '', contactPhone: '', area: null, isDefault: 0, status: 1 })
const rules = { warehouseName: [{ required: true, message: '请输入仓库名称', trigger: 'blur' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getWarehousePage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { queryParams.keyword = ''; queryParams.storeId = undefined; queryParams.status = undefined; loadData() }
function handleAdd() { dialogTitle.value = '新增仓库'; Object.assign(form, { id: null, storeId: null, warehouseName: '', warehouseCode: '', warehouseType: 1, address: '', manager: '', phone: '', contact: '', contactPhone: '', area: null, isDefault: 0, status: 1 }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑仓库'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm('确定删除仓库?' + row.warehouseName, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }); await deleteWarehouse(row.id); ElMessage.success('删除成功'); loadData() }
async function handleSubmit() {
  submitting.value = true
  try { if (form.id) await updateWarehouse(form); else await createWarehouse(form); ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData() }
  finally { submitting.value = false }
}
async function loadScope() {
  try {
    const res: any = await getWarehouseScope()
    isHqLevel.value = !!res.data?.hqLevel
    depts.value = res.data?.depts || []
  } catch { depts.value = []; isHqLevel.value = false }
}
onMounted(async () => { await loadScope(); loadData() })
</script>

<style lang="scss" scoped>
.warehouse-page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; } }
</style>
