<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col :span="10">
        <el-card>
          <template #header>
            <div class="card-header">
              <strong>新增体重记录</strong>
            </div>
          </template>
          <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">
            <el-form-item label="宠物" prop="petId">
              <el-select v-model="form.petId" placeholder="选择宠物" filterable style="width:100%">
                <el-option v-for="p in petList" :key="p.value" :label="p.label" :value="p.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="体重(kg)" prop="weight">
              <el-input-number v-model="form.weight" :min="0" :precision="2" controls-position="right" style="width:100%" />
            </el-form-item>
            <el-form-item label="测量日期" prop="recordDate">
              <el-date-picker v-model="form.recordDate" type="date" value-format="YYYY-MM-DD" style="width:100%" />
            </el-form-item>
            <el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="handleSubmit">保存记录</el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
      <el-col :span="14">
        <el-card>
          <template #header>
            <div class="card-header">
              <strong>体重历史趋势</strong>
              <el-select v-model="selectedPetId" placeholder="选择宠物" clearable filterable style="width:180px" @change="loadChartData">
                <el-option v-for="p in petList" :key="p.value" :label="p.label" :value="p.value" />
              </el-select>
            </div>
          </template>
          <div ref="chartRef" style="height:320px"></div>
        </el-card>
        <el-card style="margin-top:16px">
          <template #header><strong>体重记录列表</strong></template>
          <el-table :data="tableData" size="small" :max-height="250">
            <el-table-column prop="petName" label="宠物" width="100" />
            <el-table-column label="体重(kg)" width="110">
              <template #default="{ row }"><span :style="{ color: row.change > 0 ? '#f56c6c' : row.change < 0 ? '#67c23a' : '' }">{{ formatMoney(row.weight) }} <span v-if="row.change !== undefined" style="font-size:12px;margin-left:4px">({{ row.change > 0 ? '+' : '' }}{{ formatMoney(row.change) }})</span></span></template>
            </el-table-column>
            <el-table-column prop="recordDate" label="测量日期" width="120" />
            <el-table-column prop="remark" label="备注" show-overflow-tooltip />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, type FormInstance } from 'element-plus'
import * as echarts from 'echarts'
import { getWeightPage, createWeight } from '@/api/biz/health'
import { getPetList } from '@/api/biz/pet'

const chartRef = ref<HTMLElement>()
let chart: echarts.ECharts | null = null
const submitting = ref(false); const formRef = ref<FormInstance>()
const tableData = ref<any[]>([]); const petList = ref<any[]>([]); const selectedPetId = ref<number | undefined>()
const form = reactive<any>({ id: null, petId: null, weight: 0, recordDate: '', remark: '' })
const rules = { petId: [{ required: true, message: '请选择宠物', trigger: 'change' }], weight: [{ required: true, message: '请输入体重', trigger: 'blur' }], recordDate: [{ required: true, message: '请选择日期', trigger: 'change' }] }

async function loadData() {
  try {
    const params: any = { pageNum: 1, pageSize: 100 }
    if (selectedPetId.value) params.petId = selectedPetId.value
    const res: any = await getWeightPage(params)
    tableData.value = res.data?.list || []
  } catch { tableData.value = [] }
}
async function loadChartData() {
  if (!selectedPetId.value || !chartRef.value) return
  if (!chart) chart = echarts.init(chartRef.value)
  const res: any = await getWeightPage({ petId: selectedPetId.value, pageNum: 1, pageSize: 50, orderBy: 'measure_date', order: 'asc' })
  const list = (res.data?.list || []).reverse()
  chart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 30, top: 30, bottom: 40 },
    xAxis: { type: 'category', data: list.map((x: any) => x.recordDate), axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value', name: 'kg' },
    series: [{ name: '体重', type: 'line', smooth: true, data: list.map((x: any) => Number(x.weight)),
      itemStyle: { color: '#409eff' }, areaStyle: { color: 'rgba(64,158,255,0.15)' } }]
  })
}
async function loadPets() { try { const res: any = await getPetList(); petList.value = res.data || [] } catch {} }
async function handleSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false); if (!valid) return
  submitting.value = true
  try { await createWeight(form); ElMessage.success('保存成功'); Object.assign(form, { id: null, petId: null, weight: 0, recordDate: '', remark: '' }); loadData(); loadChartData() }
  finally { submitting.value = false }
}
onMounted(async () => {
  await loadPets()
  await loadData()
  nextTick(() => { if (chartRef.value) chart = echarts.init(chartRef.value) })
})
</script>

<style lang="scss" scoped>
.page { .card-header { display: flex; justify-content: space-between; align-items: center; } }
</style>