<template>
  <div class="member-page">
    <el-card>
      <div class="page-header">
        <div class="header-left">
          <el-input
            v-model="queryParams.keyword"
            placeholder="搜索会员昵称/手机号/姓名"
            :prefix-icon="Search"
            clearable
            style="width: 260px"
            @keyup.enter="handleSearch"
          />
          <el-select v-model="queryParams.status" placeholder="状态" clearable style="width: 120px">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
        <div class="header-right">
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增会员</el-button>
        </div>
      </div>

      <el-table :data="tableData" stripe style="width: 100%" v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column label="会员信息" min-width="200">
          <template #default="{ row }">
            <div class="member-cell">
              <el-avatar :size="40" :style="{ background: avatarColor(row.nickname || row.realName) }">
                {{ (row.nickname || row.realName || '?').charAt(0) }}
              </el-avatar>
              <div class="member-info">
                <div class="member-name">
                  {{ row.nickname || row.realName }}
                  <el-tag v-if="row.status === 0" type="info" size="small">已禁用</el-tag>
                </div>
                <div class="member-phone">{{ row.phone || '-' }} · {{ row.memberNo || '-' }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="balance" label="余额" width="120">
          <template #default="{ row }">
            <span style="color: #f56c6c; font-weight: 600">¥{{ formatMoney(row.balance) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="points" label="积分" width="100" />
        <el-table-column prop="totalSpent" label="累计消费" width="120">
          <template #default="{ row }">¥{{ formatMoney(row.totalSpent) }}</template>
        </el-table-column>
        <el-table-column prop="orderCount" label="订单数" width="90" />
        <el-table-column prop="createdAt" label="注册时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleDetail(row)">详情</el-button>
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="success" @click="handleRecharge(row)">充值</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        class="pagination"
        v-model:current-page="queryParams.pageNum"
        v-model:page-size="queryParams.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="loadData"
        @current-change="loadData"
      />
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="760px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-divider content-position="left">基本信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="会员编号">
              <el-input v-model="form.memberNo" placeholder="自动生成" disabled />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入手机号" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="昵称">
              <el-input v-model="form.nickname" placeholder="请输入昵称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="真实姓名">
              <el-input v-model="form.realName" placeholder="请输入真实姓名" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-divider content-position="left">其他信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="性别">
              <el-radio-group v-model="form.gender">
                <el-radio :label="1">男</el-radio>
                <el-radio :label="2">女</el-radio>
                <el-radio :label="0">未知</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="会员等级">
              <el-select v-model="form.levelId" placeholder="请选择等级" clearable style="width:100%">
                <el-option v-for="d in levelOptions" :key="d.dictValue" :label="d.dictLabel" :value="Number(d.dictValue)" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="showRechargeDialog" title="会员卡充值" width="400px">
      <div class="recharge-info" v-if="currentMember">
        <span>{{ currentMember.nickname || currentMember.realName }}</span>
        <span>当前余额：<em>¥{{ formatMoney(currentMember.balance) }}</em></span>
      </div>
      <el-form label-width="80px">
        <el-form-item label="充值金额">
          <el-input-number v-model="rechargeAmount" :min="1" :max="100000" style="width: 100%" />
        </el-form-item>
      </el-form>
      <div class="quick-amounts">
        <el-button v-for="amt in [100, 300, 500, 1000, 2000]" :key="amt" @click="rechargeAmount = amt">
          ¥{{ amt }}
        </el-button>
      </div>
      <template #footer>
        <el-button @click="showRechargeDialog = false">取消</el-button>
        <el-button type="primary" :loading="recharging" @click="confirmRecharge">确认充值</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { getMemberPage, createMember, updateMember, deleteMember, doRechargeMember, getMemberByPhone, shareMemberToStore } from '@/api/biz/member'
import { getDictDataListByType } from '@/api/biz/dict'
import { generateCode } from '@/api/biz/common'

const router = useRouter()
const loading = ref(false)
const submitting = ref(false)
const recharging = ref(false)
const showDialog = ref(false)
const showRechargeDialog = ref(false)
const dialogTitle = ref('新增会员')
const formRef = ref<FormInstance>()
const total = ref(0)
const tableData = ref<any[]>([])
const levelOptions = ref<any[]>([])

async function loadLevelOptions() {
  try {
    const res: any = await getDictDataListByType('member_level')
    levelOptions.value = res.data || []
  } catch { levelOptions.value = [] }
}

const queryParams = reactive({
  keyword: '',
  status: undefined as number | undefined,
  pageNum: 1,
  pageSize: 10
})

const form = reactive<any>({
  id: null,
  memberNo: '',
  nickname: '',
  realName: '',
  phone: '',
  gender: 0,
  levelId: null,
  remark: '',
  status: 1
})

const rules: FormRules = {
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' },
    {
      trigger: 'blur',
      validator: async (_rule: any, value: string, callback: any) => {
        if (!value) return callback()
        if (editingId.value) return callback()
        try {
          const res: any = await getMemberByPhone(value)
          if (res.data?.exists) {
            callback(new Error('手机号已存在，会员 #' + (res.data.member?.id ?? '')))
          } else {
            callback()
          }
        } catch {
          callback()
        }
      }
    }
  ]
}

const editingId = ref<number | null>(null)

const currentMember = ref<any>(null)
const rechargeAmount = ref(100)

function avatarColor(name: string) {
  const colors = ['#1890ff', '#52c41a', '#faad14', '#f56c6c', '#722ed1', '#eb2f96']
  return colors[(name || '?').charCodeAt(0) % colors.length]
}

function formatTime(t: string) {
  if (!t) return '-'
  return t.replace('T', ' ').substring(0, 19)
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getMemberPage(queryParams)
    const data = res.data || {}
    tableData.value = data.list ?? data.records ?? data.rows ?? []
    total.value = data.total ?? tableData.value.length
  } catch {
    tableData.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  queryParams.pageNum = 1
  loadData()
}

function handleReset() {
  queryParams.keyword = ''
  queryParams.status = undefined
  handleSearch()
}


function formatMoney(v: any) {
  return Number(v ?? 0).toFixed(2)
}

async function handleAdd() {
  editingId.value = null
  dialogTitle.value = '新增会员'
  Object.assign(form, { id: null, memberNo: '', nickname: '', realName: '', phone: '', gender: 0, levelId: null, remark: '', status: 1 })
  try {
    const res: any = await generateCode('member')
    form.memberNo = res.data || res
  } catch {}
  showDialog.value = true
}

function handleEdit(row: any) {
  editingId.value = row.id
  dialogTitle.value = '编辑会员'
  Object.assign(form, row)
  showDialog.value = true
}

function handleDetail(row: any) {
  router.push(`/customer/member/detail/${row.id}`)
}

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定要删除会员"${row.nickname || row.realName}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  })
  await deleteMember(row.id)
  ElMessage.success('删除成功')
  loadData()
}

function handleRecharge(row: any) {
  currentMember.value = row
  rechargeAmount.value = 100
  showRechargeDialog.value = true
}

async function confirmRecharge() {
  if (!currentMember.value) return
  recharging.value = true
  try {
    const res: any = await doRechargeMember(currentMember.value.id, {
      rechargeAmount: rechargeAmount.value,
      source: 7,
      remark: '后台充值'
    })
    ElMessage.success(`充值成功！单号 ${res.data?.orderNo}，到账余额 ¥${rechargeAmount.value}`)
    showRechargeDialog.value = false
    loadData()
  } finally {
    recharging.value = false
  }
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (form.id) {
      await updateMember(form)
      ElMessage.success('更新成功')
    } else {
      const phoneCheck: any = await getMemberByPhone(form.phone)
      if (phoneCheck.data?.exists && phoneCheck.data.visible) {
        ElMessage.warning('该手机号已是本店会员，请直接在列表中查找')
        showDialog.value = false
      } else if (phoneCheck.data?.exists && !phoneCheck.data.visible) {
        const existing = phoneCheck.data.member
        await ElMessageBox.confirm(
          '手机号 ' + form.phone + ' 已被会员 #' + existing.id + ' ' + (existing.nickname || existing.realName || '') + ' 注册（所属其他店铺）。是否将该会员共享到当前店铺？共享后余额和积分各店独立核算。',
          '会员已存在',
          { confirmButtonText: '共享到此店', cancelButtonText: '取消', type: 'info' }
        )
        await shareMemberToStore(existing.id)
        ElMessage.success('已共享到本店，请在列表中找到该会员进行充值')
        showDialog.value = false
      } else {
        await createMember(form)
        ElMessage.success('会员创建成功')
        showDialog.value = false
      }
    }
    loadData()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadData()
  loadLevelOptions()
})
</script>

<style lang="scss" scoped>
.member-page {
  .page-header {
    display: flex;
    justify-content: space-between;
    margin-bottom: 16px;
    .header-left { display: flex; gap: 12px; }
  }
  .member-cell {
    display: flex; align-items: center; gap: 12px;
    .member-info .member-name { font-weight: 500; color: #333; display: flex; align-items: center; gap: 6px; }
    .member-info .member-phone { font-size: 12px; color: #999; margin-top: 2px; }
  }
  .pagination { margin-top: 16px; justify-content: flex-end; }
  .recharge-info {
    display: flex; justify-content: space-between; padding: 12px;
    background: #f6ffed; border-radius: 6px; margin-bottom: 16px;
    em { font-style: normal; font-weight: bold; color: #f56c6c; font-size: 16px; }
  }
  .quick-amounts { display: flex; gap: 8px; flex-wrap: wrap; margin-bottom: 16px; }
}
</style>
