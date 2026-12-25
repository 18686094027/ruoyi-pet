<template>
  <div class="ad-page">
    <el-card shadow="never">
      <div class="toolbar">
        <div style="font-size: 14px; color: #606266">定义好广告位后，在「广告素材」里给每个广告设置要投放到哪个广告位 + 哪个店铺</div>
        <div style="flex: 1" />
        <el-button type="primary" @click="openDialog()">新增广告位</el-button>
      </div>

      <el-table :data="list" stripe style="margin-top: 16px">
        <el-table-column label="ID" prop="id" width="70" />
        <el-table-column label="唯一标识" prop="code" width="200" />
        <el-table-column label="名称" prop="name" width="180" />
        <el-table-column label="描述" prop="description" min-width="200" />
        <el-table-column label="最大数量" prop="maxItems" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '启用' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑广告位' : '新增广告位'" width="760px" @close="resetForm">
      <el-form :model="form" label-width="90px">
        <el-divider content-position="left">基本信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="唯一标识" required>
              <el-input v-model="form.code" placeholder="如 home_carousel" :disabled="!!form.id" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="名称" required>
              <el-input v-model="form.name" placeholder="如 工作台首页走马灯" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-divider content-position="left">配置</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="最大数量">
              <el-input-number v-model="form.maxItems" :min="1" :max="50" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageAdPositions, saveAdPosition, updateAdPosition, deleteAdPosition } from '@/api/biz/ad'

const list = ref<any[]>([])
const dialogVisible = ref(false)
const form = reactive<any>({})

async function load() {
  const res: any = await pageAdPositions({ pageNum: 1, pageSize: 100 })
  list.value = res.data.records || []
}

function openDialog(row?: any) {
  resetForm()
  if (row) Object.assign(form, row)
  else { form.status = 1; form.maxItems = 10 }
  dialogVisible.value = true
}

function resetForm() { Object.keys(form).forEach(k => delete form[k]) }

async function submit() {
  if (!form.code || !form.name) { ElMessage.warning('标识和名称必填'); return }
  if (form.id) { await updateAdPosition(form); ElMessage.success('已更新') }
  else { await saveAdPosition(form); ElMessage.success('已创建') }
  dialogVisible.value = false
  load()
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定删除广告位「${row.name}」？`, '确认', { type: 'warning' })
  await deleteAdPosition(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
