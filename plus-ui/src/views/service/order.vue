<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="订单号/会员/宠物" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:120px">
              <el-option label="待服务" :value="0" /><el-option label="服务中" :value="1" />
              <el-option label="已完成" :value="2" /><el-option label="已取消" :value="3" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增服务单</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column prop="memberName" label="会员" width="110" />
        <el-table-column prop="petName" label="宠物" width="140">
          <template #default="{ row }">{{ row.petName || '-' }}<span v-if="row.petBreed" style="color:#999"> ({{ row.petBreed }})</span></template>
        </el-table-column>
        <el-table-column prop="serviceItemName" label="服务项目" width="160" />
        <el-table-column prop="staffName" label="服务技师" width="110" />
        <el-table-column prop="appointmentTime" label="预约时间" width="170" />
        <el-table-column label="金额" width="100">
          <template #default="{ row }">¥{{ formatMoney(row.price) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag :type="statusTag(row.status)" size="small">{{ statusText(row.status) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="success" @click="handleStart(row)">开始服务</el-button>
            <el-button v-if="row.status === 1" link type="warning" @click="handleFinish(row)">完成</el-button>
            <el-button v-if="row.status !== 2 && row.status !== 3" link type="danger" @click="handleCancel(row)">取消</el-button>
            <el-button v-if="row.status !== 2" link @click="handleEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 2" link type="primary" @click="handleView(row)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="会员" prop="memberId">
              <el-select v-model="form.memberId" placeholder="选择会员" filterable style="width:100%" :disabled="isReadonly" @change="onMemberChange">
                <el-option v-for="m in memberList" :key="m.value" :label="m.label" :value="m.value" />
                <el-option v-if="form.memberId && !memberList.some((m: any) => m.value === form.memberId)" :key="'fb-m'" :label="form.memberName" :value="form.memberId" />
                <el-option v-if="!form.memberId && form.memberName" :key="'fb-m-name'" :label="form.memberName" :value="null" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="宠物" prop="petId">
              <el-select v-model="form.petId" placeholder="选择宠物" filterable style="width:100%" :disabled="isReadonly" @change="onPetChange">
                <el-option v-for="p in filteredPetList" :key="p.value" :label="p.label" :value="p.value" />
                <el-option v-if="form.petId && !filteredPetList.some((p: any) => p.value === form.petId)" :key="'fb-p'" :label="form.petName" :value="form.petId" />
                <el-option v-if="!form.petId && form.petName" :key="'fb-p-name'" :label="form.petName" :value="null" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item label="关联预约">
              <el-select v-model="form.appointmentId" placeholder="选择预约信息" filterable clearable style="width:100%" :disabled="isReadonly" @change="onAppointmentChange">
                <el-option v-for="a in appointmentOptions" :key="a.id" :label="a.label" :value="a.id" />
              </el-select>
              <div v-if="appointmentOptions.length === 0" style="color:#e6a23c;font-size:12px;line-height:1.6;margin-top:4px">
                当前店铺暂无待服务预约，请先到「预约管理」新增预约
              </div>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="服务项目" prop="serviceItemId">
              <el-select v-model="form.serviceItemId" placeholder="选择项目" filterable style="width:100%" :disabled="isReadonly" @change="onItemChange">
                <el-option v-for="it in itemList" :key="it.id" :label="it.serviceName + ' ¥' + it.price" :value="it.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="服务技师" prop="staffId">
              <el-select v-model="form.staffId" placeholder="选择技师" filterable style="width:100%" :disabled="isReadonly" @change="onStaffChange">
                <el-option v-for="s in staffList" :key="s.id" :label="s.realName" :value="s.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="预约时间" prop="appointmentTime"><el-date-picker v-model="form.appointmentTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" :disabled="isReadonly" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="金额"><el-input-number v-model="form.price" :precision="2" :min="0" controls-position="right" style="width:100%" :disabled="isReadonly" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" :disabled="isReadonly" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">{{ isReadonly ? '关闭' : '取消' }}</el-button>
        <el-button v-if="!isReadonly" type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getServiceOrderPage, createServiceOrder, updateServiceOrder, startService, finishService, cancelService, getServiceItemList, getStaffList } from '@/api/biz/service'
import { getMemberList } from '@/api/biz/member'
import { getPetList } from '@/api/biz/pet'
import { getAppointmentListForOrder } from '@/api/biz/appointment'

function statusText(s: number) { return ['待服务', '服务中', '已完成', '已取消'][s] || '未知' }
function statusTag(s: number) { return ['warning', 'primary', 'success', 'info'][s] || '' }
function formatMoney(v: any) { return (Number(v) || 0).toFixed(2) }

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const isReadonly = ref(false)
const memberList = ref<any[]>([]); const petList = ref<any[]>([]); const itemList = ref<any[]>([]); const staffList = ref<any[]>([])
const appointmentOptions = ref<any[]>([])
const queryParams = reactive({ keyword: '', status: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, appointmentId: null, memberId: null, memberName: '', petId: null, petName: '', petBreed: '', serviceItemId: null, serviceItemName: '', staffId: null, staffName: '', appointmentTime: '', price: 0, remark: '' })
const rules = computed(() => {
  const hasAppointment = !!form.appointmentId
  return {
    memberId: [{ required: !hasAppointment, message: '请选择会员', trigger: 'change' }],
    petId: [{ required: !hasAppointment, message: '请选择宠物', trigger: 'change' }],
    serviceItemId: [{ required: true, message: '请选择项目', trigger: 'change' }],
    staffId: [{ required: true, message: '请选择技师', trigger: 'change' }],
    appointmentTime: [{ required: true, message: '请选择预约时间', trigger: 'change' }]
  }
})

const filteredPetList = computed(() => {
  if (!form.memberId) return petList.value
  return petList.value.filter((p: any) => p.memberId === form.memberId)
})


function onMemberChange(val: number) {
  const m = memberList.value.find((x: any) => x.value === val)
  form.memberName = m ? (m.realName || m.nickname || m.label) : ''
}
function applyAppointment(a: any) {
  if (!a) return
  const memberLabel = a.memberName || a.memberPhone || ''
  if (a.memberId) {
    form.memberId = a.memberId
    const m = memberList.value.find((x: any) => x.value === a.memberId)
    form.memberName = m ? (m.realName || m.nickname || m.label) : memberLabel
    if (!m && memberLabel) memberList.value.push({ value: a.memberId, label: memberLabel, id: a.memberId, nickname: memberLabel, realName: a.memberName || '', phone: a.memberPhone || '' })
  } else {
    form.memberId = null
    form.memberName = memberLabel
  }
  form.petId = a.petId ?? null
  form.petName = a.petName || ''
  const p = petList.value.find((x: any) => x.value === a.petId)
  if (!p && a.petId) petList.value.push({ value: a.petId, label: a.petName || ('宠物#' + a.petId), id: a.petId, name: a.petName || '', breed: '', memberId: a.memberId })
  form.petBreed = p ? (p.breed || '') : ''
  form.serviceItemId = a.serviceItemId ?? null
  form.serviceItemName = a.serviceItemName || ''
  const it = itemList.value.find((x: any) => x.id === a.serviceItemId)
  if (it) form.price = it.price
  form.staffId = a.employeeId ?? null
  form.staffName = a.employeeName || ''
  form.appointmentTime = a.appointmentDate || a.appointmentTime || ''
}
function onAppointmentChange(val: number) {
  const a = appointmentOptions.value.find((x: any) => x.id === val)
  applyAppointment(a)
}
function onPetChange(val: number) {
  const p = petList.value.find((x: any) => x.value === val)
  form.petName = p ? (p.name || '') : ''
  form.petBreed = p ? (p.breed || '') : ''
  if (p && p.memberId && !form.memberId) {
    form.memberId = p.memberId
    const m = memberList.value.find((x: any) => x.value === p.memberId)
    form.memberName = m ? (m.realName || m.nickname || m.label) : ''
  }
}
function onItemChange(val: number) {
  const it = itemList.value.find((x: any) => x.id === val)
  if (it) { form.price = it.price; form.serviceItemName = it.serviceName || it.name || '' }
  else { form.serviceItemName = '' }
}
function onStaffChange(val: number) {
  const s = staffList.value.find((x: any) => x.id === val)
  form.staffName = s ? (s.realName || s.userName || '') : ''
}

async function loadData() {
  loading.value = true
  try { const res: any = await getServiceOrderPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', status: undefined, pageNum: 1 }); loadData() }
function resetForm() {
  Object.assign(form, { id: null, appointmentId: null, memberId: null, memberName: '', petId: null, petName: '', petBreed: '', serviceItemId: null, serviceItemName: '', staffId: null, staffName: '', appointmentTime: '', price: 0, remark: '' })
}
function handleView(row: any) { dialogTitle.value = '服务单详情'; isReadonly.value = true; Object.assign(form, row); showDialog.value = true }
async function handleAdd() {
  dialogTitle.value = '新增服务单'; resetForm(); isReadonly.value = false; showDialog.value = true
  try { const res: any = await getAppointmentListForOrder(); appointmentOptions.value = res.data || [] } catch (e) { console.error('预约列表加载失败', e) }
}
function handleEdit(row: any) {
  dialogTitle.value = '编辑服务单'; isReadonly.value = false; Object.assign(form, row); showDialog.value = true
}
async function handleStart(row: any) { await ElMessageBox.confirm('确认开始服务？', '提示'); await startService(row.id); ElMessage.success('已开始'); loadData() }
async function handleFinish(row: any) { await ElMessageBox.confirm('确认服务完成？', '提示'); await finishService(row.id); ElMessage.success('已完成'); loadData() }
async function handleCancel(row: any) { await ElMessageBox.prompt('请输入取消原因', '取消服务', { inputPattern: /.+/, inputErrorMessage: '请输入取消原因' }); await cancelService(row.id); ElMessage.success('已取消'); loadData() }

async function loadOptions() {
  try { const res: any = await getMemberList(); memberList.value = res.data || [] } catch {}
  try { const res: any = await getPetList(); petList.value = res.data || [] } catch {}
  try { const res: any = await getServiceItemList(); itemList.value = res.data || [] } catch {}
  try { const res: any = await getStaffList('staff'); staffList.value = res.data || [] } catch {}
  try { const res: any = await getAppointmentListForOrder(); appointmentOptions.value = res.data || [] } catch {}
}
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateServiceOrder(form); else await createServiceOrder(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(async () => { await loadOptions(); loadData() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>
