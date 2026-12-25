<template>
  <div class="home">
    <section class="hero-panel">
      <div class="hero-copy">
        <h1>欢迎回来，{{ userStore.nickname }}！</h1>
        <p>今天是 {{ today }}，祝你营业顺利 🐾</p>
        <div class="hero-actions">
          <el-button type="primary" @click="$router.push('/biz/cashier')">
            <el-icon><Money /></el-icon>
            开始收银
          </el-button>
          <el-button plain @click="$router.push('/biz/appointment/list')">
            <el-icon><Calendar /></el-icon>
            预约管理
          </el-button>
          <el-button plain @click="$router.push('/customer/member')">
            <el-icon><User /></el-icon>
            会员管理
          </el-button>
        </div>
      </div>
      <div class="hero-stats">
        <div class="stat-card">
          <span>今日营业额</span>
          <strong>¥{{ formatMoney(todayRevenue) }}</strong>
        </div>
        <div class="stat-card">
          <span>今日订单</span>
          <strong>{{ todayOrders }}</strong>
        </div>
        <div class="stat-card">
          <span>今日新增会员</span>
          <strong>{{ todayNewMembers }}</strong>
        </div>
      </div>
    </section>

    <div class="content-grid">
      <section class="section-card">
        <div class="section-head">
          <h2>快捷入口</h2>
        </div>
        <div class="quick-grid">
          <div
            v-for="item in quickEntries"
            :key="item.title"
            class="quick-card"
            @click="$router.push(item.path)"
          >
            <div class="quick-icon" :style="{ background: item.bgColor, color: item.color }">
              <el-icon :size="28"><component :is="item.icon" /></el-icon>
            </div>
            <div class="quick-info">
              <div class="quick-title">{{ item.title }}</div>
              <div class="quick-desc">{{ item.desc }}</div>
            </div>
            <el-icon class="quick-arrow"><ArrowRight /></el-icon>
          </div>
        </div>
      </section>

      <section class="section-card">
        <div class="section-head">
          <h2>系统概览</h2>
        </div>
        <div class="overview-list">
          <div class="overview-item" v-for="item in systemOverview" :key="item.label">
            <div class="overview-icon" :style="{ background: item.bgColor, color: item.color }">
              <el-icon><component :is="item.icon" /></el-icon>
            </div>
            <div class="overview-content">
              <div class="overview-label">{{ item.label }}</div>
              <div class="overview-value">{{ item.value }}</div>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import {
  Money,
  Calendar,
  User,
  Box,
  ShoppingCart,
  Tickets,
  Bell,
  ArrowRight,
  Avatar,
  TrendCharts,
  FirstAidKit,
  HomeFilled,
  MagicStick
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/modules/user'
import { formatMoney } from '@/utils/format'

const userStore = useUserStore()

const today = computed(() => {
  const d = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六']
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 星期${week[d.getDay()]}`
})

const todayRevenue = 0
const todayOrders = 0
const todayNewMembers = 0

const quickEntries = [
  { title: '收银台', desc: '快速开单结账', icon: Money, path: '/biz/cashier', bgColor: '#e6f7ff', color: '#1890ff' },
  { title: '会员管理', desc: '查看和维护会员', icon: Avatar, path: '/customer/member', bgColor: '#f6ffed', color: '#52c41a' },
  { title: '预约管理', desc: '今日预约安排', icon: Calendar, path: '/biz/appointment/list', bgColor: '#fff7e6', color: '#fa8c16' },
  { title: '美容服务', desc: '服务项目与技师', icon: MagicStick, path: '/biz/appointment/service-item', bgColor: '#f9f0ff', color: '#722ed1' },
  { title: '寄养管理', desc: '房间与订单', icon: HomeFilled, path: '/biz/boarding/room', bgColor: '#fff1f0', color: '#f5222d' },
  { title: '商品管理', desc: '实物商品与服务', icon: ShoppingCart, path: '/product/index', bgColor: '#e6fffb', color: '#13c2c2' },
  { title: '库存盘点', desc: '仓库出入库', icon: Box, path: '/inventory/warehouse', bgColor: '#fcffe6', color: '#a0d911' },
  { title: '财务报表', desc: '销售数据统计', icon: TrendCharts, path: '/finance/statistics', bgColor: '#f0f5ff', color: '#2f54eb' }
]

const systemOverview = [
  { label: '会员总数', value: '0', icon: User, bgColor: '#f6ffed', color: '#52c41a' },
  { label: '商品数量', value: '0', icon: ShoppingCart, bgColor: '#e6f7ff', color: '#1890ff' },
  { label: '库存总量', value: '0', icon: Box, bgColor: '#fff7e6', color: '#fa8c16' },
  { label: '优惠券活动', value: '0', icon: Tickets, bgColor: '#f9f0ff', color: '#722ed1' },
  { label: '待办事项', value: '0', icon: Bell, bgColor: '#fff1f0', color: '#f5222d' },
  { label: '健康档案', value: '0', icon: FirstAidKit, bgColor: '#e6fffb', color: '#13c2c2' }
]
</script>

<style lang="scss" scoped>
.home {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-panel,
.section-card {
  border-radius: 16px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  background: var(--el-bg-color, #fff);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}

.hero-panel {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(280px, 0.6fr);
  gap: 24px;
  padding: 32px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 16px;
  border: none;
  box-shadow: 0 4px 20px rgba(102, 126, 234, 0.3);
  color: #fff;
}

.hero-copy {
  display: flex;
  flex-direction: column;
  gap: 12px;

  h1 {
    margin: 0;
    font-size: 28px;
    line-height: 1.3;
  }

  p {
    margin: 0;
    font-size: 15px;
    opacity: 0.9;
  }
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 8px;

  .el-button {
    :deep(.el-icon) {
      margin-right: 6px;
    }
  }
}

.hero-stats {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 12px;
}

.stat-card {
  padding: 16px 20px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(10px);
  display: flex;
  justify-content: space-between;
  align-items: center;

  span {
    font-size: 14px;
    opacity: 0.9;
  }

  strong {
    font-size: 24px;
    font-weight: 700;
  }
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.15fr) minmax(300px, 0.85fr);
  gap: 20px;
}

.section-card {
  padding: 24px;
}

.section-head {
  margin-bottom: 18px;

  h2 {
    margin: 0;
    font-size: 18px;
    color: var(--el-text-color-primary, #303133);
  }
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.quick-card {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px;
  border-radius: 12px;
  border: 1px solid var(--el-border-color-lighter, #ebeef5);
  cursor: pointer;
  transition: all 0.25s ease;

  &:hover {
    border-color: var(--el-color-primary-light-5, #a0cfff);
    box-shadow: 0 4px 12px rgba(64, 158, 255, 0.15);
    transform: translateY(-2px);
  }
}

.quick-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.quick-info {
  flex: 1;
  min-width: 0;
}

.quick-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--el-text-color-primary, #303133);
  margin-bottom: 2px;
}

.quick-desc {
  font-size: 12px;
  color: var(--el-text-color-secondary, #909399);
}

.quick-arrow {
  color: var(--el-text-color-placeholder, #c0c4cc);
  flex-shrink: 0;
}

.overview-list {
  display: grid;
  gap: 14px;
}

.overview-item {
  display: flex;
  align-items: center;
  gap: 14px;
}

.overview-icon {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.overview-content {
  flex: 1;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--el-border-color-lighter, #ebeef5);

  &:last-child {
    border-bottom: none;
    padding-bottom: 0;
  }
}

.overview-label {
  font-size: 14px;
  color: var(--el-text-color-regular, #606266);
}

.overview-value {
  font-size: 18px;
  font-weight: 700;
  color: var(--el-text-color-primary, #303133);
}

@media (max-width: 960px) {
  .hero-panel,
  .content-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .quick-grid {
    grid-template-columns: 1fr;
  }
}
</style>
