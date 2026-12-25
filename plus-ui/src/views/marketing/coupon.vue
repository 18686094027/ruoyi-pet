<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-input v-model="queryParams.keyword" placeholder="优惠券名称/编码" style="width:220px" clearable @keyup.enter="loadData">
              <template #prefix><el-icon><Search /></el-icon></template>
            </el-input>
            <el-select v-model="queryParams.couponType" placeholder="类型" clearable style="width:120px">
              <el-option label="满减券" :value="1" /><el-option label="折扣券" :value="2" /><el-option label="无门槛" :value="3" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增优惠券</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="couponNo" label="编码" width="130" />
        <el-table-column prop="couponName" label="名称" width="160" />
        <el-table-column label="类型" width="100"><template #default="{ row }">{{ couponTypeMap[row.couponType] || '-' }}</template></el-table-column>
        <el-table-column label="面值/折扣" width="120">
          <template #default="{ row }">
            <span v-if="row.couponType === 2">{{ formatMoney(row.discount / 10, 1) }}折</span>
            <span v-else>¥{{ formatMoney(row.amount) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="minAmount" label="最低消费" width="110">
          <template #default="{ row }">{{ row.minAmount > 0 ? '¥' + row.minAmount : '无门槛' }}</template>
        </el-table-column>
        <el-table-column label="有效期" width="200">
          <template #default="{ row }">{{ row.validStart }} ~ {{ row.validEnd }}</template>
        </el-table-column>
        <el-table-column prop="totalCount" label="发放数量" width="100" />
        <el-table-column prop="usedCount" label="已使用" width="90" />
        <el-table-column label="状态" width="90"><template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '停用' }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="success" @click="handleIssue(row)">发放</el-button>
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="优惠券名称" prop="couponName"><el-input v-model="form.couponName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="类型" prop="couponType"><el-select v-model.number="form.couponType" style="width:100%">
            <el-option label="满减券" :value="1" /><el-option label="折扣券" :value="2" /><el-option label="无门槛" :value="3" />
          </el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="8"><el-form-item label="面值(元)" v-if="form.couponType !== 2"><el-input-number v-model="form.amount" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="折扣(0-10)" v-if="form.couponType === 2"><el-input-number v-model="form.discount" :min="1" :max="10" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="最低消费"><el-input-number v-model="form.minAmount" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="发放总数"><el-input-number v-model="form.totalCount" :min="1" controls-position="right" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="有效期起"><el-date-picker v-model="form.validStart" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="有效期止"><el-date-picker v-model="form.validEnd" type="date" value-format="YYYY-MM-DD" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="适用范围"><el-select v-model.number="form.scope" style="width:100%">
          <el-option label="全场通用" :value="1" /><el-option label="指定商品" :value="2" /><el-option label="指定分类" :value="3" />
        </el-select></el-form-item>
        <el-form-item label="每人限领"><el-input-number v-model="form.limitPerMember" :min="1" controls-position="right" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showIssueDialog" title="发放优惠券" width="760px">
      <el-form label-width="90px">
        <el-form-item label="选择会员">
          <el-select v-model="issueMemberIds" multiple filterable placeholder="选择会员" style="width:100%">
            <el-option v-for="m in memberList" :key="m.value" :label="m.label" :value="m.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showIssueDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleIssueSubmit">确认发放</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getCouponPage, createCoupon, updateCoupon, deleteCoupon, issueCoupon } from '@/api/biz/marketing'
import { getMemberList } from '@/api/biz/member'

const couponTypeMap: Record<number, string> = { 1: '满减券', 2: '折扣券', 3: '无门槛' }
const loading = ref(false); const submitting = ref(false); const showDialog = ref(false); const showIssueDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const memberList = ref<any[]>([]); const issueMemberIds = ref<number[]>([]); const currentCouponId = ref<number | null>(null)
const queryParams = reactive({ keyword: '', couponType: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, couponNo: '', couponName: '', couponType: 1, amount: 0, discount: 10, minAmount: 0, totalCount: 100, validStart: '', validEnd: '', scope: 1, limitPerMember: 1, status: 1 })
const rules = { couponName: [{ required: true, message: '请输入名称', trigger: 'blur' }], couponType: [{ required: true, message: '请选择类型', trigger: 'change' }], validStart: [{ required: true, message: '请选择有效期起', trigger: 'change' }], validEnd: [{ required: true, message: '请选择有效期止', trigger: 'change' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getCouponPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { keyword: '', couponType: undefined, pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增优惠券'; Object.assign(form, { id: null, couponNo: 'CP' + Date.now().toString().slice(-6), couponName: '', couponType: 1, amount: 0, discount: 10, minAmount: 0, totalCount: 100, validStart: new Date().toISOString().slice(0, 10), validEnd: '', scope: 1, limitPerMember: 1, status: 1 }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑优惠券'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm(`确定删除"${row.couponName}"吗？`, '提示', { type: 'warning' }); await deleteCoupon(row.id); ElMessage.success('删除成功'); loadData() }
function handleIssue(row: any) { currentCouponId.value = row.id; issueMemberIds.value = []; showIssueDialog.value = true }
async function handleIssueSubmit() {
  if (issueMemberIds.value.length === 0) { ElMessage.warning('请选择会员'); return }
  submitting.value = true
  try { await issueCoupon(currentCouponId.value!, issueMemberIds.value); ElMessage.success('发放成功'); showIssueDialog.value = false; loadData() }
  finally { submitting.value = false }
}
async function loadMembers() { try { const res: any = await getMemberList(); memberList.value = res.data || [] } catch {} }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateCoupon(form); else await createCoupon(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => { loadMembers(); loadData() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>