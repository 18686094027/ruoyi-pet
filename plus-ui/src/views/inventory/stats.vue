<template>
  <div class="stats-page">
    <el-card class="filter-bar">
      <div class="filter-row">
        <el-radio-group v-model="quickRange" @change="applyQuickRange">
          <el-radio-button label="today">今天</el-radio-button>
          <el-radio-button label="week">本周</el-radio-button>
          <el-radio-button label="month">本月</el-radio-button>
          <el-radio-button label="all">全部</el-radio-button>
        </el-radio-group>
        <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" @change="loadData" />
        <el-select v-model="queryParams.warehouseId" placeholder="仓库" clearable filterable style="width:160px" @change="loadData">
          <el-option v-for="w in warehouseList" :key="w.id" :label="w.warehouseName" :value="w.id" />
        </el-select>
        <el-button type="primary" @click="loadData">查询</el-button>
      </div>
    </el-card>

    <el-row :gutter="16" class="stat-row">
      <el-col :span="6">
        <el-card shadow="hover"><div class="stat-card primary"><div class="stat-num">¥{{ formatMoney(summary.inAmount) }}</div><div class="stat-label">入库总额</div></div></el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover"><div class="stat-card success"><div class="stat-num">¥{{ formatMoney(summary.outAmount) }}</div><div class="stat-label">出库总额</div></div></el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover"><div class="stat-card warning"><div class="stat-num">{{ summary.inCount || 0 }}</div><div class="stat-label">入库单量</div></div></el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover"><div class="stat-card danger"><div class="stat-num">{{ summary.outCount || 0 }}</div><div class="stat-label">出库单量</div></div></el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card>
          <template #header><span class="card-title">最近入库记录</span></template>
          <el-table :data="recentIn" stripe size="small" v-loading="loading">
            <el-table-column prop="orderNo" label="单号" width="180" />
            <el-table-column label="仓库" width="120">
              <template #default="{ row }">{{ warehouseMap[row.warehouseId] || '-' }}</template>
            </el-table-column>
            <el-table-column prop="inType" label="类型" width="80">
              <template #default="{ row }">{{ inTypeMap[row.inType] || '-' }}</template>
            </el-table-column>
            <el-table-column label="金额" width="110">
              <template #default="{ row }">¥{{ formatMoney(row.totalAmount) }}</template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="170" />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span class="card-title">最近出库记录</span></template>
          <el-table :data="recentOut" stripe size="small" v-loading="loading">
            <el-table-column prop="orderNo" label="单号" width="180" />
            <el-table-column label="仓库" width="120">
              <template #default="{ row }">{{ warehouseMap[row.warehouseId] || '-' }}</template>
            </el-table-column>
            <el-table-column prop="outType" label="类型" width="80">
              <template #default="{ row }">{{ outTypeMap[row.outType] || '-' }}</template>
            </el-table-column>
            <el-table-column label="金额" width="110">
              <template #default="{ row }">¥{{ formatMoney(row.totalAmount) }}</template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="170" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { getStockInPage, getStockOutPage, getWarehouseList } from '@/api/biz/inventory'

const inTypeMap: Record<number, string> = { 1: '采购', 2: '调拨', 3: '盘盈', 9: '其他' }
const outTypeMap: Record<number, string> = { 1: '销售', 2: '调拨', 3: '报损', 4: '领用', 9: '其他' }
const warehouseList = ref<any[]>([])
const warehouseMap = computed(() => {
  const m: Record<number, string> = {}
  warehouseList.value.forEach((w: any) => { m[w.id] = w.warehouseName })
  return m
})

const loading = ref(false)
const quickRange = ref('week')
const dateRange = ref<string[]>([])

const queryParams = reactive<any>({ warehouseId: undefined, startDate: '', endDate: '' })
const summary = reactive({ inAmount: 0, outAmount: 0, inCount: 0, outCount: 0 })
const recentIn = ref<any[]>([])
const recentOut = ref<any[]>([])

function getDateStr(d: Date): string {
  return d.toISOString().slice(0, 10)
}

function applyQuickRange() {
  const now = new Date()
  const end = getDateStr(now)
  let start = ''
  if (quickRange.value === 'today') { start = end; dateRange.value = [start, end] }
  else if (quickRange.value === 'week') {
    const d = new Date(now); d.setDate(d.getDate() - 6); start = getDateStr(d); dateRange.value = [start, end]
  } else if (quickRange.value === 'month') {
    const d = new Date(now); d.setDate(1); start = getDateStr(d); dateRange.value = [start, end]
  } else { dateRange.value = [] }
  loadData()
}

async function loadData() {
  loading.value = true
  try {
    if (dateRange.value && dateRange.value.length === 2) {
      queryParams.startDate = dateRange.value[0]; queryParams.endDate = dateRange.value[1]
    } else {
      queryParams.startDate = ''; queryParams.endDate = ''
    }

    const inParams = { pageNum: 1, pageSize: 200, warehouseId: queryParams.warehouseId, startDate: queryParams.startDate, endDate: queryParams.endDate, status: 1 }
    const outParams = { pageNum: 1, pageSize: 200, warehouseId: queryParams.warehouseId, startDate: queryParams.startDate, endDate: queryParams.endDate, status: 1 }

    const [inRes, outRes]: any = await Promise.all([getStockInPage(inParams), getStockOutPage(outParams)])

    const inList = inRes.data?.list || []
    const outList = outRes.data?.list || []

    summary.inAmount = inList.reduce((s: number, r: any) => s + (r.totalAmount || 0), 0)
    summary.outAmount = outList.reduce((s: number, r: any) => s + (r.totalAmount || 0), 0)
    summary.inCount = inRes.data?.total || 0
    summary.outCount = outRes.data?.total || 0

    recentIn.value = inList.slice(0, 10)
    recentOut.value = outList.slice(0, 10)
  } catch {} finally { loading.value = false }
}

async function loadWarehouse() {
  try { const res: any = await getWarehouseList(); warehouseList.value = res.data || [] } catch {}
}

onMounted(() => { loadWarehouse(); applyQuickRange() })
</script>

<style lang="scss" scoped>
.stats-page {
  .filter-bar { margin-bottom: 16px; }
  .filter-row { display: flex; gap: 12px; align-items: center; flex-wrap: wrap; }
  .stat-row { margin-bottom: 16px; }
  .stat-card { text-align: center; padding: 10px 0; .stat-num { font-size: 28px; font-weight: bold; } .stat-label { font-size: 13px; color: #999; margin-top: 4px; } }
  .primary .stat-num { color: #1890ff; }
  .success .stat-num { color: #52c41a; }
  .warning .stat-num { color: #faad14; }
  .danger .stat-num { color: #f56c6c; }
  .card-title { font-weight: 600; }
}
</style>
