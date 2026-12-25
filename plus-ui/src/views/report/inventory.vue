<template>
  <div class="page">
    <el-row :gutter="16" style="margin-bottom:16px">
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">库存总商品数</div><div class="stat-value primary">{{ overview.totalSku || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">库存总数量</div><div class="stat-value success">{{ overview.totalQty || 0 }}</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card"><div class="stat-label">库存总金额</div><div class="stat-value warning">¥{{ formatMoney(overview.totalAmount) }}</div></el-card></el-col>
      <el-col :span="6"><el-card shadow="hover" class="stat-card danger"><div class="stat-label">低库存预警</div><div class="stat-value">{{ lowStock.length }}</div></el-card></el-col>
    </el-row>

    <el-card>
      <template #header><strong>库存分布（按分类）</strong></template>
      <div ref="categoryChartRef" style="height:320px"></div>
    </el-card>

    <el-card style="margin-top:16px">
      <template #header>
        <div class="card-header"><strong>低库存预警商品</strong>
          <el-tag type="danger" effect="dark">{{ lowStock.length }} 项预警</el-tag>
        </div>
      </template>
      <el-table :data="lowStock" stripe>
        <el-table-column prop="productName" label="商品" min-width="160" />
        <el-table-column prop="skuName" label="规格" width="120" />
        <el-table-column prop="warehouseName" label="仓库" width="130" />
        <el-table-column label="当前库存" width="120" align="center">
          <template #default="{ row }">
            <el-progress type="dashboard" :percentage="Math.min(100, Math.round((row.quantity / (row.warnQty || 10)) * 100))" :color="row.quantity === 0 ? '#f56c6c' : '#e6a23c'" :width="60" :stroke-width="8">
              <template #default>{{ row.quantity }}</template>
            </el-progress>
          </template>
        </el-table-column>
        <el-table-column prop="warnQty" label="预警值" width="100" align="center" />
        <el-table-column prop="productCode" label="编码" width="120" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getInventoryOverview, getLowStockWarning } from '@/api/biz/report'

const overview = ref<any>({})
const lowStock = ref<any[]>([])
const categoryChartRef = ref<HTMLElement>()
let categoryChart: echarts.ECharts | null = null

async function loadOverview() {
  try {
    const res: any = await getInventoryOverview()
    overview.value = res.data || {}
    const categoryStats = res.data?.categoryStats || []
    if (!categoryChart && categoryChartRef.value) categoryChart = echarts.init(categoryChartRef.value)
    categoryChart?.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
      legend: { orient: 'vertical', right: 20, top: 'center' },
      series: [{ type: 'pie', radius: ['35%', '65%'], label: { formatter: '{b}\n{c}件' },
        data: categoryStats.map((x: any) => ({ name: x.categoryName, value: x.quantity })) }]
    })
  } catch {}
}
async function loadLowStock() {
  try { const res: any = await getLowStockWarning(); lowStock.value = res.data || [] } catch {}
}

onMounted(async () => {
  nextTick(() => { if (categoryChartRef.value) categoryChart = echarts.init(categoryChartRef.value) })
  loadOverview(); loadLowStock()
})
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; } }
.stat-card { text-align: center; border-radius: 8px; .stat-label { color: #999; font-size: 13px; } .stat-value { font-size: 28px; font-weight: 700; margin: 8px 0; color: #409eff; &.success { color: #67c23a; } &.warning { color: #e6a23c; } &.danger { color: #f56c6c; } } }
</style>