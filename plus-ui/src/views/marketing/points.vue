<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header"><strong>积分规则</strong>
              <el-button type="primary" size="small" :icon="Plus" @click="handleAddRule">新增规则</el-button>
            </div>
          </template>
          <el-table :data="ruleList" size="small">
            <el-table-column prop="ruleName" label="规则名称" />
            <el-table-column prop="ruleType" label="类型" width="100"><template #default="{ row }">{{ ruleTypeMap[row.ruleType] }}</template></el-table-column>
            <el-table-column label="积分值" width="100"><template #default="{ row }">+{{ row.points }}</template></el-table-column>
            <el-table-column label="操作" width="120"><template #default="{ row }">
              <el-button link type="primary" @click="handleEditRule(row)">编辑</el-button>
              <el-button link type="danger" @click="handleDeleteRule(row)">删除</el-button>
            </template></el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header>
            <div class="card-header"><strong>积分兑换商品</strong>
              <el-button type="primary" size="small" :icon="Plus" @click="handleAddExchange">新增商品</el-button>
            </div>
          </template>
          <el-table :data="exchangeList" size="small">
            <el-table-column prop="itemName" label="商品名称" />
            <el-table-column label="所需积分" width="100" align="center"><template #default="{ row }"><strong style="color:#f56c6c">{{ row.requiredPoints }}</strong></template></el-table-column>
            <el-table-column prop="stock" label="库存" width="80" align="center" />
            <el-table-column label="操作" width="120"><template #default="{ row }">
              <el-button link type="primary" @click="handleEditExchange(row)">编辑</el-button>
              <el-button link type="danger" @click="handleDeleteExchange(row)">删除</el-button>
            </template></el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="showRuleDialog" :title="ruleDialogTitle" width="440px">
      <el-form ref="ruleFormRef" :model="ruleForm" :rules="ruleRules" label-width="100px">
        <el-form-item label="规则名称" prop="ruleName"><el-input v-model="ruleForm.ruleName" /></el-form-item>
        <el-form-item label="类型" prop="ruleType"><el-select v-model.number="ruleForm.ruleType" style="width:100%">
          <el-option label="消费积分" :value="1" /><el-option label="注册积分" :value="2" /><el-option label="生日积分" :value="3" /><el-option label="签到积分" :value="4" />
        </el-select></el-form-item>
        <el-form-item label="积分值" prop="points"><el-input-number v-model="ruleForm.points" :min="0" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="条件说明"><el-input v-model="ruleForm.condition" placeholder="如 每消费1元积1分" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showRuleDialog = false">取消</el-button>
        <el-button type="primary" @click="handleRuleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showExchangeDialog" :title="exchangeDialogTitle" width="440px">
      <el-form ref="exchangeFormRef" :model="exchangeForm" :rules="exchangeRules" label-width="100px">
        <el-form-item label="商品名称" prop="itemName"><el-input v-model="exchangeForm.itemName" /></el-form-item>
        <el-form-item label="所需积分" prop="requiredPoints"><el-input-number v-model="exchangeForm.requiredPoints" :min="1" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="库存"><el-input-number v-model="exchangeForm.stock" :min="0" controls-position="right" style="width:100%" /></el-form-item>
        <el-form-item label="兑换说明"><el-input v-model="exchangeForm.description" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showExchangeDialog = false">取消</el-button>
        <el-button type="primary" @click="handleExchangeSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getPointsRulePage, createPointsRule, updatePointsRule, deletePointsRule, getPointsExchangePage, createPointsExchange, deletePointsExchange } from '@/api/biz/marketing'

const ruleTypeMap: Record<number, string> = { 1: '消费积分', 2: '注册积分', 3: '生日积分', 4: '签到积分' }
const ruleList = ref<any[]>([]); const exchangeList = ref<any[]>([])
const showRuleDialog = ref(false); const showExchangeDialog = ref(false)
const ruleDialogTitle = ref(''); const exchangeDialogTitle = ref('')
const ruleFormRef = ref<FormInstance>(); const exchangeFormRef = ref<FormInstance>()
const ruleForm = reactive<any>({ id: null, ruleName: '', ruleType: 1, points: 0, condition: '' })
const exchangeForm = reactive<any>({ id: null, itemName: '', requiredPoints: 0, stock: 0, description: '' })
const ruleRules = { ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }], ruleType: [{ required: true, message: '请选择类型', trigger: 'change' }], points: [{ required: true, message: '请输入积分值', trigger: 'blur' }] }
const exchangeRules = { itemName: [{ required: true, message: '请输入名称', trigger: 'blur' }], requiredPoints: [{ required: true, message: '请输入积分', trigger: 'blur' }] }

async function loadRule() { try { const res: any = await getPointsRulePage({ pageNum: 1, pageSize: 100 }); ruleList.value = res.data?.list || [] } catch {} }
async function loadExchange() { try { const res: any = await getPointsExchangePage({ pageNum: 1, pageSize: 100 }); exchangeList.value = res.data?.list || [] } catch {} }

function handleAddRule() { ruleDialogTitle.value = '新增规则'; Object.assign(ruleForm, { id: null, ruleName: '', ruleType: 1, points: 0, condition: '' }); showRuleDialog.value = true }
function handleEditRule(row: any) { ruleDialogTitle.value = '编辑规则'; Object.assign(ruleForm, row); showRuleDialog.value = true }
async function handleDeleteRule(row: any) { await ElMessageBox.confirm('确定删除？', '提示', { type: 'warning' }); await deletePointsRule(row.id); ElMessage.success('删除成功'); loadRule() }
async function handleRuleSubmit() {
  if (!ruleFormRef.value) return
  const valid = await ruleFormRef.value.validate().catch(() => false); if (!valid) return
  if (ruleForm.id) await updatePointsRule(ruleForm); else await createPointsRule(ruleForm)
  ElMessage.success('保存成功'); showRuleDialog.value = false; loadRule()
}

function handleAddExchange() { exchangeDialogTitle.value = '新增商品'; Object.assign(exchangeForm, { id: null, itemName: '', requiredPoints: 0, stock: 0, description: '' }); showExchangeDialog.value = true }
function handleEditExchange(row: any) { exchangeDialogTitle.value = '编辑商品'; Object.assign(exchangeForm, row); showExchangeDialog.value = true }
async function handleDeleteExchange(row: any) { await ElMessageBox.confirm('确定删除？', '提示', { type: 'warning' }); await deletePointsExchange(row.id); ElMessage.success('删除成功'); loadExchange() }
async function handleExchangeSubmit() {
  if (!exchangeFormRef.value) return
  const valid = await exchangeFormRef.value.validate().catch(() => false); if (!valid) return
  await createPointsExchange(exchangeForm)
  ElMessage.success('保存成功'); showExchangeDialog.value = false; loadExchange()
}

onMounted(() => { loadRule(); loadExchange() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; } }
</style>