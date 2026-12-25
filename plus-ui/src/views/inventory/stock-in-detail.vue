<template>
  <div class="detail-page">
    <el-page-header @back="$router.back()">
      <template #content>
        <span class="page-title">入库单详情</span>
        <el-tag v-if="detail" class="status-tag" :type="statusTag(detail.status)" effect="light">
          {{ statusText(detail.status) }}
        </el-tag>
      </template>
    </el-page-header>

    <div v-loading="loading" style="margin-top:16px">
      <el-row :gutter="16" v-if="detail">
        <el-col :span="16">
          <el-card shadow="never">
            <template #header>
              <div class="card-title">
                <span class="title">基本信息</span>
                <span class="sub">{{ detail.orderNo }}</span>
              </div>
            </template>
            <el-descriptions :column="2" border>
              <el-descriptions-item label="入库类型">
                <el-tag size="small">{{ inTypeMap[detail.inType] || '其他' }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="状态">
                <el-tag size="small" :type="statusTag(detail.status)">{{ statusText(detail.status) }}</el-tag>
              </el-descriptions-item>
              <el-descriptions-item label="入库仓库">{{ warehouseMap[detail.warehouseId] || ('#' + detail.warehouseId) }}</el-descriptions-item>
              <el-descriptions-item label="供应商">{{ supplierMap[detail.supplierId] || '-' }}</el-descriptions-item>
              <el-descriptions-item label="入库商品">{{ detail.productName || '-' }}<span v-if="detail.skuName" style="color:#999"> / {{ detail.skuName }}</span></el-descriptions-item>
              <el-descriptions-item label="商品编号">{{ detail.productCode || '-' }}</el-descriptions-item>
              <el-descriptions-item label="入库数量">
                <span style="color:#52c41a;font-weight:600">+{{ detail.quantity || 0 }}</span> 件
              </el-descriptions-item>
              <el-descriptions-item label="入库单价">¥{{ formatMoney(detail.unitPrice) }}</el-descriptions-item>
              <el-descriptions-item label="总金额">
                <span class="amount">¥{{ formatMoney(detail.totalAmount) }}</span>
              </el-descriptions-item>
              <el-descriptions-item label="创建时间">{{ detail.createdAt || '-' }}</el-descriptions-item>
              <el-descriptions-item label="操作人">{{ detail.operatorName || '-' }}</el-descriptions-item>
              <el-descriptions-item label="备注" :span="2">
                <span style="white-space:pre-wrap">{{ detail.remark || '-' }}</span>
              </el-descriptions-item>
            </el-descriptions>
          </el-card>
        </el-col>

        <el-col :span="8">
          <el-card shadow="never" class="summary-card">
            <template #header><span class="card-title"><span class="title">单据概览</span></span></template>
            <div class="summary-list">
              <div class="summary-item">
                <div class="summary-label">入库商品</div>
                <div class="summary-value">{{ detail.productName || '-' }}</div>
              </div>
              <div class="summary-item">
                <div class="summary-label">入库数量</div>
                <div class="summary-value highlight">+{{ detail.quantity || 0 }} 件</div>
              </div>
              <div class="summary-item">
                <div class="summary-label">入库总额</div>
                <div class="summary-value amount">¥{{ formatMoney(detail.totalAmount) }}</div>
              </div>
              <div class="summary-item">
                <div class="summary-label">入库单价</div>
                <div class="summary-value">¥{{ formatMoney(detail.unitPrice) }}</div>
              </div>
            </div>
          </el-card>

          <el-card shadow="never" class="action-card">
            <div class="actions">
              <el-button type="primary" @click="handleEdit" :disabled="detail.status === 1">编辑</el-button>
              <el-button @click="$router.back()">返回列表</el-button>
            </div>
            <el-alert
              v-if="detail.status === 1"
              type="info"
              :closable="false"
              show-icon
              title="该单据已完成，无法编辑或删除"
              style="margin-top:12px"
            />
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getStockInById, getWarehouseList, getSupplierList, getStockInPage } from '@/api/biz/inventory'
import { formatMoney } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const inTypeMap: Record<number, string> = { 1: '采购入库', 2: '调拨入库', 3: '盘盈入库', 9: '其他' }
const warehouseList = ref<any[]>([])
const supplierList = ref<any[]>([])
const detail = ref<any>(null)
const loading = ref(false)

const warehouseMap = computed(() => {
  const m: Record<number, string> = {}
  warehouseList.value.forEach((w: any) => { m[w.id] = w.warehouseName })
  return m
})
const supplierMap = computed(() => {
  const m: Record<number, string> = {}
  supplierList.value.forEach((s: any) => { m[s.id] = s.supplierName })
  return m
})

function statusText(s: number) { return s === 0 ? '待审核' : s === 1 ? '已完成' : '已取消' }
function statusTag(s: number) { return s === 0 ? 'warning' : s === 1 ? 'success' : 'info' }

async function loadDetail() {
  const id = Number(route.params.id)
  if (!id) return
  loading.value = true
  try {
    const res: any = await getStockInById(id)
    detail.value = res.data || null
  } catch {
    try {
      const pageRes: any = await getStockInPage({ pageNum: 1, pageSize: 100 })
      const list = pageRes.data?.list || []
      detail.value = list.find((r: any) => r.id === id) || null
    } catch {
      detail.value = null
    }
  } finally {
    loading.value = false
  }
}

function handleEdit() {
  if (detail.value?.status === 1) {
    ElMessage.warning('已完成的单据不可编辑')
    return
  }
  router.push({ path: '/inventory/stock-in', query: { editId: detail.value.id } })
}

async function initLists() {
  try {
    const [wRes, sRes]: any[] = await Promise.all([getWarehouseList(), getSupplierList()])
    warehouseList.value = wRes.data || []
    supplierList.value = sRes.data || []
  } catch {}
}

onMounted(() => { initLists(); loadDetail() })
</script>

<style lang="scss" scoped>
.detail-page {
  .page-title { font-size: 16px; font-weight: 600; margin-right: 12px; }
  .status-tag { margin-left: 8px; }
  .card-title {
    display: flex; align-items: center; gap: 12px;
    .title { font-weight: 600; font-size: 15px; }
    .sub { color: #999; font-size: 13px; font-family: monospace; }
  }
  .amount { color: #f56c6c; font-weight: 600; font-size: 16px; }
  .summary-card {
    margin-bottom: 16px;
    .summary-list {
      .summary-item {
        display: flex; justify-content: space-between; align-items: center;
        padding: 14px 0; border-bottom: 1px dashed #ebeef5;
        &:last-child { border-bottom: none; }
        .summary-label { color: #999; font-size: 13px; }
        .summary-value { font-weight: 500; font-size: 14px; &.highlight { color: #52c41a; font-weight: 600; } &.amount { color: #f56c6c; font-weight: 600; font-size: 16px; } }
      }
    }
  }
  .action-card .actions { display: flex; gap: 12px; }
}
</style>
