<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始" end-placeholder="结束" />
            <el-select v-model="queryParams.staffId" placeholder="技师" clearable filterable style="width:140px">
              <el-option v-for="s in staffList" :key="s.id" :label="s.realName" :value="s.id" />
            </el-select>
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:110px">
              <el-option label="未结算" :value="0" /><el-option label="已结算" :value="1" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <div>
            <el-button type="warning" @click="handleCalc">自动计算提成</el-button>
            <el-button type="success" :disabled="selectedIds.length === 0" @click="handleSettle">批量结算</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading" @selection-change="val => selectedIds = val.map((v: any) => v.id)">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column prop="staffName" label="技师" width="110" />
        <el-table-column label="订单金额" width="110"><template #default="{ row }">¥{{ formatMoney(row.orderAmount) }}</template></el-table-column>
        <el-table-column prop="ruleName" label="提成规则" width="140" />
        <el-table-column label="提成金额" width="120"><template #default="{ row }"><span style="color:#f56c6c;font-weight:600">¥{{ formatMoney(row.commissionAmount) }}</span></template></el-table-column>
        <el-table-column prop="createdAt" label="计算时间" width="160" />
        <el-table-column label="状态" width="90"><template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'warning'" size="small">{{ row.status === 1 ? '已结算' : '未结算' }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="success" @click="handleSettleOne(row)">结算</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-card style="margin-top:16px">
      <template #header><strong>提成汇总</strong></template>
      <el-row :gutter="16">
        <el-col v-for="item in summaryList" :key="item.staffId" :span="6">
          <div class="summary-card">
            <div class="staff-name">{{ item.staffName }}</div>
            <div class="total-amount">¥{{ formatMoney(item.totalAmount) }}</div>
            <div class="order-count">{{ item.orderCount || 0 }} 笔订单</div>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRecordPage, calcByTime, settleBatch } from '@/api/biz/commission'
import { getUserList } from '@/api/biz/system'

const loading = ref(false); const total = ref(0); const tableData = ref<any[]>([])
const staffList = ref<any[]>([]); const selectedIds = ref<number[]>([]); const summaryList = ref<any[]>([])
const dateRange = ref<string[]>([])
const queryParams = reactive({ staffId: undefined as number | undefined, status: undefined as number | undefined, pageNum: 1, pageSize: 10 })

async function loadData() {
  loading.value = true
  const params: any = { ...queryParams }
  if (dateRange.value?.length === 2) { params.startTime = dateRange.value[0]; params.endTime = dateRange.value[1] }
  try {
    const res: any = await getRecordPage(params)
    tableData.value = res.data?.list || []; total.value = res.data?.total || 0
    computeSummary()
  } catch { tableData.value = [] } finally { loading.value = false }
}
function computeSummary() {
  const map: Record<number, any> = {}
  tableData.value.forEach((r: any) => {
    if (!map[r.staffId]) map[r.staffId] = { staffId: r.staffId, staffName: r.staffName, totalAmount: 0, orderCount: 0 }
    map[r.staffId].totalAmount += Number(r.commissionAmount || 0)
    map[r.staffId].orderCount += 1
  })
  summaryList.value = Object.values(map).sort((a: any, b: any) => b.totalAmount - a.totalAmount)
}
function handleReset() { Object.assign(queryParams, { staffId: undefined, status: undefined, pageNum: 1 }); dateRange.value = []; loadData() }
async function handleCalc() {
  const params: any = {}
  if (dateRange.value?.length === 2) { params.startTime = dateRange.value[0]; params.endTime = dateRange.value[1] }
  await ElMessageBox.confirm('确认自动计算这段时间的提成？', '提示', { type: 'warning' })
  await calcByTime(params.startTime || '', params.endTime || '')
  ElMessage.success('计算完成'); loadData()
}
async function handleSettle() { await ElMessageBox.confirm('确认批量结算选中记录？'); await settleBatch(selectedIds.value); ElMessage.success('结算成功'); loadData() }
async function handleSettleOne(row: any) { await ElMessageBox.confirm('确认结算？'); await settleBatch([row.id]); ElMessage.success('结算成功'); loadData() }
onMounted(async () => {
  try { const res: any = await getUserList({ pageNum: 1, pageSize: 100 }); staffList.value = res.data?.list || [] } catch {}
  dateRange.value = [new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10), new Date().toISOString().slice(0, 10)]
  loadData()
})
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
.summary-card { text-align: center; padding: 16px; background: #f8f9fa; border-radius: 8px;
  .staff-name { font-weight: 600; color: #333; } .total-amount { font-size: 24px; font-weight: 700; color: #f56c6c; margin: 8px 0; } .order-count { color: #999; font-size: 13px; } }
</style>