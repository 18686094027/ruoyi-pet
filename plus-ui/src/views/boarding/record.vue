<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="订单号/宠物" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始" end-placeholder="结束" />
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增记录</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="orderNo" label="寄养订单" width="180" />
        <el-table-column prop="petName" label="宠物" width="110" />
        <el-table-column label="记录类型" width="110">
          <template #default="{ row }">{{ recordTypeMap[row.recordType] || '-' }}</template>
        </el-table-column>
        <el-table-column prop="content" label="记录内容" min-width="200" show-overflow-tooltip />
        <el-table-column prop="feederName" label="执行人" width="110" />
        <el-table-column prop="recordTime" label="记录时间" width="160" />
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }"><el-button link type="danger" @click="handleDelete(row)">删除</el-button></template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" title="新增日常记录" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-divider content-position="left">基本信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="寄养订单" prop="orderId">
              <el-select v-model="form.orderId" placeholder="选择寄养订单" filterable style="width:100%">
                <el-option v-for="o in orderList" :key="o.id" :label="o.orderNo + ' - ' + o.petName" :value="o.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="记录类型" prop="recordType">
              <el-select v-model.number="form.recordType" style="width:100%">
                <el-option v-for="(v, k) in recordTypeMap" :key="k" :label="v" :value="Number(k)" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="记录时间" prop="recordTime">
              <el-date-picker v-model="form.recordTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="3" placeholder="如：喂食30g狗粮、散步30分钟" />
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getRecordPage, createRecord, deleteRecord, getBoardingOrderPage } from '@/api/biz/boarding'

const recordTypeMap: Record<number, string> = { 1: '喂食', 2: '饮水', 3: '遛弯', 4: '清洁', 5: '服药', 6: '异常情况', 9: '其他' }

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([]); const orderList = ref<any[]>([])
const dateRange = ref<string[]>([])
const queryParams = reactive({ keyword: '', dateStart: '', dateEnd: '', pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, orderId: null, recordType: 1, content: '', recordTime: '' })
const rules = { orderId: [{ required: true, message: '请选择寄养订单', trigger: 'change' }], recordType: [{ required: true, message: '请选择类型', trigger: 'change' }], content: [{ required: true, message: '请输入内容', trigger: 'blur' }] }

async function loadData() {
  loading.value = true
  if (dateRange.value?.length === 2) { queryParams.dateStart = dateRange.value[0]; queryParams.dateEnd = dateRange.value[1] }
  try { const res: any = await getRecordPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', dateStart: '', dateEnd: '', pageNum: 1 }); dateRange.value = []; loadData() }
async function loadOrders() { try { const res: any = await getBoardingOrderPage({ pageNum: 1, pageSize: 100, orderStatus: 1 }); orderList.value = res.data?.list || [] } catch {} }
function handleAdd() { Object.assign(form, { id: null, orderId: null, recordType: 1, content: '', recordTime: new Date().toISOString().slice(0, 19).replace('T', ' ') }); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm('确定删除该记录？', '提示', { type: 'warning' }); await deleteRecord(row.id); ElMessage.success('删除成功'); loadData() }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try { await createRecord(form); ElMessage.success('创建成功'); showDialog.value = false; loadData() }
  finally { submitting.value = false }
}
onMounted(() => { loadOrders(); loadData() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>
