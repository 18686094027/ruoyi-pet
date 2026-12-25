<template>
  <div class="pet-page">
    <el-card>
      <div class="page-header">
        <div class="header-left">
          <el-input v-model="queryParams.keyword" placeholder="搜索宠物名/品种" style="width: 240px" clearable @keyup.enter="handleSearch">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-select v-model="queryParams.petType" placeholder="宠物类型" clearable style="width: 140px">
            <el-option label="狗狗" :value="1" />
            <el-option label="猫咪" :value="2" />
            <el-option label="其他" :value="3" />
          </el-select>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </div>
        <div class="header-right">
          <el-button :icon="Refresh" :loading="syncing" @click="handleSync">同步共享宠物</el-button>
          <el-button type="primary" :icon="Plus" @click="handleAdd">新增宠物</el-button>
        </div>
      </div>

      <div class="pet-grid" v-loading="loading">
        <div class="pet-card" v-for="pet in petList" :key="pet.id">
          <div class="pet-header">
            <div class="pet-avatar" :style="{ background: avatarBg(pet.petType) }">
              {{ pet.petType === 1 ? '🐕' : pet.petType === 2 ? '🐈' : '🐾' }}
            </div>
            <div class="pet-basic">
              <div class="pet-name">{{ pet.name }}</div>
              <div class="pet-meta">{{ pet.breed || '-' }} · {{ genderText(pet.gender) }} · {{ pet.age ? pet.age + '岁' : '-' }}</div>
            </div>
            <el-dropdown>
              <el-icon class="more-btn"><MoreFilled /></el-icon>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="handleEdit(pet)">编辑</el-dropdown-item>
                  <el-dropdown-item divided @click="handleDelete(pet)">删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
          <div class="pet-body">
            <div class="pet-row">
              <span class="label">体重</span>
              <span>{{ pet.weight || '-' }}kg</span>
            </div>
            <div class="pet-row">
              <span class="label">颜色</span>
              <span>{{ pet.color || '-' }}</span>
            </div>
            <div class="pet-row" v-if="pet.memberId">
              <span class="label">会员</span>
              <span>{{ getMemberDisplay(pet.memberId) }}</span>
            </div>
          </div>
          <div class="pet-footer">
            <el-button size="small" link type="primary" @click="handleEdit(pet)">编辑</el-button>
            <el-button size="small" link type="danger" @click="handleDelete(pet)">删除</el-button>
          </div>
        </div>
      </div>

      <el-empty v-if="!loading && !petList.length" description="暂无宠物档案" />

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

    <el-dialog v-model="showDialog" :title="dialogTitle" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="名字" prop="name"><el-input v-model="form.name" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="宠物编号"><el-input v-model="form.petNo" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="宠物类型">
            <el-select v-model="form.petType" style="width:100%"><el-option label="狗狗" :value="1" /><el-option label="猫咪" :value="2" /><el-option label="其他" :value="3" /></el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="品种"><el-input v-model="form.breed" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="性别"><el-radio-group v-model="form.gender"><el-radio :label="1">公</el-radio><el-radio :label="2">母</el-radio></el-radio-group></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="颜色"><el-input v-model="form.color" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="生日"><el-date-picker v-model="form.birthday" type="date" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="年龄"><el-input-number v-model="form.age" :min="0" :precision="0" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="体重(kg)"><el-input-number v-model="form.weight" :min="0" :precision="2" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="是否绝育"><el-switch v-model="form.isSterilized" :active-value="1" :inactive-value="0" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="所属会员">
          <el-select v-model="form.memberId" placeholder="请选择会员" clearable filterable style="width:100%">
            <el-option v-for="m in memberList" :key="m.value" :value="m.value" :label="m.label || m.nickname || m.realName">
              <span>{{ m.nickname || m.realName || '未命名' }}</span>
              <span style="float: right; color: #8492a6; font-size: 13px">{{ m.phone }}</span>
            </el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item>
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
import { Search, Plus, MoreFilled, Refresh } from '@element-plus/icons-vue'
import { getPetPage, createPet, updatePet, deletePet, syncSharedPets } from '@/api/biz/pet'
import { getMemberList } from '@/api/biz/member'

const loading = ref(false)
const submitting = ref(false)
const syncing = ref(false)
const showDialog = ref(false)
const dialogTitle = ref('新增宠物')
const formRef = ref<FormInstance>()
const total = ref(0)
const petList = ref<any[]>([])
const memberList = ref<any[]>([])

async function loadMemberList() {
  try {
    const res: any = await getMemberList()
    memberList.value = res.data || []
  } catch { memberList.value = [] }
}

const queryParams = reactive({ keyword: '', petType: undefined as number | undefined, pageNum: 1, pageSize: 10 })

const form = reactive<any>({
  id: null, memberId: null, petNo: '', name: '', petType: 1, breed: '', gender: 1, birthday: null,
  age: null, color: '', weight: null, isSterilized: 0, description: ''
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入宠物名字', trigger: 'blur' }]
}

function avatarBg(t: number) { return t === 1 ? '#1890ff' : t === 2 ? '#eb2f96' : '#faad14' }
function genderText(g: number) { return g === 1 ? '公' : g === 2 ? '母' : '-' }
function getMemberDisplay(memberId: number) {
  const m = memberList.value.find(x => x.value === memberId)
  if (!m) return '#' + memberId
  const name = m.nickname || m.realName || m.label || ''
  return name + (m.phone ? ' (' + m.phone + ')' : '')
}

async function loadData() {
  loading.value = true
  try {
    const res: any = await getPetPage(queryParams)
    petList.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch { petList.value = [] } finally { loading.value = false }
}

function handleSearch() { queryParams.pageNum = 1; loadData() }
function handleReset() { queryParams.keyword = ''; queryParams.petType = undefined; handleSearch() }

function handleAdd() {
  dialogTitle.value = '新增宠物'
  Object.assign(form, { id: null, memberId: null, petNo: '', name: '', petType: 1, breed: '', gender: 1, birthday: null, age: null, color: '', weight: null, isSterilized: 0, description: '' })
  showDialog.value = true
}
function handleEdit(row: any) { dialogTitle.value = '编辑宠物'; Object.assign(form, row); showDialog.value = true }

async function handleDelete(row: any) {
  await ElMessageBox.confirm(`确定要删除"${row.name}"吗？`, '提示', { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' })
  await deletePet(row.id)
  ElMessage.success('删除成功'); loadData()
}

async function handleSync() {
  await ElMessageBox.confirm(
    '将把共享到当前店铺的会员所关联的宠物（其他店铺的）同步到当前店铺，已同步过的不会重复创建。是否继续？',
    '同步共享宠物',
    { confirmButtonText: '开始同步', cancelButtonText: '取消', type: 'info' }
  )
  syncing.value = true
  try {
    const res: any = await syncSharedPets()
    const data = res.data || {}
    const synced = data.synced ?? 0
    const total = data.total ?? 0
    if (synced > 0) {
      ElMessage.success(data.message || `成功同步 ${synced} 条宠物档案（共 ${total} 条）`)
      loadData()
    } else {
      ElMessage.info(data.message || '没有需要同步的宠物')
    }
  } catch (e: any) {
    ElMessage.error(e?.msg || e?.message || '同步失败')
  } finally { syncing.value = false }
}

async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (form.id) await updatePet(form); else await createPet(form)
    ElMessage.success(form.id ? '更新成功' : '创建成功')
    showDialog.value = false; loadData()
  } finally { submitting.value = false }
}

onMounted(() => { loadData(); loadMemberList() })
</script>

<style lang="scss" scoped>
.pet-page {
  .page-header { display: flex; justify-content: space-between; margin-bottom: 16px; .header-left { display: flex; gap: 12px; } }
  .pet-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 16px;
    .pet-card { border: 1px solid #e8e8e8; border-radius: 10px; padding: 16px; transition: all 0.2s; &:hover { box-shadow: 0 4px 16px rgba(0,0,0,.08); transform: translateY(-2px); }
      .pet-header { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; padding-bottom: 12px; border-bottom: 1px solid #f0f0f0;
        .pet-avatar { width: 48px; height: 48px; border-radius: 50%; display: flex; align-items: center; justify-content: center; font-size: 24px; }
        .pet-basic { flex: 1; .pet-name { font-size: 16px; font-weight: 600; color: #333; } .pet-meta { font-size: 12px; color: #999; margin-top: 2px; } }
        .more-btn { color: #999; cursor: pointer; &:hover { color: #333; } }
      }
      .pet-body { .pet-row { display: flex; justify-content: space-between; padding: 4px 0; font-size: 13px; color: #666; .label { color: #999; } } }
      .pet-footer { margin-top: 12px; padding-top: 12px; border-top: 1px solid #f0f0f0; display: flex; gap: 16px; }
    }
  }
  .pagination { margin-top: 16px; justify-content: flex-end; }
}
</style>
