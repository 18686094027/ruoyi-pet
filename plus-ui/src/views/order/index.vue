<template>
  <div class="order-page">
    <el-card>
      <div class="page-header">
        <div class="header-left">
          <el-input v-model="queryParams.keyword" placeholder="订单号/收货人" style="width: 240px" clearable :prefix-icon="Search" @keyup.enter="handleSearch" />
          <el-select v-model="queryParams.orderStatus" placeholder="订单状态" clearable style="width: 140px">
            <el-option label="待付款" :value="0" />
            <el-option label="已付款" :value="1" />
            <el-option label="已完成" :value="2" />
            <el-option label="已取消" :value="3" />
          </el-select>
          <el-select v-model="queryParams.payStatus" placeholder="支付状态" clearable style="width: 140px">
            <el-option v-for="item in BIZ_PAY_STATUS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
      </div>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column label="用户" width="180">
          <template #default="{ row }">
            <div v-if="row.memberName || row.memberNickname">
              <div>{{ row.memberName || row.memberNickname }}</div>
              <div style="font-size:12px;color:#999">{{ row.memberPhone || '' }}</div>
            </div>
            <div v-else-if="row.receiverName">
              <div>{{ row.receiverName }}</div>
              <div style="font-size:12px;color:#999">{{ row.receiverPhone || '' }}</div>
            </div>
            <el-tag v-else type="info" size="small">散客</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="200">
          <template #default="{ row }">
            <div v-if="row.items && row.items.length > 0">
              <div v-for="(it, idx) in row.items.slice(0, 2)" :key="idx" class="item-line">
                <el-image v-if="it.productImage" :src="it.productImage" class="item-img" fit="cover" />
                <span class="item-name">{{ it.productName }}</span>
                <span class="item-qty">×{{ it.quantity }}</span>
              </div>
              <div v-if="row.items.length > 2" style="color:#999;font-size:12px">+{{ row.items.length - 2 }} 更多</div>
            </div>
            <span v-else style="color:#999">-</span>
          </template>
        </el-table-column>
        <el-table-column label="应收" width="100">
          <template #default="{ row }">
            <span style="color:#f56c6c;font-weight:600">¥{{ formatMoney(row.totalAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="实收" width="100">
          <template #default="{ row }">
            <span v-if="row.receivedAmount != null && Number(row.receivedAmount) > 0">¥{{ formatMoney(row.receivedAmount) }}</span>
            <span v-else style="color:#999">¥{{ formatMoney(row.payAmount) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="找零" width="90">
          <template #default="{ row }">
            <span v-if="row.changeAmount != null && Number(row.changeAmount) > 0" style="color:#67c23a">¥{{ formatMoney(row.changeAmount) }}</span>
            <span v-else style="color:#bbb">-</span>
          </template>
        </el-table-column>
        <el-table-column label="支付方式" width="90">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ payTypeText(row.payType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="orderType" label="类型" width="90">
          <template #default="{ row }">
            <el-tag size="small">{{ orderTypeText(row.orderType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="source" label="来源" width="90">
          <template #default="{ row }">
            <el-tag size="small" type="info">{{ row.source === 'cashier' ? '收银台' : (row.source || '小程序') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="orderStatus" label="订单状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusType(row.orderStatus)" size="small">{{ statusText(row.orderStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="payStatus" label="支付状态" width="100">
          <template #default="{ row }">
            <el-tag :type="payStatusTag(row.payStatus)" size="small" effect="plain">{{ payStatusLabel(row.payStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleDetail(row)">详情</el-button>
            <el-button v-if="isSuperAdmin" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize" :total="total" :page-sizes="[10, 20, 50, 100]" layout="total, sizes, prev, pager, next, jumper" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDetail" title="订单详情" width="720px">
      <div class="order-detail" v-if="currentOrder">
        <div class="detail-section">
          <div class="section-title">基本信息</div>
          <div class="detail-grid">
            <div class="row"><span>订单号</span>{{ currentOrder.orderNo }}</div>
            <div class="row"><span>来源</span>{{ currentOrder.source === 'cashier' ? '收银台' : (currentOrder.source || '小程序') }}</div>
            <div class="row">
              <span>用户</span>
              <template v-if="currentOrder.memberName">
                {{ currentOrder.memberName }}<span v-if="currentOrder.memberPhone" style="color:#999;margin-left:8px">{{ currentOrder.memberPhone }}</span>
              </template>
              <template v-else-if="currentOrder.receiverName">
                {{ currentOrder.receiverName }}<span v-if="currentOrder.receiverPhone" style="color:#999;margin-left:8px">{{ currentOrder.receiverPhone }}</span>
              </template>
              <el-tag v-else type="info" size="small">散客</el-tag>
            </div>
            <div class="row"><span>订单状态</span><el-tag :type="statusType(currentOrder.orderStatus)" size="small">{{ statusText(currentOrder.orderStatus) }}</el-tag></div>
            <div class="row"><span>支付状态</span><el-tag :type="payStatusTag(currentOrder.payStatus)" size="small">{{ payStatusLabel(currentOrder.payStatus) }}</el-tag></div>
            <div class="row"><span>支付方式</span>{{ payTypeText(currentOrder.payType) }}</div>
            <div class="row"><span>下单时间</span>{{ formatTime(currentOrder.createdAt) }}</div>
            <div class="row" v-if="currentOrder.payTime"><span>支付时间</span>{{ formatTime(currentOrder.payTime) }}</div>
            <div class="row" v-if="currentOrder.adminRemark"><span>备注</span>{{ currentOrder.adminRemark }}</div>
          </div>
        </div>

        <div class="detail-section" v-if="currentOrder.items && currentOrder.items.length > 0">
          <div class="section-title">商品明细</div>
          <el-table :data="currentOrder.items" border size="small">
            <el-table-column label="商品" min-width="180">
              <template #default="{ row }">
                <div style="display:flex;align-items:center;gap:8px">
                  <el-image v-if="row.productImage" :src="row.productImage" style="width:40px;height:40px;border-radius:4px" fit="cover" />
                  <div>
                    <div>{{ row.productName }}</div>
                    <div v-if="row.skuName" style="font-size:12px;color:#999">{{ row.skuName }}</div>
                  </div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="price" label="单价" width="90">
              <template #default="{ row }">¥{{ formatMoney(row.price) }}</template>
            </el-table-column>
            <el-table-column prop="quantity" label="数量" width="70" />
            <el-table-column label="小计" width="100">
              <template #default="{ row }">¥{{ formatMoney(row.totalAmount) }}</template>
            </el-table-column>
          </el-table>
        </div>

        <div class="detail-section total-section">
          <div class="row"><span>应收金额</span>¥{{ formatMoney(currentOrder.totalAmount) }}</div>
          <div class="row" v-if="currentOrder.balanceAmount > 0"><span>会员卡抵扣</span style="color:#52c41a">-¥{{ formatMoney(currentOrder.balanceAmount) }}</div>
          <div class="row" v-if="currentOrder.discountAmount > 0"><span>优惠减免</span style="color:#52c41a">-¥{{ formatMoney(currentOrder.discountAmount) }}</div>
          <div class="row"><span>实付金额</span><em>¥{{ formatMoney(currentOrder.payAmount) }}</em></div>
          <div class="row" v-if="currentOrder.receivedAmount != null && Number(currentOrder.receivedAmount) > 0"><span>实收现金</span>¥{{ formatMoney(currentOrder.receivedAmount) }}</div>
          <div class="row" v-if="currentOrder.changeAmount != null && Number(currentOrder.changeAmount) > 0"><span>找零</span style="color:#67c23a">¥{{ formatMoney(currentOrder.changeAmount) }}</div>
        </div>
      </div>
      <template #footer>
        <el-button @click="showDetail = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useUserStore } from '@/store/modules/user'
import { Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrderPage, getOrderDetail, deleteOrder } from '@/api/biz/order'
import { formatMoney } from '@/utils/format'
import { BIZ_PAY_STATUS, payStatusLabel, payStatusTag } from '@/enums/BizPayStatusEnum'

const userStore = useUserStore()
const isSuperAdmin = computed(() => userStore.userInfo?.roleCode === 'SUPER_ADMIN')

const loading = ref(false)
const showDetail = ref(false)
const currentOrder = ref<any>(null)
const total = ref(0)
const tableData = ref<any[]>([])

const queryParams = reactive({
  keyword: '',
  orderStatus: undefined as number | undefined,
  payStatus: undefined as number | undefined,
  pageNum: 1,
  pageSize: 10
})

function statusType(s: number) { const map: Record<number, string> = { 0: 'warning', 1: '', 2: 'success', 3: 'danger' }; return map[s] || '' }
function statusText(s: number) { const map: Record<number, string> = { 0: '待付款', 1: '已付款', 2: '已完成', 3: '已取消' }; return map[s] ?? '未知' }
function payTypeText(t: number) { const map: Record<number, string> = { 1: '微信', 2: '支付宝', 3: '现金', 4: '会员卡', 5: '其他' }; return map[t] ?? '-' }
function orderTypeText(t: number) { const map: Record<number, string> = { 1: '服务单', 2: '商品单', 3: '混合单', 4: '会员充值', 5: '次卡购买' }; return map[t] ?? '-' }
function formatTime(t: string) { if (!t) return '-'; return t.replace('T', ' ').substring(0, 19) }

async function loadData() {
  loading.value = true
  try {
    const res: any = await getOrderPage(queryParams)
    tableData.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { tableData.value = [] }
  finally { loading.value = false }
}

function handleSearch() { queryParams.pageNum = 1; loadData() }
function handleReset() { queryParams.keyword = ''; queryParams.orderStatus = undefined; queryParams.payStatus = undefined; handleSearch() }

async function handleDetail(row: any) {
  try {
    const res: any = await getOrderDetail(row.id)
    currentOrder.value = res.data || row
  } catch { currentOrder.value = row }
  showDetail.value = true
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定要删除订单"${row.orderNo}"吗？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
  await deleteOrder(row.id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(() => { loadData() })
</script>

<style lang="scss" scoped>
.order-page {
  .page-header { display:flex;justify-content:space-between;margin-bottom:16px;flex-wrap:wrap;gap:12px;
    .header-left { display:flex;gap:12px;flex-wrap:wrap; } }
  .pagination { margin-top:16px;justify-content:flex-end; }
  .item-line { display:flex;align-items:center;gap:6px;font-size:13px;line-height:1.8; }
  .item-img { width:24px;height:24px;border-radius:3px;flex-shrink:0; }
  .item-name { flex:1;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;max-width:180px; }
  .item-qty { color:#999;flex-shrink:0; }

  .order-detail {
    .detail-section { margin-bottom:20px;
      .section-title { font-size:14px;font-weight:600;color:#333;margin-bottom:12px;padding-bottom:8px;border-bottom:1px solid #f0f0f0; } }
    .detail-grid { display:grid;grid-template-columns:1fr 1fr;gap:10px 24px;
      .row { font-size:13px;color:#666;
        span { color:#999;margin-right:12px;display:inline-block;min-width:60px; } } }
    .total-section {
      .row { display:flex;justify-content:flex-end;gap:16px;padding:6px 0;font-size:14px;color:#666;
        span { color:#999; }
        em { font-style:normal;color:#f56c6c;font-weight:bold;font-size:18px; } } }
  }
}
</style>
