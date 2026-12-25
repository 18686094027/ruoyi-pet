<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="会员/套餐/卡号" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.status" placeholder="状态" clearable style="width:110px">
              <el-option label="使用中" :value="0" /><el-option label="已用完" :value="1" /><el-option label="已过期" :value="2" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleBuy">购买次卡</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="cardNo" label="卡号" width="160" />
        <el-table-column prop="packageName" label="套餐" width="150" />
        <el-table-column prop="memberName" label="会员" width="110" />
        <el-table-column label="剩余次数" width="120">
          <template #default="{ row }">
            <el-progress :percentage="Math.round((row.remainCount / row.totalCount) * 100)" :color="row.remainCount > 0 ? '#67c23a' : '#f56c6c'" :stroke-width="14" :text-inside="true" style="width:100%">
              <template #default>{{ row.remainCount }}/{{ row.totalCount }}</template>
            </el-progress>
          </template>
        </el-table-column>
        <el-table-column prop="buyTime" label="购买时间" width="160" />
        <el-table-column prop="expireTime" label="过期时间" width="160" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }"><el-tag :type="row.status === 0 ? 'success' : row.status === 1 ? 'info' : 'warning'" size="small">{{ row.status === 0 ? '使用中' : row.status === 1 ? '已用完' : '已过期' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 0" link type="success" @click="handleUse(row)">核销</el-button>
            <el-button link @click="handleLog(row)">记录</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showBuyDialog" title="购买次卡" width="760px">
      <el-form label-width="100px">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="会员"><el-select v-model="buyForm.memberId" placeholder="选择会员" filterable style="width:100%">
              <el-option v-for="m in memberList" :key="m.value" :label="m.label" :value="m.value" />
            </el-select></el-form-item>
          </el-col>
          <el-col :span="10">
            <el-form-item label="套餐"><el-select v-model="buyForm.packageId" placeholder="选择套餐" filterable style="width:100%">
              <el-option v-for="p in packageList" :key="p.id" :label="p.packageName + ' ¥' + p.price" :value="p.id" />
            </el-select></el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="数量"><el-input-number v-model="buyForm.count" :min="1" controls-position="right" style="width:100%" /></el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="showBuyDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleBuySubmit">确认购买</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showLogDialog" title="核销记录" width="600px">
      <el-table :data="useLogs" size="small">
        <el-table-column prop="useTime" label="核销时间" width="160" />
        <el-table-column prop="itemName" label="服务项目" />
        <el-table-column prop="staffName" label="技师" width="100" />
        <el-table-column prop="operatorName" label="操作人" width="100" />
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getMemberCardPage, buyMemberCard, useMemberCard, getMemberCardUseLog, getCardPackageList } from '@/api/biz/memberCard'
import { getMemberList } from '@/api/biz/member'

const loading = ref(false); const submitting = ref(false); const showBuyDialog = ref(false); const showLogDialog = ref(false)
const total = ref(0); const tableData = ref<any[]>([])
const memberList = ref<any[]>([]); const packageList = ref<any[]>([]); const useLogs = ref<any[]>([])
const queryParams = reactive({ keyword: '', status: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const buyForm = reactive<any>({ memberId: null, packageId: null, count: 1 })

async function loadData() {
  loading.value = true
  try { const res: any = await getMemberCardPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', status: undefined, pageNum: 1 }); loadData() }
function handleBuy() { Object.assign(buyForm, { memberId: null, packageId: null, count: 1 }); showBuyDialog.value = true }
async function handleBuySubmit() {
  if (!buyForm.memberId || !buyForm.packageId) { ElMessage.warning('请选择会员和套餐'); return }
  submitting.value = true
  try { await buyMemberCard(buyForm); ElMessage.success('购买成功'); showBuyDialog.value = false; loadData() }
  finally { submitting.value = false }
}
async function handleUse(row: any) {
  const { value: serviceName } = await ElMessageBox.prompt('请输入服务项目名称', '核销次卡', { inputPlaceholder: '如 基础洗澡', inputPattern: /.+/, inputErrorMessage: '请输入服务项目' })
  submitting.value = true
  try { await useMemberCard(row.id); ElMessage.success('核销成功'); loadData() }
  finally { submitting.value = false }
}
async function handleLog(row: any) {
  try { const res: any = await getMemberCardUseLog({ cardId: row.id, pageNum: 1, pageSize: 50 }); useLogs.value = res.data?.list || [] }
  catch { useLogs.value = [] }
  showLogDialog.value = true
}
onMounted(async () => {
  try { const res: any = await getMemberList(); memberList.value = res.data || [] } catch {}
  try { const res: any = await getCardPackageList(); packageList.value = res.data || [] } catch {}
  loadData()
})
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>
