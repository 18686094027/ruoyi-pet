<template>
  <div class="page">
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">会员总数</div><div class="stat-value primary">{{ overview.totalMembers || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">本月新增</div><div class="stat-value success">{{ overview.newMembers || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">会员储值余额</div><div class="stat-value warning">¥{{ formatMoney(overview.balanceAmount) }}</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">平均消费次数</div><div class="stat-value danger">{{ formatMoney(overview.avgOrderCount, 1) }}</div></el-card></el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="14">
        <el-card>
          <template #header><strong>RFM 会员分层</strong></template>
          <div ref="rfmChartRef" style="height:340px"></div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card>
          <template #header><strong>会员等级分布</strong></template>
          <div ref="levelChartRef" style="height:340px"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top:16px">
      <template #header>
        <div class="card-header"><strong>充值统计</strong>
          <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始" end-placeholder="结束" size="small" @change="loadRecharge" />
        </div>
      </template>
      <div ref="rechargeChartRef" style="height:280px"></div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getMemberOverview, getRfmStats, getRechargeStats } from '@/api/biz/report'

const overview = ref<any>({})
const dateRange = ref<string[]>([])
const rfmChartRef = ref<HTMLElement>(); const levelChartRef = ref<HTMLElement>(); const rechargeChartRef = ref<HTMLElement>()
let rfmChart: echarts.ECharts | null = null; let levelChart: echarts.ECharts | null = null; let rechargeChart: echarts.ECharts | null = null

const rfmColors = ['#f56c6c', '#e6a23c', '#67c23a', '#409eff', '#909399']
async function loadOverview() { try { const res: any = await getMemberOverview(); overview.value = res.data || {} } catch {} }
async function loadRfm() {
  try {
    const res: any = await getRfmStats()
    const list = res.data || []
    if (!rfmChart && rfmChartRef.value) rfmChart = echarts.init(rfmChartRef.value)
    rfmChart?.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
      legend: { bottom: 0 },
      series: [{ type: 'pie', radius: ['35%', '65%'], roseType: 'area',
        data: list.map((x: any, i: number) => ({ name: x.label || x.segmentName, value: x.count, itemStyle: { color: rfmColors[i % rfmColors.length] } })) }]
    })
    if (!levelChart && levelChartRef.value) levelChart = echarts.init(levelChartRef.value)
    const levels = list.map((x: any) => ({ name: x.label, value: x.amount || 0 }))
    levelChart?.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 80, right: 30, top: 20, bottom: 30 },
      xAxis: { type: 'value', axisLabel: { formatter: '¥{value}' } },
      yAxis: { type: 'category', data: list.map((x: any) => x.label).reverse() },
      series: [{ type: 'bar', data: list.map((x: any) => x.amount).reverse(), itemStyle: { color: '#409eff' }, label: { show: true, position: 'right', formatter: (p: any) => '¥' + formatMoney(p.value, 0) } }]
    })
  } catch {}
}
async function loadRecharge() {
  try {
    const params: any = {}
    if (dateRange.value?.length === 2) { params.startTime = dateRange.value[0]; params.endTime = dateRange.value[1] }
    const res: any = await getRechargeStats(params)
    const list = res.data || []
    if (!rechargeChart && rechargeChartRef.value) rechargeChart = echarts.init(rechargeChartRef.value)
    rechargeChart?.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['充值金额', '充值次数'] },
      grid: { left: 60, right: 60, top: 40, bottom: 30 },
      xAxis: { type: 'category', data: list.map((x: any) => x.date) },
      yAxis: [
        { type: 'value', name: '金额', axisLabel: { formatter: '¥{value}' } },
        { type: 'value', name: '次数' }
      ],
      series: [
        { name: '充值金额', type: 'bar', data: list.map((x: any) => Number(x.amount || 0)), itemStyle: { color: '#e6a23c' } },
        { name: '充值次数', type: 'line', yAxisIndex: 1, data: list.map((x: any) => x.count || 0), smooth: true, itemStyle: { color: '#67c23a' } }
      ]
    })
  } catch {}
}

onMounted(async () => {
  nextTick(() => {
    if (rfmChartRef.value) rfmChart = echarts.init(rfmChartRef.value)
    if (levelChartRef.value) levelChart = echarts.init(levelChartRef.value)
    if (rechargeChartRef.value) rechargeChart = echarts.init(rechargeChartRef.value)
  })
  dateRange.value = [new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10), new Date().toISOString().slice(0, 10)]
  loadOverview(); loadRfm(); loadRecharge()
})
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; } }
.stat-card { text-align: center; border-radius: 8px; .stat-label { color: #999; font-size: 13px; } .stat-value { font-size: 28px; font-weight: 700; margin: 8px 0; color: #409eff; &.success { color: #67c23a; } &.warning { color: #e6a23c; } &.danger { color: #f56c6c; } } }
</style>
