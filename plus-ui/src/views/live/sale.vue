<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="单号/活体编号/名字" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.payStatus" placeholder="支付状态" clearable style="width:120px">
              <el-option v-for="item in BIZ_PAY_STATUS" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="orderNo" label="销售单号" width="170" />
        <el-table-column prop="petNo" label="活体编号" width="120" />
        <el-table-column prop="petName" label="活体名字" width="110" />
        <el-table-column label="购买会员" width="140">
          <template #default="{ row }">{{ memberName(row.memberId) }}</template>
        </el-table-column>
        <el-table-column label="销售价" width="100"><template #default="{ row }">¥{{ formatMoney(row.salePrice) }}</template></el-table-column>
        <el-table-column label="成本价" width="100"><template #default="{ row }">¥{{ formatMoney(row.costPrice) }}</template></el-table-column>
        <el-table-column label="利润" width="100"><template #default="{ row }">¥{{ formatMoney(row.profit) }}</template></el-table-column>
        <el-table-column prop="operatorName" label="操作人" width="110" />
        <el-table-column label="销售日期" width="120">
          <template #default="{ row }">{{ (row.saleDate || '').slice(0, 10) || '-' }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column label="支付状态" width="110" fixed="right">
          <template #default="{ row }">
            <el-tag :type="payStatusTag(row.payStatus)" size="small">{{ payStatusLabel(row.payStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.payStatus === 0" link type="primary" @click="handleComplete(row)">完成销售</el-button>
            <el-button v-if="row.payStatus === 0" link type="danger" @click="handleCancel(row)">取消</el-button>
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
import { getLiveSalePage, completeLiveSale, cancelLiveSale } from '@/api/biz/live'
import { getMemberList } from '@/api/biz/member'
import { formatMoney } from '@/utils/format'
import { BIZ_PAY_STATUS, payStatusLabel, payStatusTag } from '@/enums/BizPayStatusEnum'

const loading = ref(false); const total = ref(0); const tableData = ref<any[]>([])
const memberList = ref<any[]>([])
const queryParams = reactive({ keyword: '', payStatus: undefined as number | undefined, pageNum: 1, pageSize: 10 })

function memberName(id: any) {
  if (id === null || id === undefined || id === '') return '-'
  const hit = memberList.value.find((m: any) => m.value === id)
  return hit ? hit.label : `#${id}`
}

async function loadData() {
  loading.value = true
  try {
    const q: any = { pageNum: queryParams.pageNum, pageSize: queryParams.pageSize }
    if (queryParams.keyword) q.keyword = queryParams.keyword
    if (queryParams.payStatus !== undefined && queryParams.payStatus !== null && queryParams.payStatus !== '') q.payStatus = queryParams.payStatus
    const res: any = await getLiveSalePage(q)
    tableData.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { tableData.value = []; total.value = 0 } finally { loading.value = false }
}
async function loadMembers() { try { const res: any = await getMemberList(); memberList.value = res.data || [] } catch {} }
function handleReset() { Object.assign(queryParams, { keyword: '', payStatus: undefined, pageNum: 1 }); loadData() }

async function handleComplete(row: any) {
  await ElMessageBox.confirm(`确认完成销售单 ${row.orderNo}？`, '提示', { type: 'warning' })
  await completeLiveSale(row.id)
  ElMessage.success('已完成')
  loadData()
}
async function handleCancel(row: any) {
  await ElMessageBox.confirm('取消后将删除该销售单并回滚活体状态，确认？', '提示', { type: 'warning' })
  await cancelLiveSale(row.id)
  ElMessage.success('已取消')
  loadData()
}
onMounted(() => { loadMembers(); loadData() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>
