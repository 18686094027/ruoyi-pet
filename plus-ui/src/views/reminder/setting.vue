<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-select v-model="queryParams.reminderType" placeholder="类型" clearable style="width:140px">
              <el-option v-for="(v, k) in typeMap" :key="k" :label="v" :value="Number(k)" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <div>
            <el-button type="warning" @click="handleTrigger">立即触发所有提醒</el-button>
            <el-button type="primary" :icon="Plus" @click="handleAdd">新增配置</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading">
        <el-table-column prop="settingName" label="配置名称" width="160" />
        <el-table-column label="提醒类型" width="120"><template #default="{ row }">{{ typeMap[row.reminderType] || '-' }}</template></el-table-column>
        <el-table-column prop="advanceDays" label="提前天数" width="100" align="center">
          <template #default="{ row }">{{ row.advanceDays }} 天</template>
        </el-table-column>
        <el-table-column label="发送渠道" width="200">
          <template #default="{ row }">
            <el-tag v-if="row.channelSms" size="small" style="margin-right:4px">短信</el-tag>
            <el-tag v-if="row.channelWx" size="small" type="success" style="margin-right:4px">微信</el-tag>
            <el-tag v-if="row.channelApp" size="small" type="warning">APP</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="template" label="模板" min-width="200" show-overflow-tooltip />
        <el-table-column label="启用" width="80" align="center">
          <template #default="{ row }"><el-switch v-model="row.enabled" :active-value="1" :inactive-value="0" @change="val => handleToggle(row, val)" /></template>
        </el-table-column>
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

    <el-dialog v-model="showDialog" :title="dialogTitle" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="配置名称" prop="settingName"><el-input v-model="form.settingName" placeholder="如 疫苗到期提醒" /></el-form-item>
        <el-form-item label="提醒类型" prop="reminderType"><el-select v-model.number="form.reminderType" style="width:100%">
          <el-option v-for="(v, k) in typeMap" :key="k" :label="v" :value="Number(k)" />
        </el-select></el-form-item>
        <el-form-item label="提前天数"><el-input-number v-model="form.advanceDays" :min="1" :max="90" controls-position="right" style="width:100%" /></el-form-item>
        <el-divider content-position="left">发送渠道</el-divider>
        <el-form-item label="短信通知"><el-switch v-model="form.channelSms" /></el-form-item>
        <el-form-item label="微信通知"><el-switch v-model="form.channelWx" /></el-form-item>
        <el-form-item label="APP推送"><el-switch v-model="form.channelApp" /></el-form-item>
        <el-form-item label="消息模板"><el-input v-model="form.template" type="textarea" :rows="3" placeholder="如：亲爱的${memberName}，您的宠物${petName}疫苗将在${days}天后到期，请及时续接。" /></el-form-item>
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
import { getSettingPage, createSetting, updateSetting, deleteSetting, triggerReminder } from '@/api/biz/reminder'

const typeMap: Record<number, string> = { 1: '疫苗到期', 2: '驱虫到期', 3: '会员卡到期', 4: '寄养到期', 5: '生日提醒', 6: '库存预警', 9: '系统通知' }
const loading = ref(false); const submitting = ref(false); const showDialog = ref(false)
const dialogTitle = ref(''); const formRef = ref<FormInstance>(); const total = ref(0); const tableData = ref<any[]>([])
const queryParams = reactive({ reminderType: undefined as number | undefined, pageNum: 1, pageSize: 10 })
const form = reactive<any>({ id: null, settingName: '', reminderType: 1, advanceDays: 7, channelSms: false, channelWx: true, channelApp: true, template: '', enabled: 1 })
const rules = { settingName: [{ required: true, message: '请输入配置名称', trigger: 'blur' }], reminderType: [{ required: true, message: '请选择类型', trigger: 'change' }] }

async function loadData() {
  loading.value = true
  try { const res: any = await getSettingPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
function handleReset() { Object.assign(queryParams, { reminderType: undefined, pageNum: 1 }); loadData() }
function handleAdd() { dialogTitle.value = '新增提醒配置'; Object.assign(form, { id: null, settingName: '', reminderType: 1, advanceDays: 7, channelSms: false, channelWx: true, channelApp: true, template: '', enabled: 1 }); showDialog.value = true }
function handleEdit(row: any) { dialogTitle.value = '编辑配置'; Object.assign(form, row); showDialog.value = true }
async function handleDelete(row: any) { await ElMessageBox.confirm(`确定删除"${row.settingName}"吗？`, '提示', { type: 'warning' }); await deleteSetting(row.id); ElMessage.success('删除成功'); loadData() }
async function handleToggle(row: any, val: number) { try { await updateSetting({ ...row, enabled: val }) } catch { row.enabled = val === 1 ? 0 : 1 } }
async function handleTrigger() { await ElMessageBox.confirm('确认立即触发所有提醒检查？', '提示'); await triggerReminder('all'); ElMessage.success('已触发检查') }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updateSetting(form); else await createSetting(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功'); showDialog.value = false; loadData()
  } finally { submitting.value = false }
}
onMounted(() => loadData())
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; gap: 12px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>