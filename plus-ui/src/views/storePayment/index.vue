<template>
  <div class="store-payment-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>店铺收款配置</span>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增配置</el-button>
        </div>
      </template>

      <el-form :inline="true" class="search-form">
        <el-form-item label="店铺">
          <el-select v-model="queryParams.storeId" placeholder="全部店铺" clearable filterable style="width: 180px" @change="loadData">
            <el-option v-for="s in storeOptions" :key="s.id" :value="s.id" :label="s.storeName" />
          </el-select>
        </el-form-item>
        <el-form-item label="渠道">
          <el-select v-model="queryParams.channel" placeholder="全部渠道" clearable style="width: 120px" @change="loadData">
            <el-option :value="1" label="微信支付" />
            <el-option :value="2" label="支付宝" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 100px" @change="loadData">
            <el-option :value="1" label="启用" />
            <el-option :value="0" label="禁用" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" v-loading="loading" border stripe>
        <el-table-column prop="storeId" label="店铺" width="120">
          <template #default="{ row }">{{ getStoreName(row.storeId) }}</template>
        </el-table-column>
        <el-table-column prop="channel" label="收款渠道" width="100">
          <template #default="{ row }">
            <el-tag :type="row.channel === 1 ? 'success' : 'primary'" size="small">{{ channelText(row.channel) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="mchName" label="商户名称" min-width="120" show-overflow-tooltip />
        <el-table-column prop="mchId" label="商户号" width="140" show-overflow-tooltip />
        <el-table-column prop="appId" label="应用ID" width="140" show-overflow-tooltip />
        <el-table-column label="收款码" width="100">
          <template #default="{ row }">
            <el-badge :value="row.qrCount || 0" :hidden="!row.qrCount" type="primary">
              <el-icon :size="28" color="#909399"><Picture /></el-icon>
            </el-badge>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="80">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        @size-change="loadData"
        @current-change="loadData"
      />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="680px" @open="onDialogOpen">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="店铺" prop="storeId">
          <el-select v-model="form.storeId" placeholder="选择店铺" filterable style="width: 100%" :disabled="!!form.id">
            <el-option v-for="s in storeOptions" :key="s.id" :value="s.id" :label="s.storeName" />
          </el-select>
        </el-form-item>
        <el-form-item label="收款渠道" prop="channel">
          <el-radio-group v-model="form.channel" :disabled="!!form.id">
            <el-radio :value="1">微信支付</el-radio>
            <el-radio :value="2">支付宝</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="商户名称" prop="mchName">
          <el-input v-model="form.mchName" placeholder="便于识别，如：总店微信收款" />
        </el-form-item>
        <el-form-item label="商户号" prop="mchId">
          <el-input v-model="form.mchId" placeholder="支付商户号（个人收款码可留空）" />
        </el-form-item>
        <el-form-item label="应用ID" prop="appId">
          <el-input v-model="form.appId" placeholder="公众号/小程序 AppID" />
        </el-form-item>
        <el-form-item label="API密钥" prop="apiKeyEnc">
          <el-input v-model="form.apiKeyEnc" type="password" show-password placeholder="API密钥（加密存储）" />
        </el-form-item>
        <el-form-item label="子商户号">
          <el-input v-model="form.subMchId" placeholder="服务商模式下的子商户号（选填）" />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="禁用" />
        </el-form-item>
        <el-form-item label="默认渠道">
          <el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" active-text="是" inactive-text="否" />
        </el-form-item>

        <el-divider content-position="left">收款码（支持多张）</el-divider>
        <div class="qr-code-section">
          <el-upload
            :show-file-list="false"
            :http-request="handleQrUpload"
            accept="image/*"
            :before-upload="beforeQrUpload"
            :disabled="!form.id"
          >
            <el-button type="primary" plain :icon="Plus" :loading="qrUploading" :disabled="!form.id">
              {{ form.id ? '上传收款码' : '请先保存配置后上传' }}
            </el-button>
          </el-upload>

          <div v-if="qrCodeList.length === 0 && form.id" class="qr-empty">
            暂无收款码，点击上方按钮上传
          </div>
          <div v-if="!form.id" class="qr-empty">
            保存配置后可上传收款码
          </div>

          <div class="qr-list">
            <div v-for="(qr, index) in qrCodeList" :key="qr.id" class="qr-item">
              <el-image :src="baseApi + qr.qrCodeUrl" fit="cover" class="qr-img"
                :preview-src-list="[baseApi + qr.qrCodeUrl]" preview-teleported />
              <el-input v-model="qr.qrName" size="small" placeholder="收款码名称" class="qr-name-input"
                @change="saveQrName(qr)" />
              <div class="qr-item-actions">
                <el-tag :type="qr.status === 1 ? 'success' : 'info'" size="small">{{ qr.status === 1 ? '启用' : '禁用' }}</el-tag>
                <el-button link type="warning" size="small" @click="toggleQrStatus(qr)">{{ qr.status === 1 ? '禁用' : '启用' }}</el-button>
                <el-button link type="danger" size="small" @click="removeQrCode(qr, index)">删除</el-button>
              </div>
            </div>
          </div>
        </div>

        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="备注信息" />
        </el-form-item>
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
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Plus, Picture } from '@element-plus/icons-vue'
import {
  getStorePaymentPage, createStorePayment, updateStorePayment, deleteStorePayment,
  uploadLocalFile, getQrCodeList, addQrCode, updateQrCode, deleteQrCode
} from '@/api/biz/storePayment'
import { getStoreList } from '@/api/biz/system'

const baseApi = import.meta.env.VITE_APP_BASE_API
const loading = ref(false)
const submitting = ref(false)
const qrUploading = ref(false)
const showDialog = ref(false)
const dialogTitle = ref('新增配置')
const formRef = ref<FormInstance>()
const total = ref(0)
const tableData = ref<any[]>([])
const storeOptions = ref<any[]>([])
const qrCodeList = ref<any[]>([])

const queryParams = reactive({
  storeId: undefined as number | undefined,
  channel: undefined as number | undefined,
  status: undefined as number | undefined,
  pageNum: 1,
  pageSize: 10
})

const form = reactive<any>({
  id: null,
  storeId: undefined,
  channel: 1,
  mchName: '',
  mchId: '',
  appId: '',
  apiKeyEnc: '',
  subMchId: '',
  status: 1,
  isDefault: 0,
  qrCodeUrl: '',
  remark: ''
})

const rules: FormRules = {
  storeId: [{ required: true, message: '请选择店铺', trigger: 'change' }],
  channel: [{ required: true, message: '请选择收款渠道', trigger: 'change' }]
}

function channelText(channel: number) {
  return channel === 1 ? '微信支付' : channel === 2 ? '支付宝' : '未知'
}

function getStoreName(storeId: number) {
  const s = storeOptions.value.find(x => x.id === storeId)
  return s ? s.storeName : storeId
}

async function loadStores() {
  try {
    const res: any = await getStoreList()
    storeOptions.value = res.data || []
  } catch { storeOptions.value = [] }
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getStorePaymentPage(queryParams)
    tableData.value = res.data?.records || res.data?.list || []
    total.value = res.data?.total || 0
  } catch { tableData.value = [] } finally { loading.value = false }
}

function resetQuery() {
  queryParams.storeId = undefined
  queryParams.channel = undefined
  queryParams.status = undefined
  queryParams.pageNum = 1
  loadData()
}

function handleAdd() {
  dialogTitle.value = '新增配置'
  Object.assign(form, {
    id: null, storeId: undefined, channel: 1, mchName: '', mchId: '',
    qrCodeUrl: '', appId: '', apiKeyEnc: '', subMchId: '', status: 1, isDefault: 0, remark: ''
  })
  qrCodeList.value = []
  showDialog.value = true
}

async function handleEdit(row: any) {
  dialogTitle.value = '编辑配置'
  Object.assign(form, {
    id: row.id, storeId: row.storeId, channel: row.channel, mchName: row.mchName || '',
    mchId: row.mchId || '', appId: row.appId || '', apiKeyEnc: '', subMchId: row.subMchId || '',
    qrCodeUrl: row.qrCodeUrl || '', status: row.status ?? 1, isDefault: row.isDefault ?? 0, remark: row.remark || ''
  })
  showDialog.value = true
}

async function onDialogOpen() {
  if (form.id) {
    await loadQrCodes(form.id)
  } else {
    qrCodeList.value = []
  }
}

async function loadQrCodes(configId: number) {
  try {
    const res: any = await getQrCodeList(configId)
    qrCodeList.value = res.data || []
  } catch { qrCodeList.value = [] }
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm('确定删除该收款配置吗？关联的收款码也会一并删除', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
  await deleteStorePayment(row.id)
  ElMessage.success('删除成功')
  loadData()
}

function beforeQrUpload(file: File) {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isImage) { ElMessage.error('只能上传图片文件'); return false }
  if (!isLt5M) { ElMessage.error('图片大小不能超过5MB'); return false }
  return true
}

async function handleQrUpload(options: any) {
  if (!form.id) { ElMessage.warning('请先保存配置'); return }
  const file = options.file
  qrUploading.value = true
  try {
    const formData = new FormData()
    formData.append('file', file)
    const res: any = await uploadLocalFile(formData)
    const url = res.data?.url
    if (url) {
      await addQrCode({ configId: form.id, qrCodeUrl: url, qrName: '', status: 1, sortOrder: qrCodeList.value.length })
      ElMessage.success('收款码上传成功')
      await loadQrCodes(form.id)
    } else {
      ElMessage.error('上传失败，未获取到图片地址')
    }
  } catch { ElMessage.error('上传失败') } finally { qrUploading.value = false }
}

async function saveQrName(qr: any) {
  try {
    await updateQrCode({ id: qr.id, qrName: qr.qrName })
  } catch { ElMessage.error('保存名称失败') }
}

async function toggleQrStatus(qr: any) {
  try {
    await updateQrCode({ id: qr.id, status: qr.status === 1 ? 0 : 1 })
    qr.status = qr.status === 1 ? 0 : 1
  } catch { ElMessage.error('操作失败') }
}

async function removeQrCode(qr: any, index: number) {
  await ElMessageBox.confirm('确定删除该收款码吗？', '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
  try {
    await deleteQrCode(qr.id)
    qrCodeList.value.splice(index, 1)
    ElMessage.success('删除成功')
  } catch { ElMessage.error('删除失败') }
}

async function handleSubmit() {
  await formRef.value?.validate()
  submitting.value = true
  try {
    if (form.id) {
      await updateStorePayment(form)
    } else {
      await createStorePayment(form)
    }
    ElMessage.success(form.id ? '更新成功' : '创建成功')
    showDialog.value = false
    loadData()
  } finally { submitting.value = false }
}

onMounted(() => { loadStores(); loadData() })
</script>

<style lang="scss" scoped>
.store-payment-page {
  .card-header { display: flex; justify-content: space-between; align-items: center; }
  .search-form { margin-bottom: 16px; }
  .pagination { margin-top: 16px; justify-content: flex-end; }
  .qr-code-section { margin-left: 100px; margin-bottom: 16px; }
  .qr-empty { color: #999; font-size: 13px; margin: 12px 0; }
  .qr-list { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 12px; }
  .qr-item { width: 130px; display: flex; flex-direction: column; align-items: center; gap: 4px; }
  .qr-img { width: 120px; height: 120px; border-radius: 8px; border: 1px solid #eee; cursor: pointer; }
  .qr-name-input { width: 120px; }
  .qr-item-actions { display: flex; align-items: center; gap: 4px; flex-wrap: wrap; justify-content: center; }
}
</style>
