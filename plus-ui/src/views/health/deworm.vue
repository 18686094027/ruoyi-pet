<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="宠物/驱虫药" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.dewormType" placeholder="类型" clearable style="width:120px">
              <el-option label="体内" :value="1" /><el-option label="体外" :value="2" /><el-option label="体内外" :value="3" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增驱虫</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="petName" label="宠物" width="120" />
        <el-table-column label="类型" width="90"><template #default="{ row }">{{ row.dewormType === 1 ? '体内' : row.dewormType === 2 ? '体外' : '体内外' }}</template></el-table-column>
        <el-table-column prop="medicineName" label="驱虫药" width="140" />
        <el-table-column prop="dosage" label="剂量" width="100" />
        <el-table-column label="驱虫日期" width="120"><template #default="{ row }">{{ row.dewormDate }}</template></el-table-column>
        <el-table-column label="下次驱虫" width="120">
          <template #default="{ row }">
            <span :style="{ color: isExpiring(row.nextDewormDate) ? '#f56c6c' : '' }">{{ row.nextDewormDate || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="110" />
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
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
          <el-col :span="12"><el-form-item label="类型" prop="dewormType"><el-select v-model.number="form.dewormType" style="width:100%">
            <el-option label="体内驱虫" :value="1" /><el-option label="体外驱虫" :value="2" /><el-option label="体内外同驱" :value="3" />
          </el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="驱虫药" prop="medicineName"><el-input v-model="form.medicineName" placeholder="如 福来恩、拜耳" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="剂量"><el-input v-model="form.dosage" placeholder="如 1支、1片" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="驱虫日期" prop="dewormDate"><el-date-picker v-model="form.dewormDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="下次驱虫"><el-date-picker v-model="form.nextDewormDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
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
import { getDewormPage, createDeworm, updateDeworm, deleteDeworm } from '@/api/biz/health'
import { getPetList } from '@/api/biz/pet'

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const petList = ref<any[]>([])
const queryParams = reactive({ keyword: '', dewormType: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, petId: null, dewormType: 1, medicineName: '', dosage: '', dewormDate: '', nextDewormDate: '', remark: '' })
const rules = { petId: [{ required: true, message: '请选择宠物', trigger: 'change' }], dewormType: [{ required: true, message: '请选择类型', trigger: 'change' }], medicineName: [{ required: true, message: '请输入驱虫药', trigger: 'blur' }], dewormDate: [{ required: true, message: '请选择日期', trigger: 'change' }] }

function isExpiring(dateStr: string) {
  if (!dateStr) return false
  const diff = (new Date(dateStr).getTime() - new Date().getTime()) / (1000 * 60 * 60 * 24)
  return diff <= 7 && diff >= 0
}
async function loadData() {
  loading.value = true
  try { const res: any = await getDewormPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', dewormType: undefined, pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增驱虫记录'; Object.assign(form, { id: null, petId: null, dewormType: 1, medicineName: '', dosage: '', dewormDate: new Date().toISOString().slice(0, 10), nextDewormDate: '', remark: '' }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑驱虫记录'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm('确定删除？', '提示', { type: 'warning' }); await deleteDeworm(row.id); ElMessage.success('删除成功'); loadData() }
async function loadPets() { try { const res: any = await getPetList(); petList.value = res.data || [] } catch {} }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateDeworm(form); else await createDeworm(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => { loadPets(); loadData() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>