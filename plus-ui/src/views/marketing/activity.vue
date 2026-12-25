<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="活动名称" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.activityType" placeholder="类型" clearable style="width:140px">
              <el-option label="满减活动" :value="1" /><el-option label="第二件半价" :value="2" /><el-option label="限时折扣" :value="3" /><el-option label="新客优惠" :value="4" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增活动</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="activityName" label="活动名称" width="180" />
        <el-table-column label="类型" width="120"><template #default="{ row }">{{ activityTypeMap[row.activityType] || '-' }}</template></el-table-column>
        <el-table-column label="时间" width="220"><template #default="{ row }">{{ row.startTime }} ~ {{ row.endTime }}</template></el-table-column>
        <el-table-column prop="description" label="规则说明" min-width="200" show-overflow-tooltip />
        <el-table-column prop="joinCount" label="参与次数" width="100" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 0" type="info" size="small">未开始</el-tag>
            <el-tag v-else-if="row.status === 1" type="success" size="small">进行中</el-tag>
            <el-tag v-else type="warning" size="small">已结束</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="success" @click="handleStart(row)">开始</el-button>
            <el-button v-if="row.status === 1" link type="warning" @click="handleEnd(row)">结束</el-button>
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="560px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="活动名称" prop="activityName"><el-input v-model="form.activityName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="类型" prop="activityType"><el-select v-model.number="form.activityType" style="width:100%">
            <el-option label="满减活动" :value="1" /><el-option label="第二件半价" :value="2" /><el-option label="限时折扣" :value="3" /><el-option label="新客优惠" :value="4" />
          </el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="开始时间" prop="startTime"><el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="结束时间" prop="endTime"><el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="门槛金额"><el-input-number v-model="form.thresholdAmount" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="优惠金额"><el-input-number v-model="form.discountAmount" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="折扣率"><el-input-number v-model="form.discountRate" :min="0" :max="1" :step="0.1" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="规则说明"><el-input v-model="form.description" type="textarea" :rows="3" placeholder="如：满200减30，全场商品可用" /></el-form-item>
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
import { getActivityPage, createActivity, updateActivity, deleteActivity, startActivity, endActivity } from '@/api/biz/marketing'

const activityTypeMap: Record<number, string> = { 1: '满减活动', 2: '第二件半价', 3: '限时折扣', 4: '新客优惠' }
const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const queryParams = reactive({ keyword: '', activityType: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, activityName: '', activityType: 1, startTime: '', endTime: '', thresholdAmount: 0, discountAmount: 0, discountRate: 1, description: '' })
const rules = { activityName: [{ required: true, message: '请输入活动名称', trigger: 'blur' }], activityType: [{ required: true, message: '请选择类型', trigger: 'change' }], startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }], endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getActivityPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', activityType: undefined, pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增活动'; Object.assign(form, { id: null, activityName: '', activityType: 1, startTime: '', endTime: '', thresholdAmount: 0, discountAmount: 0, discountRate: 1, description: '' }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑活动'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm(`确定删除"${row.activityName}"吗？`, '提示', { type: 'warning' }); await deleteActivity(row.id); ElMessage.success('删除成功'); loadData() }
async function handleStart(row: any) { await ElMessageBox.confirm('确认开始活动？'); await startActivity(row.id); ElMessage.success('已开始'); loadData() }
async function handleEnd(row: any) { await ElMessageBox.confirm('确认结束活动？'); await endActivity(row.id); ElMessage.success('已结束'); loadData() }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateActivity(form); else await createActivity(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => loadData())
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>