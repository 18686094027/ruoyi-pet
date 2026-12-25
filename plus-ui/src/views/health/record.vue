<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="宠物/症状/诊断" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.recordType" placeholder="类型" clearable style="width:120px">
              <el-option label="就诊" :value="1" /><el-option label="体检" :value="2" /><el-option label="手术" :value="3" /><el-option label="其他" :value="9" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增记录</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="petName" label="宠物" width="120">
          <template #default="{ row }">{{ row.petName || '-' }}<span v-if="row.petBreed" style="color:#999"> ({{ row.petBreed }})</span></template>
        </el-table-column>
        <el-table-column label="类型" width="90"><template #default="{ row }">{{ typeMap[row.recordType] || '-' }}</template></el-table-column>
        <el-table-column prop="symptom" label="症状" width="180" show-overflow-tooltip />
        <el-table-column prop="diagnosis" label="诊断" width="180" show-overflow-tooltip />
        <el-table-column prop="treatment" label="治疗方案" min-width="200" show-overflow-tooltip />
        <el-table-column prop="operatorName" label="医生" width="100" />
        <el-table-column prop="visitDate" label="就诊日期" width="120" />
        <el-table-column label="费用" width="100"><template #default="{ row }">¥{{ formatMoney(row.cost) }}</template></el-table-column>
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

    <el-dialog v-model="showDialog" :title="dialogTitle" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="宠物" prop="petId"><el-select v-model="form.petId" placeholder="选择宠物" filterable style="width:100%">
            <el-option v-for="p in petList" :key="p.value" :label="p.label" :value="p.value" />
          </el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="类型" prop="recordType"><el-select v-model.number="form.recordType" style="width:100%">
            <el-option label="就诊" :value="1" /><el-option label="体检" :value="2" /><el-option label="手术" :value="3" /><el-option label="其他" :value="9" />
          </el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="就诊日期" prop="visitDate"><el-date-picker v-model="form.visitDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="费用"><el-input-number v-model="form.cost" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="症状" prop="symptom"><el-input v-model="form.symptom" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="诊断"><el-input v-model="form.diagnosis" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="治疗方案"><el-input v-model="form.treatment" type="textarea" :rows="2" /></el-form-item>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="医生"><el-input v-model="form.operatorName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="是否康复"><el-switch v-model="form.recovered" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getHealthRecordPage, createHealthRecord, updateHealthRecord, deleteHealthRecord } from '@/api/biz/health'
import { getPetList } from '@/api/biz/pet'

const typeMap: Record<number, string> = { 1: '就诊', 2: '体检', 3: '手术', 9: '其他' }
const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const petList = ref<any[]>([])
const queryParams = reactive({ keyword: '', recordType: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, petId: null, recordType: 1, symptom: '', diagnosis: '', treatment: '', cost: 0, visitDate: '', operatorName: '', recovered: 0 })
const rules = { petId: [{ required: true, message: '请选择宠物', trigger: 'change' }], recordType: [{ required: true, message: '请选择类型', trigger: 'change' }], symptom: [{ required: true, message: '请输入症状', trigger: 'blur' }], visitDate: [{ required: true, message: '请选择日期', trigger: 'change' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getHealthRecordPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', recordType: undefined, pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增健康记录'; Object.assign(form, { id: null, petId: null, recordType: 1, symptom: '', diagnosis: '', treatment: '', cost: 0, visitDate: new Date().toISOString().slice(0, 10), operatorName: '', recovered: 0 }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑健康记录'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm('确定删除？', '提示', { type: 'warning' }); await deleteHealthRecord(row.id); ElMessage.success('删除成功'); loadData() }
async function loadPets() { try { const res: any = await getPetList(); petList.value = res.data || [] } catch {} }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateHealthRecord(form); else await createHealthRecord(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => { loadPets(); loadData() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>