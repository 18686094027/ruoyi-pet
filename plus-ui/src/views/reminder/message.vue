<template>
  <div class="page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <el-tag type="danger" size="large" effect="dark" style="margin-right:12px">未读 {{ unreadCount }}</el-tag>
            <el-select v-model="queryParams.messageType" placeholder="类型" clearable style="width:130px">
              <el-option v-for="(v, k) in typeMap" :key="k" :label="v" :value="Number(k)" />
            </el-select>
            <el-select v-model="queryParams.isRead" placeholder="已读状态" clearable style="width:120px">
              <el-option label="未读" :value="0" /><el-option label="已读" :value="1" />
            </el-select>
            <el-button type="primary" @click="loadData">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </div>
          <div class="header-right">
            <el-button :disabled="unreadCount === 0" @click="handleMarkAllRead">全部已读</el-button>
            <el-button type="danger" :disabled="selectedIds.length === 0" @click="handleBatchRead">批量已读</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" stripe v-loading="loading" @selection-change="val => selectedIds = val.map((v: any) => v.id)">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="title" label="消息标题" min-width="200">
          <template #default="{ row }">
            <span :style="{ fontWeight: row.isRead === 0 ? 600 : 400 }">{{ row.title }}</span>
            <el-tag v-if="row.isRead === 0" type="danger" size="small" style="margin-left:4px">NEW</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="120"><template #default="{ row }">{{ typeMap[row.messageType] || '-' }}</template></el-table-column>
        <el-table-column prop="content" label="消息内容" min-width="250" show-overflow-tooltip />
        <el-table-column prop="memberName" label="关联会员" width="120" />
        <el-table-column prop="createdAt" label="时间" width="160" />
        <el-table-column label="已读" width="80" align="center">
          <template #default="{ row }">
            <el-icon :color="row.isRead === 1 ? '#67c23a' : '#c0c4cc'" :size="18"><component :is="row.isRead === 1 ? Check : Close" /></el-icon>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.isRead === 0" link type="success" @click="handleMarkRead(row)">标记已读</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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
import { Check, Close } from '@element-plus/icons-vue'
import { getReminderPage, getUnreadCount, markRead, markAllRead, deleteReminder } from '@/api/biz/reminder'

const typeMap: Record<number, string> = { 1: '疫苗到期', 2: '驱虫到期', 3: '会员卡到期', 4: '寄养到期', 5: '生日提醒', 6: '库存预警', 9: '系统通知' }
const loading = ref(false); const total = ref(0); const tableData = ref<any[]>([])
const unreadCount = ref(0); const selectedIds = ref<number[]>([])
const queryParams = reactive({ messageType: undefined as number | undefined, isRead: undefined as number | undefined, pageNum: 1, pageSize: 10 })

async function loadData() {
  loading.value = true
  try { const res: any = await getReminderPage(queryParams); tableData.value = res.data?.list || []; total.value = res.data?.total || 0 }
  catch { tableData.value = [] } finally { loading.value = false }
}
async function loadUnread() { try { const res: any = await getUnreadCount(); unreadCount.value = res.data || 0 } catch {} }
function handleReset() { Object.assign(queryParams, { messageType: undefined, isRead: undefined, pageNum: 1 }); loadData() }
async function handleMarkRead(row: any) { await markRead([row.id]); ElMessage.success('已标记'); loadData(); loadUnread() }
async function handleBatchRead() { await markRead(selectedIds.value); ElMessage.success('批量标记成功'); loadData(); loadUnread() }
async function handleMarkAllRead() { await markAllRead(); ElMessage.success('全部已读'); loadData(); loadUnread() }
async function handleDelete(row: any) { await ElMessageBox.confirm('确定删除？', '提示', { type: 'warning' }); await deleteReminder(row.id); ElMessage.success('删除成功'); loadData(); loadUnread() }
onMounted(() => { loadData(); loadUnread() })
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; .header-left { display: flex; align-items: center; } .header-right { display: flex; gap: 8px; } } .pagination { margin-top: 16px; justify-content: flex-end; display: flex; } }
</style>