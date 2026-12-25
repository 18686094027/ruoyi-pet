<template>
  <div class="appointment-page">
    <el-row :gutter="16">
      <el-col :span="18">
        <el-card>
          <template #header>
            <div class="card-header">
              <div>
                <el-button-group>
                  <el-button :type="activeDate === 'today' ? 'primary' : ''" @click="setDate('today')">今天</el-button>
                  <el-button :type="activeDate === 'tomorrow' ? 'primary' : ''" @click="setDate('tomorrow')">明天</el-button>
                  <el-button :type="activeDate === 'week' ? 'primary' : ''" @click="setDate('week')">本周</el-button>
                </el-button-group>
                <el-date-picker v-model="selectedDate" type="date" placeholder="选择日期" style="margin-left: 12px" @change="loadData" />
              </div>
              <el-button type="primary" :icon="Plus" @click="handleAdd">新增预约</el-button>
            </div>
          </template>

          <el-table :data="aptList" stripe v-loading="loading">
            <el-table-column prop="appointmentNo" label="预约编号" width="180" />
            <el-table-column label="宠物" width="140">
              <template #default="{ row }">{{ row.petName || '-' }}</template>
            </el-table-column>
            <el-table-column label="服务项目" width="160">
              <template #default="{ row }">
                {{ row.serviceItemName || row.serviceName || '-' }}
              </template>
            </el-table-column>
            <el-table-column label="指派技师" width="120">
              <template #default="{ row }">{{ row.employeeName || '-' }}</template>
            </el-table-column>
            <el-table-column label="预约时间" width="170">
              <template #default="{ row }">
                <div>{{ formatShort(row.startTime) }}</div>
                <div style="font-size:12px;color:#999">{{ formatShort(row.endTime) }}</div>
              </template>
            </el-table-column>
            <el-table-column prop="duration" label="时长(分钟)" width="100" />
            <el-table-column label="金额" width="100">
              <template #default="{ row }">¥{{ formatMoney(row.price ?? row.totalAmount) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="statusTag(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status !== 2" link type="primary" @click="handleEdit(row)">编辑</el-button>
                <el-button v-if="row.status !== 2" link type="danger" @click="handleDelete(row)">删除</el-button>
                <el-button v-if="row.status === 2" link type="primary" @click="handleView(row)">查看</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            class="pagination"
            v-model:current-page="queryParams.pageNum"
            v-model:page-size="queryParams.pageSize"
            :total="total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            @size-change="loadData"
            @current-change="loadData"
          />
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card>
          <template #header><span>今日预约统计</span></template>
          <div class="stats">
            <div class="stat-item">
              <div class="stat-value primary">{{ todayStats.total || 0 }}</div>
              <div class="stat-label">总预约</div>
            </div>
            <div class="stat-item">
              <div class="stat-value success">{{ todayStats.completed || 0 }}</div>
              <div class="stat-label">已完成</div>
            </div>
            <div class="stat-item">
              <div class="stat-value warning">{{ todayStats.pending || 0 }}</div>
              <div class="stat-label">待服务</div>
            </div>
            <div class="stat-item">
              <div class="stat-value danger">{{ todayStats.cancelled || 0 }}</div>
              <div class="stat-label">已取消</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="780px">
      <el-form ref="formRef" :model="form" label-width="100px">
        <el-divider content-position="left">基本信息</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="预约单号">
              <el-input v-model="form.appointmentNo" placeholder="自动生成" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="会员手机号">
              <el-input v-model="form.memberPhone" placeholder="输入手机号，自动关联" clearable :disabled="isReadonly" @blur="handlePhoneBlur" @keyup.enter="handlePhoneBlur" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="宠物" v-if="petSelectMode === 'select'">
              <el-select v-model="form.petSelect" placeholder="选择宠物" style="width:100%" @change="onPetSelect" clearable :disabled="isReadonly">
                <el-option v-for="p in petOptions" :key="p.value || p.id" :value="p.value || p.id"
                  :label="p.name + (p.breed ? ' (' + p.breed + ')' : '')" />
              </el-select>
              <div style="margin-top:4px" v-if="!isReadonly"><el-button link type="primary" @click="petSelectMode = 'manual'">手动输入</el-button></div>
            </el-form-item>
            <el-form-item label="宠物名" v-else>
              <el-input v-model="form.petName" placeholder="手动输入宠物名称" :disabled="isReadonly" />
              <div style="margin-top:4px" v-if="petOptions.length > 0 && !isReadonly"><el-button link type="primary" @click="petSelectMode = 'select'">改为选择</el-button></div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="服务项目">
              <el-select v-model="form.serviceItemId" placeholder="选择服务项目" style="width:100%" @change="onServiceItemChange" clearable :disabled="isReadonly">
                <el-option v-for="s in serviceItemOptions" :key="s.id" :value="s.id" :label="s.serviceName + ' ¥' + s.price" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">时间与技师</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="预约时间">
              <el-date-picker v-model="form.startTime" type="datetime" placeholder="选择开始时间" style="width:100%" format="YYYY-MM-DD HH:mm" value-format="YYYY-MM-DDTHH:mm:ss" :disabled="isReadonly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="指派技师">
              <el-select v-model="form.employeeId" placeholder="选择技师" style="width:100%" @change="onStaffChange" clearable :disabled="isReadonly">
                <el-option v-for="s in staffOptions" :key="s.id" :value="s.id" :label="s.realName || s.userName" />
              </el-select>
              <div style="margin-top:2px;font-size:12px;color:#999" v-if="staffOptions.length === 0">
                暂无技师，请先在「系统管理→用户管理」给用户分配 "staff" 角色
              </div>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="时长(分钟)">
              <el-input-number v-model="form.duration" :min="15" :step="15" controls-position="right" style="width:100%" :disabled="isReadonly" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="金额">
              <el-input-number v-model="form.totalAmount" :min="0" :precision="2" controls-position="right" style="width:100%" :disabled="isReadonly" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">状态与备注</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width:100%" :disabled="isReadonly">
                <el-option label="待服务" :value="1" />
                <el-option label="已完成" :value="2" />
                <el-option label="已取消" :value="3" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="选填" :disabled="isReadonly" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">{{ isReadonly ? '关闭' : '取消' }}</el-button>
        <el-button v-if="!isReadonly" type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 新增会员子弹窗 -->
    <el-dialog v-model="showMemberDialog" title="新增会员" width="480px" append-to-body>
      <el-form :model="memberForm" label-width="90px">
        <el-form-item label="手机号" required>
          <el-input v-model="memberForm.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="memberForm.nickname" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="memberForm.gender">
            <el-radio :value="0">未知</el-radio>
            <el-radio :value="1">男</el-radio>
            <el-radio :value="2">女</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="memberForm.remark" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showMemberDialog = false">取消</el-button>
        <el-button type="primary" :loading="memberSubmitting" @click="submitMember">确定</el-button>
      </template>
    </el-dialog>

    <!-- 新增宠物子弹窗 -->
    <el-dialog v-model="showPetDialog" title="新增宠物" width="480px" append-to-body>
      <el-form :model="petForm" label-width="90px">
        <el-form-item label="宠物名" required>
          <el-input v-model="petForm.name" placeholder="请输入宠物名" />
        </el-form-item>
        <el-form-item label="品种">
          <el-input v-model="petForm.breed" placeholder="如：金毛、英短" />
        </el-form-item>
        <el-form-item label="宠物类型">
          <el-select v-model="petForm.petType" placeholder="选择类型" style="width:100%">
            <el-option label="狗" :value="1" />
            <el-option label="猫" :value="2" />
            <el-option label="其他" :value="9" />
          </el-select>
        </el-form-item>
        <el-form-item label="性别">
          <el-radio-group v-model="petForm.gender">
            <el-radio :value="0">未知</el-radio>
            <el-radio :value="1">公</el-radio>
            <el-radio :value="2">母</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPetDialog = false">取消</el-button>
        <el-button type="primary" :loading="petSubmitting" @click="submitPet">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/modules/user'
import { getAppointmentPage, getTodayStats, createAppointment, updateAppointment, deleteAppointment } from '@/api/biz/appointment'
import { getMemberByPhone, createMember, shareMemberToStore } from '@/api/biz/member'
import { getPetList, createPet } from '@/api/biz/pet'
import { generateCode } from '@/api/biz/common'
import { getServiceItemList, getStaffList } from '@/api/biz/service'

const loading = ref(false)
const submitting = ref(false)
const userStore = useUserStore()
const showMemberDialog = ref(false); const memberSubmitting = ref(false)
const showPetDialog = ref(false); const petSubmitting = ref(false)
const memberForm = reactive<any>({ phone: '', nickname: '', gender: 0, remark: '' })
const petForm = reactive<any>({ name: '', breed: '', petType: 1, gender: 0, memberId: null })
const showDialog = ref(false)
const isReadonly = ref(false)
const dialogTitle = ref('新增预约')
const formRef = ref<FormInstance>()
const total = ref(0)
const aptList = ref<any[]>([])
const todayStats = reactive({ total: 0, completed: 0, pending: 0, cancelled: 0 })
const selectedDate = ref<string>(new Date().toISOString().split('T')[0])
const activeDate = ref('today')
const memberInfo = ref<any>(null)
const petOptions = ref<any[]>([])
const petSelectMode = ref<'select' | 'manual'>('manual')
const serviceItemOptions = ref<any[]>([])
const staffOptions = ref<any[]>([])

const queryParams = reactive({ date: selectedDate.value, status: undefined as number | undefined, pageNum: 1, pageSize: 20 })

const form = reactive<any>({
  id: null,
  appointmentNo: '',
  memberPhone: '',
  petName: '',
  petSelect: null,
  serviceItemId: null,
  serviceItemName: '',
  serviceType: null,
  employeeId: null,
  employeeName: '',
  startTime: null,
  duration: 30,
  totalAmount: 0,
  status: 1,
  remark: ''
})

function statusText(s: number) { return s === 1 ? '待服务' : s === 2 ? '已完成' : s === 3 ? '已取消' : s === 4 ? '进行中' : '-' }
function statusTag(s: number) { return s === 1 ? 'warning' : s === 2 ? 'success' : s === 3 ? 'info' : s === 4 ? 'primary' : '' }
function formatShort(t: string) { if (!t) return '-'; return t.replace('T', ' ').substring(0, 16) }
function formatMoney(v: any) { if (v == null) return '0.00'; return Number(v).toFixed(2) }

async function loadServiceItems() {
  try {
    const res: any = await getServiceItemList()
    const list = res.data || []
    serviceItemOptions.value = list.filter((s: any) => s.status === 1 || s.status == null)
  } catch { serviceItemOptions.value = [] }
}

async function loadStaff() {
  try {
    const res: any = await getStaffList('staff')
    staffOptions.value = res.data || []
  } catch { staffOptions.value = [] }
}

function onServiceItemChange(id: number) {
  if (!id) {
    form.serviceItemName = ''
    form.serviceType = null
    return
  }
  const item = serviceItemOptions.value.find(s => s.id === id)
  if (item) {
    form.serviceItemName = item.serviceName
    form.serviceType = item.serviceType ?? null
    if (item.price != null) form.totalAmount = Number(item.price)
    if (item.duration != null) form.duration = Number(item.duration)
  }
}

function onStaffChange(id: number) {
  if (!id) { form.employeeName = ''; return }
  const s = staffOptions.value.find(x => Number(x.id) === Number(id))
  if (s) form.employeeName = s.realName || s.userName
}

async function handlePhoneBlur() {
  const phone = form.memberPhone?.trim()
  memberInfo.value = null
  petOptions.value = []
  petSelectMode.value = 'manual'
  if (form.petSelect !== undefined) form.petSelect = null
  if (!phone || phone.length < 6) return
  try {
    const res: any = await getMemberByPhone(phone)
    const data = res.data
    if (data?.exists && data.visible) {
      memberInfo.value = data.member
      const petRes: any = await getPetList({ memberId: data.member.id })
      const pets = petRes.data || petRes.data?.list || petRes.data?.records || []
      if (pets.length > 0) {
        petOptions.value = pets
        petSelectMode.value = 'select'
        if (pets.length === 1) {
          form.petSelect = pets[0].value || pets[0].id
          if (!form.petName) form.petName = pets[0].name || pets[0].label
        }
      } else {
        ElMessageBox.confirm('该会员暂无宠物档案，是否立即新增？', '提示', { type: 'warning', confirmButtonText: '新增宠物', cancelButtonText: '稍后' })
          .then(() => { petForm.memberId = data.member.id; petForm.name = ''; petForm.breed = ''; petForm.petType = 1; petForm.gender = 0; showPetDialog.value = true })
          .catch(() => {})
      }
    } else if (data?.exists && !data.visible) {
      const m = data.member
      const name = m.nickname || m.realName || ''
      ElMessageBox.confirm(
        '该手机号已被会员「' + name + '」注册（所属其他店铺）。是否将该会员共享到当前店铺？共享后可在本店消费，但余额和积分各店独立核算。',
        '手机号已注册',
        { type: 'warning', confirmButtonText: '共享到当前店铺', cancelButtonText: '取消' }
      ).then(async () => {
        try {
          await shareMemberToStore(m.id)
          ElMessage.success('共享成功，已可在当前店铺使用')
          memberInfo.value = m
          const petRes: any = await getPetList({ memberId: m.id })
          const pets = petRes.data || []
          if (pets.length > 0) {
            petOptions.value = pets
            petSelectMode.value = 'select'
            if (pets.length === 1) {
              form.petSelect = pets[0].value || pets[0].id
              if (!form.petName) form.petName = pets[0].name || pets[0].label
            }
          } else {
            ElMessageBox.confirm('该会员暂无宠物档案，是否立即新增？', '提示', { type: 'warning', confirmButtonText: '新增宠物', cancelButtonText: '稍后' })
              .then(() => { petForm.memberId = m.id; petForm.name = ''; petForm.breed = ''; petForm.petType = 1; petForm.gender = 0; showPetDialog.value = true })
              .catch(() => {})
          }
        } catch (e: any) {
          ElMessage.error(e?.msg || e?.message || '共享失败')
        }
      }).catch(() => {})
    } else {
      ElMessageBox.confirm('未查询到该手机号的会员，是否立即新增？', '提示', { type: 'warning', confirmButtonText: '新增会员', cancelButtonText: '取消' })
        .then(() => { memberForm.phone = phone; memberForm.nickname = ''; memberForm.gender = 0; memberForm.remark = ''; showMemberDialog.value = true })
        .catch(() => {})
    }
  } catch {}
}
function onPetSelect(val: number) {
  const p = petOptions.value.find(x => (x.value || x.id) === val)
  if (p) form.petName = p.name || p.label
}

async function submitMember() {
  if (!memberForm.phone?.trim()) { ElMessage.warning('请输入手机号'); return }
  memberSubmitting.value = true
  try {
    const res: any = await createMember(memberForm)
    const memberId = res.data?.memberId
    ElMessage.success('会员创建成功')
    showMemberDialog.value = false
    memberInfo.value = { id: memberId, phone: memberForm.phone, nickname: memberForm.nickname }
    petForm.memberId = memberId
    petForm.name = ''; petForm.breed = ''; petForm.petType = 1; petForm.gender = 0
    showPetDialog.value = true
  } catch (e: any) {
    ElMessage.error(e?.msg || e?.message || '创建失败')
  } finally { memberSubmitting.value = false }
}

async function submitPet() {
  if (!petForm.name?.trim()) { ElMessage.warning('请输入宠物名'); return }
  petSubmitting.value = true
  try {
    await createPet(petForm)
    ElMessage.success('宠物创建成功')
    showPetDialog.value = false
    if (memberInfo.value?.id) {
      const petRes: any = await getPetList({ memberId: memberInfo.value.id })
      const pets = petRes.data || []
      if (pets.length > 0) {
        petOptions.value = pets
        petSelectMode.value = 'select'
        const lastPet = pets[pets.length - 1]
        form.petSelect = lastPet.value || lastPet.id
        form.petName = lastPet.name || lastPet.label
      }
    } else {
      form.petName = petForm.name
    }
  } catch (e: any) {
    ElMessage.error(e?.msg || e?.message || '创建失败')
  } finally { petSubmitting.value = false }
}

function setDate(type: string) {
  activeDate.value = type
  const d = new Date()
  if (type === 'tomorrow') d.setDate(d.getDate() + 1)
  if (type === 'week') d.setDate(d.getDate() + 3)
  selectedDate.value = d.toISOString().split('T')[0]
  loadData()
}

async function loadData() {
  loading.value = true
  queryParams.date = selectedDate.value
  try {
    const res: any = await getAppointmentPage(queryParams)
    aptList.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { aptList.value = [] } finally { loading.value = false }
}

async function loadStats() {
  try {
    const res: any = await getTodayStats()
    Object.assign(todayStats, res.data || {})
  } catch {}
}

async function handleAdd() {
  dialogTitle.value = '新增预约'; isReadonly.value = false
  memberInfo.value = null; petOptions.value = []; petSelectMode.value = 'manual'; form.petSelect = null
  Object.assign(form, {
    id: null, appointmentNo: '', memberPhone: '', petName: '', petSelect: null,
    serviceItemId: null, serviceItemName: '', serviceType: null,
    employeeId: null, employeeName: '',
    startTime: null, duration: 30, totalAmount: 0, status: 1, remark: ''
  })
  try {
    const res: any = await generateCode('appointment')
    form.appointmentNo = res.data || res
  } catch {}
  showDialog.value = true
}
function handleView(row: any) {
  handleEdit(row, true)
}
function handleEdit(row: any, readonly = false) {
  dialogTitle.value = readonly ? '预约详情' : '编辑预约'; isReadonly.value = readonly
  Object.assign(form, {
    id: row.id,
    appointmentNo: row.appointmentNo || '',
    memberPhone: row.memberPhone || '',
    petName: row.petName || '',
    petSelect: null,
    serviceItemId: row.serviceItemId ?? null,
    serviceItemName: row.serviceItemName || '',
    serviceType: row.serviceType ?? null,
    employeeId: row.employeeId ?? null,
    employeeName: row.employeeName || '',
    startTime: row.startTime || null,
    duration: row.duration ?? 30,
    totalAmount: row.totalAmount ?? row.price ?? 0,
    status: row.status ?? 1,
    remark: row.remark || ''
  })
  showDialog.value = true
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定删除此预约吗？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
  await deleteAppointment(row.id)
  ElMessage.success('删除成功'); loadData()
}

async function handleSubmit() {
  if (!form.memberPhone && !form.petName) {
    ElMessage.warning('请至少填写会员手机号或宠物名')
    return
  }
  submitting.value = true
  try {
    const payload: any = {
      id: form.id,
      appointmentNo: form.appointmentNo,
      memberPhone: form.memberPhone,
      petName: form.petName,
      serviceItemId: form.serviceItemId,
      serviceItemName: form.serviceItemName,
      serviceType: form.serviceType,
      employeeId: form.employeeId,
      employeeName: form.employeeName,
      duration: form.duration,
      startTime: form.startTime,
      totalAmount: form.totalAmount,
      status: form.status,
      remark: form.remark
    }

    if (form.id) {
      await updateAppointment(payload)
    } else {
      await createAppointment(payload)
    }
    ElMessage.success(form.id ? '更新成功' : '创建成功')
    showDialog.value = false; loadData(); loadStats()
  } finally { submitting.value = false }
}

onMounted(() => { loadData(); loadStats(); loadServiceItems(); loadStaff() })
</script>

<style lang="scss" scoped>
.appointment-page {
  .card-header { display: flex; justify-content: space-between; align-items: center; }
  .pagination { margin-top: 16px; justify-content: flex-end; }
  .stats { display: grid; grid-template-columns: 1fr 1fr; gap: 12px;
    .stat-item { text-align: center; padding: 16px 8px; background: #fafafa; border-radius: 8px;
      .stat-value { font-size: 28px; font-weight: bold; &.primary { color: #1890ff; } &.success { color: #52c41a; } &.warning { color: #faad14; } &.danger { color: #f56c6c; } }
      .stat-label { font-size: 12px; color: #999; margin-top: 4px; }
    }
  }
}
</style>
