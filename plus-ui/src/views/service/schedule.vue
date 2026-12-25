<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-date-picker v-model="currentDate" type="date" value-format="YYYY-MM-DD" placeholder="选择日期" @change="loadCalendar" />
            <el-button @click="prevWeek">上一周</el-button>
            <el-button @click="nextWeek">下一周</el-button>
            <el-button @click="today">今天</el-button>
            <el-divider direction="vertical" />
            <el-select v-model="staffId" placeholder="技师" clearable filterable style="width:160px">
              <el-option v-for="s in staffList" :key="s.id" :label="s.realName" :value="s.id" />
            </el-select>
            <el-button type="primary" :icon="Plus" @click="handleBatch">批量排班</el-button>
          </div>
        </div>
      </template>

      <el-table :data="calendarData" border style="width:100%">
        <el-table-column prop="timeSlot" label="时间" width="100" fixed />
        <el-table-column v-for="d in weekDays" :key="d.date" :label="d.label + ' ' + d.date.slice(5)" :prop="d.date" min-width="140">
          <template #default="{ row }">
            <div v-for="item in row[d.date]" :key="item.id" class="schedule-item" :class="{ 'off-work': item.shiftType === 3 }">
              <span v-if="item.shiftType !== 3" class="staff-name">{{ item.staffName }}</span>
              <span v-else class="off-text">休息</span>
              <span class="shift">{{ shiftTypeMap[item.shiftType] }}</span>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card>
          <template #header><strong>今日在岗技师</strong></template>
          <div v-if="todayStaff.length === 0" style="color:#999;text-align:center;padding:20px">暂无排班</div>
          <div v-for="s in todayStaff" :key="s.id" class="staff-card">
            <div class="staff-info">
              <div class="staff-name">{{ s.staffName }}</div>
              <div class="staff-shift">{{ shiftTypeMap[s.shiftType] }} {{ s.startTime }}-{{ s.endTime }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><strong>排班记录</strong></template>
          <div v-if="scheduleList.length === 0" style="color:#999;text-align:center;padding:20px">暂无记录</div>
          <el-table :data="scheduleList" size="small" :max-height="300">
            <el-table-column prop="staffName" label="技师" width="90" />
            <el-table-column prop="workDate" label="日期" width="110" />
            <el-table-column label="班次" width="80"><template #default="{ row }">{{ shiftTypeMap[row.shiftType] }}</template></el-table-column>
            <el-table-column prop="startTime" label="开始" width="80" />
            <el-table-column prop="endTime" label="结束" width="80" />
            <el-table-column label="操作" width="60"><template #default="{ row }"><el-button link type="danger" @click="handleDelete(row)">删</el-button></template></el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showBatchDialog" title="批量排班" width="760px">
      <el-form ref="batchFormRef" :model="batchForm" :rules="batchRules" label-width="100px">
        <el-form-item label="技师" prop="staffIds">
          <el-select v-model="batchForm.staffIds" multiple placeholder="选择技师" filterable style="width:100%">
            <el-option v-for="s in staffList" :key="s.id" :label="s.realName" :value="s.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始日期" prop="startDate"><el-date-picker v-model="batchForm.startDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="结束日期" prop="endDate"><el-date-picker v-model="batchForm.endDate" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item>
        <el-form-item label="班次" prop="shiftType"><el-select v-model.number="batchForm.shiftType" style="width:100%">
          <el-option label="早班" :value="1" /><el-option label="中班" :value="2" /><el-option label="晚班" :value="3" /><el-option label="休息" :value="4" />
        </el-select></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBatchDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleBatchSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getScheduleCalendar, getTodayStaff, batchSchedule, deleteSchedule, getSchedulePage, getStaffList } from '@/api/biz/service'

const shiftTypeMap: Record<number, string> = { 1: '早班', 2: '中班', 3: '晚班', 4: '休息' }
const currentDate = ref(new Date().toISOString().slice(0, 10))
const staffId = ref<number | undefined>()
const staffList = ref<any[]>([])
const calendarData = ref<any[]>([])
const todayStaff = ref<any[]>([])
const scheduleList = ref<any[]>([])
const showBatchDialog = ref(false); const submitting = ref(false); const batchFormRef = ref<FormInstance>()

const weekDays = computed(() => {
  const result: any[] = []
  const d = new Date(currentDate.value)
  const day = d.getDay() || 7
  const monday = new Date(d); monday.setDate(d.getDate() - day + 1)
  for (let i = 0; i < 7; i++) {
    const nd = new Date(monday); nd.setDate(monday.getDate() + i)
    result.push({ label: ['一', '二', '三', '四', '五', '六', '日'][i], date: nd.toISOString().slice(0, 10) })
  }
  return result
})

const batchForm = reactive<any>({ staffIds: [], startDate: '', endDate: '', shiftType: 1 })
const batchRules = { staffIds: [{ required: true, message: '请选择技师', trigger: 'change' }], startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }], endDate: [{ required: true, message: '请选择结束日期', trigger: 'change' }], shiftType: [{ required: true, message: '请选择班次', trigger: 'change' }] }

async function loadStaff() { try { const res: any = await getStaffList('staff'); staffList.value = res.data || [] } catch {} }
async function loadCalendar() {
  try {
    const res: any = await getScheduleCalendar(currentDate.value)
    const list = res.data || []
    const slots = ['09:00-12:00', '12:00-15:00', '15:00-18:00', '18:00-21:00']
    calendarData.value = slots.map(slot => {
      const row: any = { timeSlot: slot }
      weekDays.value.forEach(d => { row[d.date] = list.filter((x: any) => x.workDate === d.date && getTimeSlot(x) === slot) })
      return row
    })
  } catch { calendarData.value = [] }
}
function getTimeSlot(x: any) { return (x.startTime || '') + '-' + (x.endTime || '') }
async function loadTodayStaff() { try { const res: any = await getTodayStaff(); todayStaff.value = res.data || [] } catch { todayStaff.value = [] } }
async function loadScheduleList() { try { const res: any = await getSchedulePage({ pageNum: 1, pageSize: 20, workDate: currentDate.value }); scheduleList.value = res.data?.list || [] } catch {} }
async function handleDelete(row: any) { await ElMessageBox.confirm('确定删除？', '提示', { type: 'warning' }); await deleteSchedule(row.id); ElMessage.success('删除成功'); loadCalendar(); loadScheduleList() }
function prevWeek() { const d = new Date(currentDate.value); d.setDate(d.getDate() - 7); currentDate.value = d.toISOString().slice(0, 10); loadCalendar(); loadScheduleList() }
function nextWeek() { const d = new Date(currentDate.value); d.setDate(d.getDate() + 7); currentDate.value = d.toISOString().slice(0, 10); loadCalendar(); loadScheduleList() }
function today() { currentDate.value = new Date().toISOString().slice(0, 10); loadCalendar(); loadScheduleList() }
function handleBatch() { Object.assign(batchForm, { staffIds: [], startDate: currentDate.value, endDate: currentDate.value, shiftType: 1 }); showBatchDialog.value = true }
async function handleBatchSubmit() {
  if (!batchFormRef.value) return
  const valid = await batchFormRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try { await batchSchedule(batchForm); ElMessage.success('批量排班成功'); showBatchDialog.value = false; loadCalendar(); loadTodayStaff(); loadScheduleList() }
  finally { submitting.value = false }
}
onMounted(() => { loadStaff(); loadCalendar(); loadTodayStaff(); loadScheduleList() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; align-items: center; } } }
.schedule-item { padding: 4px 6px; margin-bottom: 4px; background: #ecf5ff; border-radius: 4px; font-size: 12px;
  &.off-work { background: #f5f7fa; color: #999; }
  .staff-name { font-weight: 500; display: block; }
  .shift { color: #409eff; font-size: 11px; }
}
.staff-card { display: flex; justify-content: space-between; align-items: center; padding: 10px; border-bottom: 1px solid #f0f0f0;
  &:last-child { border-bottom: none; }
  .staff-name { font-weight: 500; }
  .staff-shift { color: #666; font-size: 13px; margin-top: 4px; }
}
</style>
