<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="宠物名字/疫苗名称" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="expiringDays" placeholder="到期提醒" clearable style="width:140px">
              <el-option label="7天内到期" :value="7" /><el-option label="15天内到期" :value="15" /><el-option label="30天内到期" :value="30" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增接种</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="petName" label="宠物" width="120">
          <template #default="{ row }">{{ row.petName || '-' }}<span v-if="row.petBreed" style="color:#999"> ({{ row.petBreed }})</span></template>
        </el-table-column>
        <el-table-column prop="vaccineName" label="疫苗名称" width="140" />
        <el-table-column prop="batchNo" label="批号" width="130" />
        <el-table-column label="接种日期" width="120"><template #default="{ row }">{{ row.vaccineDate || '-' }}</template></el-table-column>
        <el-table-column label="到期日期" width="120">
          <template #default="{ row }">
            <span :style="{ color: isExpiring(row.expireDate) ? '#f56c6c' : '' }">{{ row.expireDate || '-' }}</span>
            <el-tag v-if="isExpiring(row.expireDate)" type="danger" size="small" style="margin-left:4px">到期</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operatorName" label="接种医生" width="110" />
        <el-table-column prop="reaction" label="反应" width="140" show-overflow-tooltip />
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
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
          <el-col :span="12"><el-form-item label="疫苗名称" prop="vaccineName"><el-input v-model="form.vaccineName" placeholder="如 狂犬、四联" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="疫苗批号"><el-input v-model="form.batchNo" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="接种医生"><el-input v-model="form.operatorName" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="接种日期" prop="vaccineDate"><el-date-picker v-model="form.vaccineDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="到期日期" prop="expireDate"><el-date-picker v-model="form.expireDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="反应"><el-input v-model="form.reaction" placeholder="无/轻微发烧/..." /></el-form-item>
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
import { getVaccinePage, createVaccine, updateVaccine, deleteVaccine, getExpiringVaccines } from '@/api/biz/health'
import { getPetList } from '@/api/biz/pet'

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const petList = ref<any[]>([]); const expiringDays = ref<number | undefined>()
const queryParams = reactive({ keyword: '', pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, petId: null, vaccineName: '', batchNo: '', vaccineDate: '', expireDate: '', operatorName: '', reaction: '', remark: '' })
const rules = { petId: [{ required: true, message: '请选择宠物', trigger: 'change' }], vaccineName: [{ required: true, message: '请输入疫苗名称', trigger: 'blur' }], vaccineDate: [{ required: true, message: '请选择接种日期', trigger: 'change' }] }

function isExpiring(dateStr: string) {
  if (!dateStr) return false
  const diff = (new Date(dateStr).getTime() - new Date().getTime()) / (1000 * 60 * 60 * 24)
  return diff <= 30 && diff >= 0
}

async function loadData() {
  loading.value = true
  try {
    let res: any
    if (expiringDays.value) { res = await getExpiringVaccines(expiringDays.value); tableData.value = res.data || []; total.value = tableData.value.length }
    else { res = await getVaccinePage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  } catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', pageNum: 1 }); expiringDays.value = undefined; loadData() }
function handleAdd() { dialogTitle.value = '新增疫苗接种'; Object.assign(form, { id: null, petId: null, vaccineName: '', batchNo: '', vaccineDate: new Date().toISOString().slice(0, 10), expireDate: '', operatorName: '', reaction: '', remark: '' }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑接种记录'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm('确定删除？', '提示', { type: 'warning' }); await deleteVaccine(row.id); ElMessage.success('删除成功'); loadData() }
async function loadPets() { try { const res: any = await getPetList(); petList.value = res.data || [] } catch {} }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateVaccine(form); else await createVaccine(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => { loadPets(); loadData() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>