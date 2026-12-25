<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="退款单号/订单号" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:110px">
              <el-option label="待处理" :value="0" /><el-option label="已通过" :value="1" /><el-option label="已拒绝" :value="2" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="refundNo" label="退款单号" width="180" />
        <el-table-column prop="orderNo" label="原订单号" width="180" />
        <el-table-column prop="memberName" label="会员" width="120" />
        <el-table-column label="原金额" width="100"><template #default="{ row }">¥{{ formatMoney(row.orderAmount) }}</template></el-table-column>
        <el-table-column label="退款金额" width="110"><template #default="{ row }"><span style="color:#f56c6c">¥{{ formatMoney(row.refundAmount) }}</span></template></el-table-column>
        <el-table-column prop="reason" label="退款原因" min-width="180" show-overflow-tooltip />
        <el-table-column prop="applicantName" label="申请人" width="110" />
        <el-table-column prop="applyTime" label="申请时间" width="160" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.status === 0" type="warning" size="small">待处理</el-tag>
            <el-tag v-else-if="row.status === 1" type="success" size="small">已通过</el-tag>
            <el-tag v-else type="danger" size="small">已拒绝</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="success" @click="handleConfirm(row)">确认退款</el-button>
            <el-button v-if="row.status === 0" link type="danger" @click="handleReject(row)">拒绝</el-button>
            <el-button link @click="handleDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { getRefundPage, confirmRefund, rejectRefund } from '@/api/biz/orderRefund'

const loading = ref(false); const total = ref(0); const tableData = ref<any[]>([])
const queryParams = reactive({ keyword: '', status: undefined as number | undefined, pageNum: 1, pageSize: 10 })

async function loadData() {
  loading.value = true
  try { const res: any = await getRefundPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', status: undefined, pageNum: 1 }); loadData() }
async function handleConfirm(row: any) { await ElMessageBox.confirm(`确认退款 ¥${formatMoney(row.refundAmount)} 给会员？`, '退款确认', { type: 'warning' }); await confirmRefund(row.id); ElMessage.success('退款成功'); loadData() }
async function handleReject(row: any) {
  const { value: reason } = await ElMessageBox.prompt('请输入拒绝原因', '拒绝退款', { inputPattern: /.+/, inputErrorMessage: '请输入拒绝原因' })
  await rejectRefund(row.id, reason); ElMessage.success('已拒绝'); loadData()
}
function handleDetail(row: any) { ElMessageBox.alert(`退款单号：${row.refundNo}<br>原订单：${row.orderNo}<br>退款金额：¥${formatMoney(row.refundAmount)}<br>原因：${row.reason}<br>申请人：${row.applicantName}`, '详情', { dangerouslyUseHTMLString: true }) }
onMounted(() => loadData())
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>