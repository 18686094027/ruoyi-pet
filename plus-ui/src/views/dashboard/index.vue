<template>
  <div class="dashboard">
    <el-row :gutter="16" v-if="homeCarousel.length || homeTopBanner.length" style="margin-bottom: 16px">
      <el-col :span="16" v-if="homeCarousel.length">
        <el-carousel height="180px" :interval="4000" indicator-position="outside" arrow="hover">
          <el-carousel-item v-for="item in homeCarousel" :key="item.id">
            <div
              class="ad-slide"
              @click="openAdLink(item.linkUrl)"
              :style="buildAdBg(item.imageUrl)"
            >
              <div class="ad-slide-mask" />
              <div class="ad-slide-title">{{ item.title }}</div>
            </div>
          </el-carousel-item>
        </el-carousel>
      </el-col>
      <el-col :span="8" v-if="homeTopBanner.length">
        <div
          class="top-banner"
          v-for="item in homeTopBanner.slice(0, 1)"
          :key="item.id"
          @click="openAdLink(item.linkUrl)"
          :style="buildAdBg(item.imageUrl)"
        >
          <div class="ad-slide-mask" />
          <div class="top-banner-title">{{ item.title }}</div>
          <div class="top-banner-desc">{{ item.description || '点击查看详情' }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="6" v-for="item in statCards" :key="item.title">
        <div class="stat-card" :style="{ borderLeftColor: item.color }">
          <div class="stat-info">
            <div class="stat-title">{{ item.title }}</div>
            <div class="stat-value" :style="{ color: item.color }">{{ item.value }}</div>
            <div class="stat-sub">
              较昨日 <span :class="item.trend >= 0 ? 'up' : 'down'">
                {{ item.trend >= 0 ? '+' : '' }}{{ item.trend }}%
              </span>
            </div>
          </div>
          <div class="stat-icon" :style="{ backgroundColor: item.color + '20', color: item.color }">
            <el-icon :size="32"><component :is="item.icon" /></el-icon>
          </div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="16">
        <el-card class="chart-card">
          <template #header>
            <div class="card-header">
              <span>近7日销售趋势</span>
              <el-radio-group v-model="chartType" size="small" @change="loadChart">
                <el-radio-button label="sales">销售额</el-radio-button>
                <el-radio-button label="orders">订单数</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div ref="salesChart" style="height: 350px" v-loading="chartLoading"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card class="chart-card">
          <template #header>
            <span>今日概览</span>
          </template>
          <div class="overview-list">
            <div class="overview-item">
              <span class="overview-label">今日营业额</span>
              <span class="overview-value money">¥{{ formatMoney(stats.todayRevenue) }}</span>
            </div>
            <div class="overview-item">
              <span class="overview-label">今日新增会员</span>
              <span class="overview-value">{{ stats.newMembers || 0 }}</span>
            </div>
            <div class="overview-item">
              <span class="overview-label">本月订单数</span>
              <span class="overview-value">{{ stats.monthOrders || 0 }}</span>
            </div>
            <div class="overview-item">
              <span class="overview-label">商品库存总量</span>
              <span class="overview-value">{{ stats.totalStock || 0 }}</span>
            </div>
            <div class="overview-item">
              <span class="overview-label">会员总数</span>
              <span class="overview-value">{{ stats.totalMembers || 0 }}</span>
            </div>
            <div class="overview-item">
              <span class="overview-label">商品数量</span>
              <span class="overview-value">{{ stats.totalProducts || 0 }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>最近订单</span>
              <el-button link type="primary" @click="$router.push('/biz/order')">查看全部</el-button>
            </div>
          </template>
          <el-table :data="recentOrders" stripe style="width: 100%" v-loading="orderLoading">
            <el-table-column prop="orderNo" label="订单号" width="180" />
            <el-table-column prop="amount" label="金额" width="120">
              <template #default="{ row }">
                <span style="color: #f56c6c">¥{{ formatMoney(row.amount) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="orderStatusType(row.status)" size="small">{{ orderStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="时间">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header">
              <span>待办提醒</span>
            </div>
          </template>
          <div class="todo-list">
            <div class="todo-item" v-for="item in todos" :key="item.title">
              <el-icon :color="item.color"><component :is="item.icon" /></el-icon>
              <div class="todo-content">
                <div class="todo-title">{{ item.title }}</div>
                <div class="todo-desc">{{ item.desc }}</div>
              </div>
              <el-tag :type="item.tagType" size="small">{{ item.count }}</el-tag>
            </div>
            <el-empty v-if="!todos.length" description="暂无待办" :image-size="60" />
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, onUnmounted, computed } from 'vue'
import * as echarts from 'echarts'
import {
  Money,
  User,
  Box,
  TrendCharts,
  Bell,
  Calendar,
  Warning,
  RefreshRight
} from '@element-plus/icons-vue'
import { getDashboardStats, getRecentOrders, getSalesTrend, getDashboardTodos } from '@/api/biz/dashboard'
import { getActiveAds } from '@/api/biz/ad'
import { useUserStore } from '@/store/modules/user'
import { formatMoney } from '@/utils/format'

const userStore = useUserStore()
const salesChart = ref<HTMLElement>()
let salesChartInstance: echarts.ECharts | null = null
const chartType = ref('sales')
const chartLoading = ref(false)
const orderLoading = ref(false)

const stats = reactive<any>({})
const salesTrendData = ref<any[]>([])
const recentOrders = ref<any[]>([])
const todos = ref<any[]>([])
const activeAds = ref<Record<string, any[]>>({})

const homeCarousel = computed(() => activeAds.value['home_carousel'] || [])
const homeTopBanner = computed(() => activeAds.value['home_top_banner'] || [])

const statCards = computed(() => [
  { title: '今日营业额', value: `¥${formatMoney(stats.todayRevenue)}`, color: '#1890ff', icon: Money, trend: 0 },
  { title: '新增会员', value: stats.newMembers || 0, color: '#52c41a', icon: User, trend: 0 },
  { title: '商品库存', value: stats.totalStock || 0, color: '#faad14', icon: Box, trend: 0 },
  { title: '本月订单', value: stats.monthOrders || 0, color: '#722ed1', icon: TrendCharts, trend: 0 }
])

function orderStatusText(s: number) {
  const map: Record<number, string> = { 0: '待付款', 1: '进行中', 2: '已完成', 3: '已完成', 4: '已取消' }
  return map[s] ?? '未知'
}

function orderStatusType(s: number): 'primary' | 'success' | 'info' | 'warning' | 'danger' | undefined {
  const map: Record<number, 'primary' | 'success' | 'info' | 'warning' | 'danger'> = {
    0: 'warning',
    1: 'primary',
    2: 'success',
    3: 'success',
    4: 'info'
  }
  return map[s]
}

function formatTime(t: string) {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 19)
}

const MOCK_STATS = {
  todayRevenue: 0,
  newMembers: 0,
  totalStock: 0,
  monthOrders: 0,
  todayOrders: 0,
  totalMembers: 0,
  totalProducts: 0
}

const MOCK_RECENT_ORDERS = [
  { orderNo: '-', amount: 0, status: 2, createTime: '-' }
]

const MOCK_TODOS: any[] = []

async function loadStats() {
  try {
    const res: any = await getDashboardStats()
    Object.assign(stats, res.data || MOCK_STATS)
  } catch {
    Object.assign(stats, MOCK_STATS)
  }
}

async function loadRecentOrders() {
  orderLoading.value = true
  try {
    const res: any = await getRecentOrders()
    recentOrders.value = res.data || MOCK_RECENT_ORDERS
  } catch {
    recentOrders.value = MOCK_RECENT_ORDERS
  } finally {
    orderLoading.value = false
  }
}

async function loadChart() {
  chartLoading.value = true
  try {
    const days = chartType.value === 'sales' ? 7 : 7
    const res: any = await getSalesTrend(days)
    salesTrendData.value = res.data || []
    renderChart()
  } catch {
    salesTrendData.value = []
    if (salesChartInstance) {
      salesChartInstance.clear()
      salesChartInstance.setOption({
        title: { text: '暂无数据', left: 'center', top: 'center', textStyle: { color: '#c0c4cc', fontSize: 14 } }
      })
    }
  } finally {
    chartLoading.value = false
  }
}

function renderChart() {
  if (!salesChart.value) return
  if (!salesChartInstance) {
    salesChartInstance = echarts.init(salesChart.value)
  }
  const dates = salesTrendData.value.map((d: any) => d.date?.substring(5))
  const values = salesTrendData.value.map((d: any) =>
    chartType.value === 'sales' ? Number(d.revenue || 0) : Number(d.orders || 0)
  )
  const unit = chartType.value === 'sales' ? '¥' : ''

  const option: echarts.EChartsOption = {
    tooltip: { trigger: 'axis', formatter: (p: any) => `${p[0].axisValue}<br/>${chartType.value === 'sales' ? '销售额' : '订单数'}: ${unit}${p[0].value}` },
    grid: { left: 50, right: 20, top: 30, bottom: 30 },
    xAxis: {
      type: 'category',
      data: dates,
      axisLine: { lineStyle: { color: '#ddd' } }
    },
    yAxis: {
      type: 'value',
      axisLine: { show: false },
      splitLine: { lineStyle: { color: '#f0f0f0' } }
    },
    series: [{
      type: 'bar',
      data: values,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#1890ff' },
          { offset: 1, color: '#69c0ff' }
        ]),
        borderRadius: [4, 4, 0, 0]
      },
      barWidth: '50%'
    }]
  }
  salesChartInstance.setOption(option)
}

async function loadTodos() {
  try {
    const res: any = await getDashboardTodos()
    const apiTodos = res.data || MOCK_TODOS
    todos.value = apiTodos.map((t: any, i: number) => ({
      ...t,
      color: ['#f56c6c', '#faad14', '#1890ff', '#52c41a'][i % 4],
      icon: [RefreshRight, Warning, Calendar, Bell][i % 4],
      tagType: ['danger', 'warning', 'primary', 'success'][i % 4]
    }))
  } catch {
    todos.value = MOCK_TODOS
  }
}

function handleResize() {
  salesChartInstance?.resize()
}

async function loadAds() {
  try {
    const res: any = await getActiveAds()
    activeAds.value = res.data || {}
  } catch {
    activeAds.value = {}
  }
}

function buildAdBg(imageUrl?: string): Record<string, string> {
  if (imageUrl) {
    return { backgroundImage: `url(${imageUrl})` }
  }
  return {}
}

function openAdLink(url?: string) {
  if (!url) return
  const target = /^https?:\/\//i.test(url) ? url : `https://${url}`
  window.open(target, '_blank', 'noopener,noreferrer')
}

onMounted(async () => {
  await Promise.all([loadStats(), loadRecentOrders(), loadChart(), loadTodos(), loadAds()])
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  salesChartInstance?.dispose()
})
</script>

<style lang="scss" scoped>
.dashboard {
  .ad-slide {
    width: 100%; height: 100%;
    background-size: cover; background-position: center;
    position: relative; cursor: pointer;
    border-radius: 8px; overflow: hidden;
    background-color: #1890ff;

    .ad-slide-mask {
      position: absolute; inset: 0;
      background: linear-gradient(to top, rgba(0,0,0,0.55), rgba(0,0,0,0.05));
    }
    .ad-slide-title {
      position: absolute; bottom: 18px; left: 22px;
      color: #fff; font-size: 20px; font-weight: 600;
      text-shadow: 0 2px 4px rgba(0,0,0,0.3);
      max-width: 80%;
    }
  }

  .top-banner {
    height: 180px; border-radius: 8px;
    background: linear-gradient(135deg, #ff9a9e 0%, #fad0c4 100%);
    background-size: cover; background-position: center;
    padding: 24px; display: flex; flex-direction: column; justify-content: center;
    cursor: pointer; color: #fff;
    transition: transform 0.2s;
    position: relative; overflow: hidden;
    &:hover { transform: translateY(-2px); }

    .top-banner-title { font-size: 22px; font-weight: 600; margin-bottom: 8px; text-shadow: 0 1px 3px rgba(0,0,0,0.2); z-index: 2 }
    .top-banner-desc { font-size: 14px; opacity: 0.9; z-index: 2 }
  }

  .stat-card {
    background: #fff;
    border-radius: 8px;
    padding: 20px;
    display: flex;
    justify-content: space-between;
    align-items: center;
    border-left: 4px solid;
    transition: transform 0.2s, box-shadow 0.2s;

    &:hover {
      transform: translateY(-2px);
      box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
    }

    .stat-info {
      .stat-title { color: #999; font-size: 14px; margin-bottom: 8px; }
      .stat-value { font-size: 28px; font-weight: bold; margin-bottom: 4px; }
      .stat-sub { font-size: 12px; color: #bbb;
        .up { color: #52c41a; } .down { color: #f56c6c; }
      }
    }

    .stat-icon {
      width: 56px; height: 56px; border-radius: 12px;
      display: flex; align-items: center; justify-content: center;
    }
  }

  .chart-card {
    :deep(.el-card__header) { padding: 12px 20px; }
    .card-header { display: flex; justify-content: space-between; align-items: center; }
  }

  .overview-list {
    .overview-item {
      display: flex; justify-content: space-between; align-items: center;
      padding: 14px 0; border-bottom: 1px solid #f5f5f5;
      &:last-child { border-bottom: none; }
      .overview-label { color: #999; font-size: 14px; }
      .overview-value { font-size: 18px; font-weight: 600; color: #333;
        &.money { color: #f56c6c; }
      }
    }
  }

  .todo-list {
    min-height: 100px;
    .todo-item {
      display: flex; align-items: center; padding: 12px 0;
      border-bottom: 1px solid #f0f0f0;
      &:last-child { border-bottom: none; }
      .todo-content {
        flex: 1; margin-left: 12px;
        .todo-title { font-size: 14px; color: #333; font-weight: 500; }
        .todo-desc { font-size: 12px; color: #999; margin-top: 2px; }
      }
    }
  }
}
</style>
