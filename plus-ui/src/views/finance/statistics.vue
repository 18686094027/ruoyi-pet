<template>
  <div class="finance-page">
    <el-row :gutter="16" style="margin-bottom: 16px">
      <el-col :span="8">
        <el-card shadow="hover">
          <div class="kpi primary">
            <div class="kpi-label">总营收</div>
            <div class="kpi-value">¥{{ formatMoney(stats.revenue) }}</div>
            <div class="kpi-sub">最近一个月</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <div class="kpi success">
            <div class="kpi-label">订单数</div>
            <div class="kpi-value">{{ stats.orders || 0 }}</div>
            <div class="kpi-sub">已支付订单</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="hover">
          <div class="kpi warning">
            <div class="kpi-label">客单价</div>
            <div class="kpi-value">¥{{ formatMoney(stats.avgOrderAmount) }}</div>
            <div class="kpi-sub">平均每单金额</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>销售统计</span>
          <div class="filter">
            <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始" end-placeholder="结束" value-format="YYYY-MM-DD" />
            <el-button type="primary" @click="loadStats">查询</el-button>
            <el-button @click="resetRange">重置</el-button>
          </div>
        </div>
      </template>

      <el-divider />

      <el-row :gutter="24" style="margin-top: 24px">
        <el-col :span="12">
          <div class="flow-section">
            <div class="flow-title">财务流水</div>
            <el-table :data="flowList" size="small" stripe v-loading="flowLoading">
              <el-table-column prop="orderNo" label="订单号" width="180" />
              <el-table-column label="支付时间">
                <template #default="{ row }">{{ formatTime(row.payTime) }}</template>
              </el-table-column>
              <el-table-column label="支付方式" width="100">
                <template #default="{ row }">{{ payTypeText(row.payType) }}</template>
              </el-table-column>
              <el-table-column label="金额" width="120">
                <template #default="{ row }"><span class="amount">+¥{{ formatMoney(row.payAmount) }}</span></template>
              </el-table-column>
            </el-table>

            <el-pagination
              class="pagination"
              v-model:current-page="flowParams.pageNum"
              v-model:page-size="flowParams.pageSize"
              :total="flowTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, prev, pager, next"
              @size-change="loadFlow"
              @current-change="loadFlow"
            />
          </div>
        </el-col>
        <el-col :span="12">
          <div class="flow-section">
            <div class="flow-title">快捷筛选</div>
            <div class="quick-filters">
              <el-button-group>
                <el-button :type="quickType === 'day' ? 'primary' : ''" @click="setQuick('day')">今日</el-button>
                <el-button :type="quickType === 'week' ? 'primary' : ''" @click="setQuick('week')">本周</el-button>
                <el-button :type="quickType === 'month' ? 'primary' : ''" @click="setQuick('month')">本月</el-button>
                <el-button :type="quickType === 'quarter' ? 'primary' : ''" @click="setQuick('quarter')">本季度</el-button>
              </el-button-group>
            </div>
            <div class="summary-box">
              <div class="summary-item"><span class="label">时间范围</span><span class="value">{{ quickTypeText(quickType) }}</span></div>
              <div class="summary-item"><span class="label">总营收</span><span class="value amount">¥{{ formatMoney(stats.revenue) }}</span></div>
              <div class="summary-item"><span class="label">订单数</span><span class="value">{{ stats.orders || 0 }}</span></div>
              <div class="summary-item"><span class="label">客单价</span><span class="value">¥{{ formatMoney(stats.avgOrderAmount) }}</span></div>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { getFinanceStatistics, getFinanceFlow } from '@/api/biz/finance'

const stats = reactive<any>({ revenue: 0, orders: 0, avgOrderAmount: 0 })
const dateRange = ref<string[]>([])
const quickType = ref('month')

const flowLoading = ref(false)
const flowList = ref<any[]>([])
const flowTotal = ref(0)
const flowParams = reactive({ startDate: '', endDate: '', pageNum: 1, pageSize: 20 })

function formatTime(t: string) { if (!t) return '-'; return t.replace('T', ' ').substring(0, 16) }
function payTypeText(t: number) {
  const map: Record<number, string> = { 1: '微信', 2: '支付宝', 3: '现金', 4: '会员卡', 5: '其他' }
  return map[t] || '-'
}
function quickTypeText(t: string) { return { day: '今日', week: '本周', month: '本月', quarter: '本季度' }[t] || '' }

async function loadStats() {
  const p: any = {}
  if (dateRange.value?.length === 2) { p.startDate = dateRange.value[0]; p.endDate = dateRange.value[1] }
  try {
    const res: any = await getFinanceStatistics(p)
    Object.assign(stats, res.data || {})
  } catch {}
}

async function loadFlow() {
  flowLoading.value = true
  const p: any = { ...flowParams }
  if (dateRange.value?.length === 2) { p.startDate = dateRange.value[0]; p.endDate = dateRange.value[1] }
  try {
    const res: any = await getFinanceFlow(p)
    flowList.value = res.data?.list || []
    flowTotal.value = res.data?.total || 0
  } catch { flowList.value = [] } finally { flowLoading.value = false }
}

function resetRange() { dateRange.value = []; quickType.value = 'month'; loadStats(); loadFlow() }

function setQuick(type: string) {
  quickType.value = type
  const now = new Date()
  let start = new Date()
  if (type === 'day') start = now
  else if (type === 'week') start.setDate(now.getDate() - 7)
  else if (type === 'month') start.setMonth(now.getMonth() - 1)
  else if (type === 'quarter') start.setMonth(now.getMonth() - 3)
  const fmt = (d: Date) => d.toISOString().split('T')[0]
  dateRange.value = [fmt(start), fmt(now)]
  loadStats(); loadFlow()
}

onMounted(() => { loadStats(); loadFlow() })
</script>

<style lang="scss" scoped>
.finance-page {
  .kpi { padding: 4px; .kpi-label { font-size: 13px; color: #999; } .kpi-value { font-size: 30px; font-weight: bold; margin: 8px 0; } .kpi-sub { font-size: 12px; color: #bbb; }
    &.primary .kpi-value { color: #1890ff; } &.success .kpi-value { color: #52c41a; } &.warning .kpi-value { color: #faad14; }
  }
  .card-header { display: flex; justify-content: space-between; align-items: center; .filter { display: flex; gap: 12px; align-items: center; } }
  .flow-section { .flow-title { font-size: 15px; font-weight: 600; margin-bottom: 12px; } .pagination { margin-top: 12px; justify-content: flex-end; } }
  .amount { color: #f56c6c; font-weight: 600; }
  .quick-filters { margin-bottom: 20px; }
  .summary-box { background: #fafafa; border-radius: 8px; padding: 20px;
    .summary-item { display: flex; justify-content: space-between; padding: 12px 0; border-bottom: 1px dashed #eee;
      .label { color: #999; font-size: 13px; } .value { font-size: 15px; font-weight: 500; }
    }
  }
}
</style>
