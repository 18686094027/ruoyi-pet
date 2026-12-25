<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-select v-model="queryParams.ruleType" placeholder="类型" clearable style="width:120px">
              <el-option label="按比例" :value="1" /><el-option label="固定金额" :value="2" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增规则</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="ruleName" label="规则名称" width="180" />
        <el-table-column label="类型" width="100"><template #default="{ row }">{{ row.ruleType === 1 ? '按比例' : '固定金额' }}</template></el-table-column>
        <el-table-column label="商品分类" width="130"><template #default="{ row }">{{ row.categoryName || '全场' }}</template></el-table-column>
        <el-table-column prop="commissionValue" label="提成值" width="120">
          <template #default="{ row }">
            <span v-if="row.ruleType === 1">{{ row.commissionValue }}%</span>
            <span v-else>¥{{ formatMoney(row.commissionValue) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="minAmount" label="最低金额" width="120">
          <template #default="{ row }">{{ row.minAmount > 0 ? '¥' + row.minAmount : '无限制' }}</template>
        </el-table-column>
        <el-table-column label="适用岗位" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.position || '全部岗位' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90"><template #default="{ row }"><el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '停用' }}</el-tag></template></el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pagination" v-model:current-page="queryParams.pageNum" v-model:page-size="queryParams.pageSize"
        :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @size-change="loadData" @current-change="loadData" />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="规则名称" prop="ruleName"><el-input v-model="form.ruleName" placeholder="如 商品销售提成" /></el-form-item>
        <el-form-item label="提成类型" prop="ruleType"><el-radio-group v-model.number="form.ruleType">
          <el-radio :value="1">按比例(%)</el-radio><el-radio :value="2">固定金额</el-radio>
        </el-radio-group></el-form-item>
        <el-form-item label="提成值" prop="commissionValue"><el-input-number v-model="form.commissionValue" :min="0" :precision="2" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="最低金额"><el-input-number v-model="form.minAmount" :min="0" :precision="2" controls-position="right" style="width:100%" placeholder="订单满多少才开始算提成" /></el-form-item>
        <el-form-item label="适用分类"><el-input v-model="form.categoryName" placeholder="如 指定商品分类，留空为全场" /></el-form-item>
        <el-form-item label="适用岗位"><el-input v-model="form.position" placeholder="如 美容师/技师，留空为全部" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getRulePage, createRule, updateRule, deleteRule } from '@/api/biz/commission'

const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const queryParams = reactive({ ruleType: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, ruleName: '', ruleType: 1, commissionValue: 0, minAmount: 0, categoryName: '', position: '', status: 1 })
const rules = { ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }], ruleType: [{ required: true, message: '请选择类型', trigger: 'change' }], commissionValue: [{ required: true, message: '请输入提成值', trigger: 'blur' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getRulePage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { ruleType: undefined, pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增提成规则'; Object.assign(form, { id: null, ruleName: '', ruleType: 1, commissionValue: 0, minAmount: 0, categoryName: '', position: '', status: 1 }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑规则'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm(`确定删除"${row.ruleName}"吗？`, '提示', { type: 'warning' }); await deleteRule(row.id); ElMessage.success('删除成功'); loadData() }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateRule(form); else await createRule(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => loadData())
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>