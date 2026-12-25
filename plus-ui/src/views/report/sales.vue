<template>
  <div class="page">
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">今日营业额</div><div class="stat-value success">¥{{ formatMoney(overview.todayAmount) }}</div><div class="stat-sub">订单 {{ overview.todayOrderCount || 0 }} 笔</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">本月营业额</div><div class="stat-value primary">¥{{ formatMoney(overview.monthAmount) }}</div><div class="stat-sub">订单 {{ overview.monthOrderCount || 0 }} 笔</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">本月毛利</div><div class="stat-value warning">¥{{ formatMoney(overview.monthProfit) }}</div><div class="stat-sub">毛利率 {{ formatMoney(overview.monthProfitRate, 1) }}%</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">客单价</div><div class="stat-value danger">¥{{ formatMoney(overview.avgOrderAmount) }}</div><div class="stat-sub">同比 {{ overview.compareLastMonth || '0%' }}</div></el-card></el-col>
    </el-row>

    <el-card>
      <template #header>
        <div class="card-header">
          <strong>销售趋势</strong>
          <el-radio-group v-model="trendDays" size="small" @change="loadTrend">
            <el-radio-button :label="7">近7天</el-radio-button>
            <el-radio-button :label="30">近30天</el-radio-button>
            <el-radio-button :label="90">近90天</el-radio-button>
          </el-radio-group>
        </div>
      </template>
      <div ref="trendChartRef" style="height:340px"></div>
    </el-card>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="12">
        <el-card>
          <template #header><strong>支付方式占比</strong></template>
          <div ref="payChartRef" style="height:300px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><strong>热销商品 TOP10</strong></template>
          <el-table :data="productRank" size="small" :max-height="300">
            <el-table-column type="index" label="#" width="40" align="center" />
            <el-table-column prop="productName" label="商品" />
            <el-table-column label="销量" width="100" align="center"><template #default="{ row }">{{ row.soldQuantity || 0 }}</template></el-table-column>
            <el-table-column label="销售额" width="110" align="right"><template #default="{ row }">¥{{ formatMoney(row.totalAmount) }}</template></el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getSalesOverview, getSalesTrend, getPayMethodStats, getProductRank } from '@/api/biz/report'

const overview = ref<any>({})
const trendDays = ref(30)
const productRank = ref<any[]>([])
const trendChartRef = ref<HTMLElement>(); const payChartRef = ref<HTMLElement>()
let trendChart: echarts.ECharts | null = null; let payChart: echarts.ECharts | null = null

async function loadOverview() {
  try { const res: any = await getSalesOverview(); overview.value = res.data || {} } catch {}
}
async function loadTrend() {
  try {
    const res: any = await getSalesTrend({ days: trendDays.value })
    const list = res.data || []
    if (!trendChart && trendChartRef.value) trendChart = echarts.init(trendChartRef.value)
    trendChart?.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'cross' } },
      legend: { data: ['营业额', '订单数'] },
      grid: { left: 50, right: 50, top: 50, bottom: 40 },
      xAxis: { type: 'category', data: list.map((x: any) => x.date) },
      yAxis: [
        { type: 'value', name: '金额', axisLabel: { formatter: '¥{value}' } },
        { type: 'value', name: '订单数' }
      ],
      series: [
        { name: '营业额', type: 'bar', data: list.map((x: any) => Number(x.amount || 0)), itemStyle: { color: '#409eff' } },
        { name: '订单数', type: 'line', yAxisIndex: 1, data: list.map((x: any) => x.orderCount || 0), smooth: true, itemStyle: { color: '#67c23a' } }
      ]
    })
  } catch {}
}
async function loadPayMethod() {
  try {
    const res: any = await getPayMethodStats()
    const list = res.data || []
    if (!payChart && payChartRef.value) payChart = echarts.init(payChartRef.value)
    payChart?.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: ¥{c} ({d}%)' },
      legend: { orient: 'vertical', right: 20, top: 'center' },
      series: [{ type: 'pie', radius: ['40%', '70%'], avoidLabelOverlap: false, itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
        label: { show: true, formatter: '{b}\n¥{c}' }, data: list.map((x: any) => ({ name: x.payMethodName || x.payMethod, value: Number(x.amount || 0) })) }]
    })
  } catch {}
}
async function loadProductRank() {
  try { const res: any = await getProductRank({ topN: 10 }); productRank.value = res.data || [] } catch {}
}

onMounted(async () => {
  await loadOverview()
  nextTick(() => { if (trendChartRef.value) trendChart = echarts.init(trendChartRef.value); if (payChartRef.value) payChart = echarts.init(payChartRef.value) })
  loadTrend(); loadPayMethod(); loadProductRank()
})
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; } }
.stat-card { text-align: center; border-radius: 8px; .stat-label { color: #999; font-size: 13px; } .stat-value { font-size: 28px; font-weight: 700; margin: 8px 0; color: #409eff; &.success { color: #67c23a; } &.warning { color: #e6a23c; } &.danger { color: #f56c6c; } &.primary { color: #409eff; } } .stat-sub { color: #666; font-size: 12px; } }
</style>