<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <strong>员工业绩排行</strong>
          <div>
            <el-radio-group v-model="rankType" size="small">
              <el-radio-button :label="1">按销售额</el-radio-button>
              <el-radio-button :label="2">按订单数</el-radio-button>
              <el-radio-button :label="3">按提成</el-radio-button>
            </el-radio-group>
            <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始" end-placeholder="结束" size="small" style="margin-left:8px" @change="loadRank" />
          </div>
        </div>
      </template>
      <div ref="rankChartRef" style="height:360px"></div>
    </el-card>

    <el-row :gutter="16" style="margin-top:16px">
      <el-col :span="16">
        <el-card>
          <template #header><strong>业绩明细</strong></template>
          <el-table :data="staffRank" stripe>
            <el-table-column type="index" label="排名" width="60" align="center">
              <template #default="{ $index }">
                <span v-if="$index === 0" style="color:#f56c6c;font-size:18px">🥇</span>
                <span v-else-if="$index === 1" style="color:#e6a23c;font-size:18px">🥈</span>
                <span v-else-if="$index === 2" style="color:#c0c4cc;font-size:18px">🥉</span>
                <span v-else>{{ $index + 1 }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="staffName" label="员工" width="120" />
            <el-table-column prop="position" label="岗位" width="110" />
            <el-table-column label="订单数" width="100" align="center"><template #default="{ row }">{{ row.orderCount || 0 }}</template></el-table-column>
            <el-table-column label="销售额" width="130" align="right"><template #default="{ row }">¥{{ formatMoney(row.salesAmount) }}</template></el-table-column>
            <el-table-column label="提成" width="130" align="right"><template #default="{ row }"><span style="color:#f56c6c;font-weight:600">¥{{ formatMoney(row.commission) }}</span></template></el-table-column>
            <el-table-column label="客单价" width="110" align="right"><template #default="{ row }">¥{{ formatMoney(row.avgAmount) }}</template></el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header><strong>冠军风采</strong></template>
          <div v-if="topStaff" class="champion">
            <div class="crown">👑</div>
            <div class="staff-avatar">{{ topStaff.staffName?.charAt(0) }}</div>
            <div class="staff-name">{{ topStaff.staffName }}</div>
            <div class="staff-position">{{ topStaff.position }}</div>
            <div class="staff-sales">¥{{ formatMoney(topStaff.salesAmount) }}</div>
            <div class="staff-label">本期销售额冠军</div>
          </div>
          <div v-else style="color:#999;text-align:center;padding:40px">暂无数据</div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getStaffRank } from '@/api/biz/report'

const rankType = ref(1)
const dateRange = ref<string[]>([])
const staffRank = ref<any[]>([])
const rankChartRef = ref<HTMLElement>()
let rankChart: echarts.ECharts | null = null

const topStaff = computed(() => staffRank.value[0])

async function loadRank() {
  try {
    const rankTypeMap: Record<number, string> = { 1: 'sales', 2: 'count', 3: 'commission' }
    const params: any = { rankType: rankTypeMap[rankType.value] || 'sales' }
    if (dateRange.value?.length === 2) { params.startDate = dateRange.value[0]; params.endDate = dateRange.value[1] }
    const res: any = await getStaffRank(params)
    staffRank.value = res.data || []
    if (!rankChart && rankChartRef.value) rankChart = echarts.init(rankChartRef.value)
    const metricKey = rankType.value === 1 ? 'salesAmount' : rankType.value === 2 ? 'orderCount' : 'commission'
    const unit = rankType.value === 2 ? '笔' : '¥'
    const color = rankType.value === 3 ? '#f56c6c' : rankType.value === 2 ? '#67c23a' : '#409eff'
    rankChart?.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 80, right: 60, top: 30, bottom: 30 },
      xAxis: { type: 'value' },
      yAxis: { type: 'category', data: staffRank.value.map((x: any) => x.staffName).reverse() },
      series: [{ type: 'bar', data: staffRank.value.map((x: any) => Number(x[metricKey] || 0)).reverse(), itemStyle: { color }, label: { show: true, position: 'right', formatter: (p: any) => unit + (rankType.value === 2 ? p.value : formatMoney(p.value)) } }]
    })
  } catch { staffRank.value = [] }
}

onMounted(async () => {
  nextTick(() => { if (rankChartRef.value) rankChart = echarts.init(rankChartRef.value) })
  dateRange.value = [new Date(new Date().getFullYear(), new Date().getMonth(), 1).toISOString().slice(0, 10), new Date().toISOString().slice(0, 10)]
  loadRank()
})
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; } }
.champion { text-align: center; padding: 20px 0;
  .crown { font-size: 40px; } .staff-avatar { width: 80px; height: 80px; line-height: 80px; border-radius: 50%; background: linear-gradient(135deg, #f56c6c, #e6a23c); color: #fff; font-size: 32px; font-weight: 600; margin: 12px auto 8px; }
  .staff-name { font-size: 20px; font-weight: 600; color: #333; } .staff-position { color: #999; font-size: 13px; margin: 4px 0 12px; }
  .staff-sales { font-size: 28px; font-weight: 700; color: #f56c6c; } .staff-label { color: #e6a23c; font-size: 13px; margin-top: 4px; }
}
</style>
