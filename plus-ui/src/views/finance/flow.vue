<template>
  <div class="flow-page">
    <el-card>
      <div class="filter-bar">
        <div class="filter-left">
          <el-date-picker v-model="dateRange" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" />
          <el-input v-model="keyword" placeholder="搜索订单号/备注" style="width: 200px" clearable>
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button type="primary" @click="loadData">查询</el-button>
          <el-button @click="reset">重置</el-button>
        </div>
        <div class="filter-right">
          <el-button :icon="Download">导出</el-button>
          <el-button :icon="Printer">打印</el-button>
        </div>
      </div>

      <el-alert :closable="false" style="margin-bottom: 16px">
        <template #title>
          <div class="summary">
            <span>筛选期间：<b>{{ dateRangeLabel }}</b></span>
            <span>总营收：<b style="color: #52c41a">¥{{ summary.revenue.toLocaleString(undefined, { minimumFractionDigits: 2 }) }}</b></span>
            <span>订单数：<b style="color: #1890ff">{{ summary.orders }}</b></span>
          </div>
        </template>
      </el-alert>

      <el-table :data="flowList" stripe v-loading="loading">
        <el-table-column type="index" label="序号" width="70" />
        <el-table-column label="支付时间" width="170">
          <template #default="{ row }">{{ formatTime(row.payTime) }}</template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag type="success" size="small">收入</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="120">
          <template #default="{ row }">{{ row.orderType === 1 ? '商品销售' : row.orderType === 2 ? '服务消费' : row.orderType === 3 ? '寄养服务' : '其他' }}</template>
        </el-table-column>
        <el-table-column prop="orderNo" label="订单号" width="200" />
        <el-table-column label="支付方式" width="110">
          <template #default="{ row }">{{ payTypeText(row.payType) }}</template>
        </el-table-column>
        <el-table-column label="金额" width="130">
          <template #default="{ row }">
            <span style="color: #52c41a; font-weight: 600">+¥{{ formatMoney(row.payAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="userRemark" label="备注" show-overflow-tooltip />
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="pageNum"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="loadData"
        @current-change="loadData"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { Search, Download, Printer } from '@element-plus/icons-vue'
import { getFinanceFlow, getFinanceStatistics } from '@/api/biz/finance'

const dateRange = ref<string[]>([])
const keyword = ref('')
const pageNum = ref(1)
const pageSize = ref(20)
const total = ref(0)
const loading = ref(false)
const flowList = ref<any[]>([])

const summary = reactive({ revenue: 0, orders: 0 })

const dateRangeLabel = computed(() => dateRange.value?.length === 2 ? `${dateRange.value[0]} ~ ${dateRange.value[1]}` : '全部')

function formatTime(t: string) { if (!t) return '-'; return t.replace('T', ' ').substring(0, 19) }
function payTypeText(t: number) { return ({ 1: '微信', 2: '支付宝', 3: '现金', 4: '会员卡', 5: '其他' } as any)[t] || '-' }

async function loadData() {
  loading.value = true
  const p: any = { pageNum: pageNum.value, pageSize: pageSize.value, keyword: keyword.value || undefined }
  if (dateRange.value?.length === 2) { p.startDate = dateRange.value[0]; p.endDate = dateRange.value[1] }
  try {
    const [flowRes, statRes]: any[] = await Promise.all([
      getFinanceFlow(p),
      getFinanceStatistics({ startDate: p.startDate, endDate: p.endDate })
    ])
    flowList.value = flowRes.data?.list || []
    total.value = flowRes.data?.total || 0
    const sd = statRes.data || {}
    summary.revenue = sd.revenue || 0
    summary.orders = sd.orders || 0
  } catch { flowList.value = [] } finally { loading.value = false }
}

function reset() { dateRange.value = []; keyword.value = ''; pageNum.value = 1; loadData() }

onMounted(() => { loadData() })
</script>

<style lang="scss" scoped>
.flow-page {
  .filter-bar {
    display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;
    .filter-left { display: flex; gap: 12px; }
    .filter-right { display: flex; gap: 8px; }
  }
  .summary { display: flex; gap: 32px; span { color: #666; b { margin-left: 4px; font-size: 16px; } } }
  .pagination { margin-top: 16px; justify-content: flex-end; }
}
</style>
