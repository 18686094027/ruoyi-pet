<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="订单号/会员/宠物" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.orderStatus" placeholder="状态" clearable style="width:120px">
              <el-option label="待入住" :value="0" /><el-option label="已入住" :value="1" />
              <el-option label="已离店" :value="2" /><el-option label="已取消" :value="3" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增寄养</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe row-key="id" v-loading="loading" @expand-change="onExpandChange">
        <el-table-column type="expand" width="36">
          <template #default="{ row }">
            <div class="track-wrap" v-loading="!!row.trackLoading">
              <div class="track-head">
                <span class="track-title">寄养轨迹</span>
                <el-button link type="primary" size="small" :icon="Refresh" @click="loadTrack(row, true)">刷新</el-button>
              </div>
              <el-table v-if="row.trackList && row.trackList.length" :data="row.trackList" size="small" border>
                <el-table-column label="环节" width="90">
                  <template #default="{ row: t }">
                    <el-tag :type="trackTag(t.trackType)" size="small">{{ t.trackTypeName || trackText(t.trackType) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="时间" width="180">
                  <template #default="{ row: t }">{{ t.trackTime || '-' }}</template>
                </el-table-column>
                <el-table-column label="操作人" width="120">
                  <template #default="{ row: t }">{{ t.operatorName || '-' }}</template>
                </el-table-column>
                <el-table-column label="备注" min-width="160">
                  <template #default="{ row: t }">{{ t.remark || '-' }}</template>
                </el-table-column>
              </el-table>
              <el-empty v-else description="暂无轨迹数据" :image-size="50" />
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column prop="memberName" label="会员" width="110" />
        <el-table-column prop="petName" label="宠物" width="110" />
        <el-table-column label="房间" width="120">
          <template #default="{ row }">{{ row.roomName || ('#' + row.roomId) }}</template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="160" />
        <el-table-column prop="endTime" label="结束时间" width="160" />
        <el-table-column label="登记时间" width="160">
          <template #default="{ row }">{{ row.registerTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="入住时间" width="160">
          <template #default="{ row }">{{ row.checkInTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="离店时间" width="160">
          <template #default="{ row }">{{ row.checkOutTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="计费" width="100">
          <template #default="{ row }">{{ row.boardType === 1 ? '按天' : '按小时' }}</template>
        </el-table-column>
        <el-table-column label="费用" width="100">
          <template #default="{ row }">¥{{ formatMoney(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column label="押金" width="100">
          <template #default="{ row }">¥{{ formatMoney(row.depositAmount) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><el-tag :type="statusTag(row.orderStatus)" size="small">{{ statusText(row.orderStatus) }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.orderStatus === 0" link type="success" @click="handleCheckIn(row)">入住</el-button>
            <el-button v-if="row.orderStatus === 1" link type="warning" @click="handleCheckOut(row)">离店</el-button>
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="640px" :close-on-click-modal="false" :close-on-press-escape="false">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="会员" prop="memberId">
              <el-select v-model="form.memberId" placeholder="选择会员" filterable style="width:100%">
                <el-option v-for="m in memberList" :key="m.value" :label="m.label" :value="m.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="宠物" prop="petId">
              <el-select v-model="form.petId" placeholder="选择宠物" filterable style="width:100%">
                <el-option v-for="p in petList" :key="p.value" :label="p.label" :value="p.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="寄养房间" prop="roomId">
              <el-select v-model="form.roomId" placeholder="选择房间" filterable style="width:100%" @change="onRoomChange">
                <el-option v-for="r in roomList" :key="r.id" :label="r.roomName + ' (' + r.roomNo + ')'" :value="r.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计费方式" prop="boardType">
              <el-select v-model.number="form.boardType" style="width:100%" @change="onFeeChange">
                <el-option label="按天计费" :value="1" /><el-option label="按小时计费" :value="2" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="开始时间" prop="startTime"><el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" @change="onDateChange" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="结束时间" prop="endTime"><el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" @change="onDateChange" /></el-form-item></el-col>
        </el-row>
        <el-alert v-if="calcDays !== null || calcResult !== null" :title="`共寄养 ${calcDays ?? '-'} 天${calcResult ? `，预计费用: ¥${calcResult}` : ''}`" type="info" show-icon :closable="false" style="margin-bottom:12px" />
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="总费用"><el-input-number v-model="form.totalAmount" :precision="2" :min="0" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="押金"><el-input-number v-model="form.depositAmount" :precision="2" :min="0" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="已收金额"><el-input-number v-model="form.paidAmount" :precision="2" :min="0" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="特殊要求"><el-input v-model="form.specialCare" type="textarea" :rows="2" placeholder="饮食、药物、注意事项等" /></el-form-item>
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
import { Search, Plus, Refresh } from '@element-plus/icons-vue'
import { getBoardingOrderPage, createBoardingOrder, updateBoardingOrder, deleteBoardingOrder, checkIn, checkOut, calcFee, getRoomList, getBoardingTrack } from '@/api/biz/boarding'
import { getMemberList } from '@/api/biz/member'
import { getPetList } from '@/api/biz/pet'
import { formatMoney } from '@/utils/format'

function statusText(s: number) { return ['待入住', '已入住', '已离店', '已取消'][s] || '未知' }
function statusTag(s: number) { return ['warning', 'success', 'info', 'danger'][s] || '' }

const TRACK_TEXT: Record<number, string> = { 1: '登记', 2: '入住', 3: '离店' }
const TRACK_TAG: Record<number, string> = { 1: 'info', 2: 'success', 3: 'warning' }
function trackText(t: number) { return TRACK_TEXT[t] || '未知' }
function trackTag(t: number) { return TRACK_TAG[t] || 'info' }

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const roomList = ref<any[]>([]); const memberList = ref<any[]>([]); const petList = ref<any[]>([])
const calcResult = ref<string | null>(null)
const calcDays = ref<number | null>(null)

const queryParams = reactive({ keyword: '', orderStatus: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, memberId: null, petId: null, roomId: null, startTime: '', endTime: '', boardType: 1, totalAmount: 0, depositAmount: 0, paidAmount: 0, orderStatus: 0, specialCare: '', remark: '' })
const rules = { memberId: [{ required: true, message: '请选择会员', trigger: 'change' }], petId: [{ required: true, message: '请选择宠物', trigger: 'change' }], roomId: [{ required: true, message: '请选择房间', trigger: 'change' }], startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }], endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getBoardingOrderPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', orderStatus: undefined, pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增寄养订单'; Object.assign(form, { id: null, memberId: null, petId: null, roomId: null, startTime: '', endTime: '', boardType: 1, totalAmount: 0, depositAmount: 0, paidAmount: 0, orderStatus: 0, specialCare: '', remark: '' }); calcResult.value = null; calcDays.value = null; showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑寄养订单'; Object.assign(form, row); onDateChange(); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm('确定删除该订单？', '提示', { type: 'warning' }); await deleteBoardingOrder(row.id); ElMessage.success('删除成功'); loadData() }
async function handleCheckIn(row: any) { await ElMessageBox.confirm('确认办理入住？', '提示'); await checkIn(row.id); ElMessage.success('入住成功'); loadData() }
async function handleCheckOut(row: any) { await ElMessageBox.confirm('确认办理离店？', '提示'); await checkOut(row.id); ElMessage.success('离店成功'); loadData() }

async function loadTrack(row: any, force = false) {
  if (!force && row.trackLoaded) return
  row.trackLoading = true
  try {
    const res: any = await getBoardingTrack(row.id)
    row.trackList = res.data || []
    row.trackLoaded = true
  } catch { row.trackList = [] } finally { row.trackLoading = false }
}
function onExpandChange(row: any, expanded: any) {
  const isExpanded = Array.isArray(expanded) ? expanded.includes(row) : !!expanded
  if (isExpanded) loadTrack(row, true)
}

let currentRoom: any = null
function onRoomChange(val: number) { currentRoom = roomList.value.find((r: any) => r.id === val); onDateChange() }
function onFeeChange() { onDateChange() }
function updateCalcDays() {
  if (!form.startTime || !form.endTime) { calcDays.value = null; return }
  const start = new Date(form.startTime.replace(' ', 'T'))
  const end = new Date(form.endTime.replace(' ', 'T'))
  if (isNaN(start.getTime()) || isNaN(end.getTime()) || end.getTime() <= start.getTime()) { calcDays.value = null; return }
  const ms = end.getTime() - start.getTime()
  calcDays.value = Math.ceil(ms / (24 * 60 * 60 * 1000))
}
function onDateChange() { updateCalcDays(); updateCalcFee() }
async function updateCalcFee() {
  if (!form.roomId || !form.startTime || !form.endTime) { calcResult.value = null; return }
  try {
    const res: any = await calcFee(form.roomId, form.startTime, form.endTime, form.boardType)
    const fee = Number(res.data || 0)
    calcResult.value = formatMoney(fee)
    if (!form.id && (!form.totalAmount || form.totalAmount === 0)) {
      form.totalAmount = fee
    }
  } catch { calcResult.value = null }
}

async function loadOptions() {
  try { const res: any = await getRoomList(); roomList.value = res.data || [] } catch {}
  try { const res: any = await getMemberList(); memberList.value = res.data || [] } catch {}
  try { const res: any = await getPetList(); petList.value = res.data || [] } catch {}
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateBoardingOrder(form); else await createBoardingOrder(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => { loadOptions(); loadData() })
</script>

<style lang="scss" scoped>
.page {
  .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } }
  .pagination { margin-top: 16px; justify-content: flex-end; display: flex; }
}
.track-wrap {
  padding: 8px 16px 12px;
  background: var(--el-fill-color-lighter);
  .track-head { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
  .track-title { font-size: 13px; font-weight: 600; color: var(--el-text-color-primary); }
}
</style>
